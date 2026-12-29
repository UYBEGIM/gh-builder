package com.kiram.builddemo;

import android.os.Bundle;

import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.kiram.builddemo.ui.HomeFragment;
import com.kiram.builddemo.ui.SettingsFragment;
import com.kiram.builddemo.ui.TasksFragment;

/** 主界面：底部三个标签（首页 / 任务 / 设置），每个标签一个 Fragment。 */
public class MainActivity extends AppCompatActivity {
    private BottomNavigationView nav;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        // 必须在 super.onCreate 之前应用主题，否则切换深浅色后要重建两次
        ThemePrefs.applySaved(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) return showTab(new HomeFragment());
            if (id == R.id.nav_tasks) return showTab(new TasksFragment());
            if (id == R.id.nav_settings) return showTab(new SettingsFragment());
            return false;
        });
        // 首次创建时默认显示首页；重建（例如切换主题）时 FragmentManager 会恢复原来的页面
        if (savedInstanceState == null) {
            nav.setSelectedItemId(R.id.nav_home);
        }
    }

    private boolean showTab(Fragment f) {
        getSupportFragmentManager().beginTransaction().replace(R.id.fragmentContainer, f).commit();
        return true;
    }

    /** 供 Fragment 切换底部标签用（例如首页的「去添加任务」按钮）。 */
    public void selectTab(@IdRes int itemId) {
        if (nav != null) nav.setSelectedItemId(itemId);
    }
}
