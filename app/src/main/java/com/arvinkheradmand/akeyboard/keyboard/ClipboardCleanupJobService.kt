package com.arvinkheradmand.akeyboard.keyboard

import android.app.job.JobParameters
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

/** Periodic physical cleanup; entries are treated as expired at their exact expiry timestamp. */
internal class ClipboardCleanupJobService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        Thread {
            val store = ClipboardHistoryStore(this)
            try {
                store.cleanup()
            } finally {
                store.close()
                jobFinished(params, false)
            }
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = true

    companion object {
        private const val JOB_ID = 0xA61

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            val component = ComponentName(context, ClipboardCleanupJobService::class.java)
            val job = JobInfo.Builder(JOB_ID, component)
                .setPeriodic(15L * 60L * 1000L)
                .setPersisted(true)
                .build()
            scheduler.schedule(job)
        }
    }
}
