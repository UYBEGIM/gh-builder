package com.alive.checkin;

import android.app.job.JobParameters;
import android.app.job.JobService;

/**
 * 兜底检查任务：JobScheduler 触发时，检查是否超时并发送预警。
 */
public class AliveJobService extends JobService {

    @Override
    public boolean onStartJob(final JobParameters params) {
        try {
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        OverdueChecker.checkAndAlert(AliveJobService.this);
                    } catch (Throwable ignored) {
                    }
                    try {
                        jobFinished(params, false);
                    } catch (Throwable ignored) {
                    }
                }
            });
            t.setDaemon(true);
            t.start();
            return true;
        } catch (Throwable ignored) {
            try {
                jobFinished(params, false);
            } catch (Throwable ignored2) {
            }
            return false;
        }
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}