package com.alive.checkin;

import android.app.job.JobParameters;
import android.app.job.JobService;

/**
 * 周期检查任务（JobScheduler），后台执行一次 Guard.check()。
 */
public class CheckJobService extends JobService {

    @Override
    public boolean onStartJob(final JobParameters params) {
        try {
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Guard.check(getApplicationContext());
                    } catch (Throwable ignored) {
                    }
                    try {
                        jobFinished(params, false);
                    } catch (Throwable ignored) {
                    }
                }
            });
            t.start();
        } catch (Throwable e) {
            try {
                jobFinished(params, false);
            } catch (Throwable ignored) {
            }
        }
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}