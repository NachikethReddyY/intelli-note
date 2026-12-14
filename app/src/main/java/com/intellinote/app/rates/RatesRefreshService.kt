package com.intellinote.app.rates

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.intellinote.app.container
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Network-constrained work that survives reboots and runs even when the editor is closed. */
class RatesRefreshService : JobService() {
    private var active: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        active = container.appScope.launch(Dispatchers.Main) {
            if (container.settingsRepository.settings.first().autoUpdateRates) {
                container.ratesRepository.updateIfNeeded()
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        active?.cancel()
        return false
    }

    companion object {
        private const val JOB_ID = 0x52415445

        fun configure(context: Context, enabled: Boolean) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            if (!enabled) {
                scheduler.cancel(JOB_ID)
            } else if (scheduler.getPendingJob(JOB_ID) == null) {
                val component = ComponentName(context, RatesRefreshService::class.java)
                val job = JobInfo.Builder(JOB_ID, component)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(RATE_INTERVAL_MS)
                    .setPersisted(true)
                    .build()
                scheduler.schedule(job)
            }
        }
    }
}
