package com.intellinote.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.intellinote.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** A published release that carries an APK. */
data class Release(
    val version: String,
    val apkUrl: String,
    val apkSize: Long,
    val pageUrl: String,
)

data class UpdateState(
    val checking: Boolean = false,
    /** Newest release that is newer than the installed app, if any. */
    val available: Release? = null,
    /** The last check completed and found nothing newer. */
    val upToDate: Boolean = false,
    /** Non-null while the APK downloads: 0..1, or -1 while its size is unknown. */
    val progress: Float? = null,
    /** Downloaded and verified APK, ready for the system installer. */
    val downloaded: File? = null,
    val error: String? = null,
    /** The user closed the banner for this version (it stays reachable from Settings). */
    val dismissed: Boolean = false,
    val lastCheckedMillis: Long? = null,
)

/**
 * Checks this app's GitHub releases for a newer version, downloads its APK and hands it to
 * Android's package installer, which shows the final "Update" confirmation. Pre-releases count,
 * since the app is in beta. Updates install in place only when they are signed with the same key.
 */
class UpdateRepository(context: Context, private val scope: CoroutineScope) {

    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val dir = File(app.cacheDir, "updates")
    private var job: Job? = null

    private val _state = MutableStateFlow(UpdateState(lastCheckedMillis = prefs.getLong(KEY_LAST_CHECK, 0L).takeIf { it > 0 }))
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    val installedVersion: String get() = BuildConfig.VERSION_NAME

    /** Automatic check: at most once every [maxAgeMillis]. */
    fun checkIfStale(maxAgeMillis: Long = 6 * 60 * 60 * 1000L) {
        val last = _state.value.lastCheckedMillis
        if (last == null || System.currentTimeMillis() - last > maxAgeMillis || _state.value.available != null) check()
    }

    fun check() {
        if (!BuildConfig.GITHUB_UPDATES) return
        if (_state.value.checking || _state.value.progress != null) return
        _state.update { it.copy(checking = true, error = null) }
        job = scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { fetchLatest() } }
            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
            result.onSuccess { latest ->
                val newer = latest?.takeIf { AppVersion.isNewer(it.version, installedVersion) }
                _state.update {
                    it.copy(
                        checking = false,
                        available = newer,
                        upToDate = newer == null,
                        downloaded = it.downloaded?.takeIf { newer != null && it.name == apkName(newer) },
                        dismissed = it.dismissed && it.available?.version == newer?.version,
                        lastCheckedMillis = now,
                    )
                }
            }.onFailure {
                _state.update { it.copy(checking = false, error = "Couldn't check for updates.", lastCheckedMillis = now) }
            }
        }
    }

    /** Download (if needed) and open the system installer. */
    fun update() {
        if (!BuildConfig.GITHUB_UPDATES) return
        val release = _state.value.available ?: return
        if (_state.value.progress != null) return
        _state.value.downloaded?.takeIf { it.exists() }?.let { install(it); return }
        _state.update { it.copy(progress = -1f, error = null) }
        job = scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { download(release) } }
            result.onSuccess { file ->
                _state.update { it.copy(progress = null, downloaded = file) }
                install(file)
            }.onFailure {
                _state.update { it.copy(progress = null, error = "Download failed. Try again.") }
            }
        }
    }

    fun dismiss() = _state.update { it.copy(dismissed = true) }

    private fun install(file: File) {
        // Android asks once for permission to install from this app; after granting it the
        // user comes back and taps Update again (the APK is already downloaded).
        if (!app.packageManager.canRequestPackageInstalls()) {
            app.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.updates", file)
        app.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun fetchLatest(): Release? {
        val json = get("https://api.github.com/repos/$REPO/releases?per_page=20")
        return parseReleases(json).maxWithOrNull { a, b -> AppVersion.compare(a.version, b.version) }
    }

    private fun download(release: Release): File {
        dir.mkdirs()
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, apkName(release))
        val partial = File(dir, "${target.name}.part")
        val conn = open(release.apkUrl)
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.apkSize
            conn.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        read += n
                        if (total > 0) _state.update { it.copy(progress = (read.toFloat() / total).coerceIn(0f, 1f)) }
                    }
                }
            }
            if (release.apkSize > 0 && partial.length() != release.apkSize) error("Size mismatch")
            if (!partial.renameTo(target)) error("Couldn't save the update")
            return target
        } finally {
            conn.disconnect()
        }
    }

    private fun get(url: String): String {
        val conn = open(url)
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        instanceFollowRedirects = true // release assets redirect to GitHub's CDN
        setRequestProperty("User-Agent", "IntelliNote-Android")
    }

    companion object {
        const val REPO = "NachikethReddyY/intelli-note"
        private const val KEY_LAST_CHECK = "last_check"

        private fun apkName(release: Release) = "IntelliNote-${release.version}.apk"

        /** Published (non-draft) releases that have an APK asset. */
        fun parseReleases(json: String): List<Release> {
            val array = JSONArray(json)
            return (0 until array.length()).mapNotNull { i ->
                val r = array.getJSONObject(i)
                if (r.optBoolean("draft")) return@mapNotNull null
                val assets = r.optJSONArray("assets") ?: return@mapNotNull null
                val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                    ?: return@mapNotNull null
                Release(
                    version = r.optString("tag_name").removePrefix("v"),
                    apkUrl = apk.optString("browser_download_url"),
                    apkSize = apk.optLong("size"),
                    pageUrl = r.optString("html_url"),
                )
            }
        }
    }
}
