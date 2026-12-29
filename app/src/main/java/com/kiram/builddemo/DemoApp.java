package com.kiram.builddemo;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import com.kiram.builddemo.core.TaskRepository;

/**
 * 全局单例：持有 TaskRepository（底层用 SharedPreferences 持久化）。
 * 首次启动时写入 3 条示例任务。
 */
public class DemoApp extends Application {
    private SharedPreferences prefs;
    private TaskRepository repo;

    private final TaskRepository.Store store = new TaskRepository.Store() {
        @Override public String load() {
            return prefs.getString("tasks", "");
        }

        @Override public void save(String data) {
            prefs.edit().putString("tasks", data == null ? "" : data).apply();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("build_demo", Context.MODE_PRIVATE);
        repo = new TaskRepository(store);
        if (!prefs.getBoolean("seeded", false)) {
            repo.addSamplesIfEmpty(getString(R.string.sample_task_1), getString(R.string.sample_task_2), getString(R.string.sample_task_3));
            prefs.edit().putBoolean("seeded", true).apply();
        }
    }

    public TaskRepository repo() {
        return repo;
    }
}
