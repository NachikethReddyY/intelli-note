package com.intellinote.app.rates

import android.app.Application
import android.net.NetworkCapabilities
import android.app.job.JobScheduler
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.intellinote.app.data.AppDatabase
import com.intellinote.app.data.FolderEntity
import com.intellinote.engine.currency.CurrencyCatalog
import com.intellinote.engine.currency.RatesSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RatesRepositoryTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val db by lazy { AppDatabase.create(context) }

    @After fun close() = db.close()

    @Test fun upgradeFromVersionOneKeepsUnnamedNotes() = checkUpgrade(1)

    @Test fun upgradeFromVersionTwoKeepsNamedNotes() = checkUpgrade(2)

    private fun checkUpgrade(version: Int) = runBlocking {
        // Recreate the tables, indices and FTS triggers from the shipped schema.
        val schema = File("schemas/com.intellinote.app.data.AppDatabase/$version.json")
        val entities = JSONObject(schema.readText()).getJSONObject("database").getJSONArray("entities")
        context.openOrCreateDatabase("intellinote.db", Context.MODE_PRIVATE, null).use { old ->
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                fun create(sql: String) = old.execSQL(sql.replace("\${TABLE_NAME}", table))
                create(entity.getString("createSql"))
                entity.optJSONArray("indices")?.let { indices ->
                    for (j in 0 until indices.length()) create(indices.getJSONObject(j).getString("createSql"))
                }
                entity.optJSONArray("contentSyncTriggers")?.let { triggers ->
                    for (j in 0 until triggers.length()) create(triggers.getString(j))
                }
            }
            old.execSQL("INSERT INTO pads (id,body,pinned,createdAt,updatedAt) VALUES (7,'taxi',1,1,2)")
            if (version >= 2) old.execSQL("UPDATE pads SET name = 'Trip' WHERE id = 7")
            old.version = version
        }
        val dao = db.padDao()
        val note = requireNotNull(dao.get(7))
        assertEquals(if (version == 1) "" else "Trip", note.name)
        assertTrue(note.pinned)
        assertNull(note.folderId)
        val folder = dao.insertFolder(FolderEntity(name = "India"))
        dao.move(7, folder)
        assertEquals(folder, dao.get(7)?.folderId)
        dao.deleteFolder(folder)
        assertNull(dao.get(7)?.folderId)
        assertEquals(note, dao.search("taxi", "taxi").first().single())
        assertEquals(CurrencyCatalog.defaultRatesPerUsd, db.exchangeRateDao().all().associate { it.code to it.perUsd })
    }

    @Test fun savesPartialResponsesAndSurvivesOfflineRestart() = runBlocking {
        val dao = db.exchangeRateDao()
        assertEquals(CurrencyCatalog.defaultRatesPerUsd, dao.all().associate { it.code to it.perUsd })
        val repository = RatesRepository(context, this, dao) {
            RatesSnapshot(mapOf("EUR" to 0.91, "INR" to Double.POSITIVE_INFINITY, "XYZ" to 7.0), 1_000)
        }
        repository.updateIfNeeded()
        assertEquals(0.91, repository.rates.value["EUR"])
        assertEquals(CurrencyCatalog.defaultRatesPerUsd["INR"], repository.rates.value["INR"])
        assertFalse(repository.rates.value.containsKey("XYZ"))
        var calls = 0
        val restored = RatesRepository(context, this, dao) {
            calls++
            error("Offline")
        }
        restored.updateIfNeeded()
        assertEquals(0, calls)
        assertEquals(1_000_000L, restored.state.value.updatedAtMillis)
        restored.updateIfNeeded(0)
        assertEquals(1, calls)
        assertNotNull(restored.state.value.error)
        assertEquals(0.91, restored.rates.value["EUR"])
        assertEquals(0.91, dao.all().single { it.code == "EUR" }.perUsd, 0.0)
    }

    @Test fun importsPreviousJsonCacheAndRejectsOlderData() = runBlocking {
        val file = File(context.filesDir, "rates.json")
        file.writeText("""{"result":"success","time_last_update_unix":1000,"rates":{"EUR":0.93}}""")
        val repository = RatesRepository(context, this, db.exchangeRateDao()) {
            RatesSnapshot(mapOf("EUR" to 0.87), 500)
        }
        repository.updateIfNeeded(0)
        assertFalse(file.exists())
        assertEquals(0.93, repository.rates.value["EUR"])
        assertEquals(1_000_000L, repository.state.value.updatedAtMillis)
        assertNotNull(repository.state.value.error)
    }

    @Test fun scheduledRefreshIsPeriodicNetworkConstrainedAndOptional() {
        val scheduler = requireNotNull(context.getSystemService(JobScheduler::class.java))
        RatesRefreshService.configure(context, true)
        RatesRefreshService.configure(context, true)
        val job = scheduler.allPendingJobs.single { it.service.className == RatesRefreshService::class.java.name }
        assertTrue(job.isPersisted)
        assertTrue(requireNotNull(job.requiredNetwork).hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
        assertEquals(RATE_INTERVAL_MS, job.intervalMillis)
        RatesRefreshService.configure(context, false)
        assertNull(scheduler.getPendingJob(job.id))
    }
}
