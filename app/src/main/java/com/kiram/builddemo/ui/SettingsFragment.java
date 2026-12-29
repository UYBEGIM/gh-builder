package com.kiram.builddemo.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kiram.builddemo.BuildConfig;
import com.kiram.builddemo.DemoApp;
import com.kiram.builddemo.R;
import com.kiram.builddemo.ThemePrefs;
import com.kiram.builddemo.core.BuildInfo;
import com.kiram.builddemo.core.TaskRepository;

/** 设置页：主题切换、构建信息、示例数据管理、关于。 */
public class SettingsFragment extends Fragment {
    private boolean binding = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        // ---------- 外观主题 ----------
        final RadioGroup rgTheme = v.findViewById(R.id.rgTheme);
        binding = true;
        int mode = ThemePrefs.getMode(requireContext());
        rgTheme.check(mode == ThemePrefs.MODE_LIGHT ? R.id.rbLight : (mode == ThemePrefs.MODE_DARK ? R.id.rbDark : R.id.rbSystem));
        binding = false;
        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            if (binding) return;
            int m = checkedId == R.id.rbLight ? ThemePrefs.MODE_LIGHT
                    : (checkedId == R.id.rbDark ? ThemePrefs.MODE_DARK : ThemePrefs.MODE_SYSTEM);
            if (m != ThemePrefs.getMode(requireContext())) {
                // 保存并立即生效：AppCompat 会自动重建当前 Activity
                ThemePrefs.setMode(requireContext(), m);
            }
        });

        // ---------- 构建信息 ----------
        String flavor = BuildConfig.FLAVOR == null || BuildConfig.FLAVOR.isEmpty() ? "standard" : BuildConfig.FLAVOR;
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.app_name)).append('\n');
        sb.append(getString(R.string.home_version_fmt, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)).append('\n');
        sb.append(getString(R.string.home_package_fmt, BuildConfig.APPLICATION_ID)).append('\n');
        sb.append(getString(R.string.home_build_fmt, flavor, BuildConfig.BUILD_TYPE)).append('\n');
        sb.append(BuildConfig.PREMIUM ? getString(R.string.home_edition_pro) : getString(R.string.home_edition_free)).append('\n');
        sb.append(getString(R.string.home_core_fmt, BuildInfo.CORE_VERSION));
        ((TextView) v.findViewById(R.id.tvBuildInfo)).setText(sb.toString());

        // ---------- 关于 ----------
        ((TextView) v.findViewById(R.id.tvAbout)).setText(
                getString(R.string.settings_about_body_fmt, getString(R.string.app_name), BuildConfig.VERSION_NAME));

        // ---------- 数据 ----------
        final TaskRepository repo = ((DemoApp) requireActivity().getApplication()).repo();
        MaterialButton btnSeed = v.findViewById(R.id.btnSeedTasks);
        MaterialButton btnClear = v.findViewById(R.id.btnClearTasks);

        btnSeed.setOnClickListener(view -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_seed)
                .setMessage(R.string.settings_seed_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.settings_seed_confirm_ok, (d, w) -> {
                    repo.clear();
                    repo.addSamplesIfEmpty(getString(R.string.sample_task_1), getString(R.string.sample_task_2), getString(R.string.sample_task_3));
                    Toast.makeText(requireContext(), R.string.settings_seed_done, Toast.LENGTH_SHORT).show();
                })
                .show());

        btnClear.setOnClickListener(view -> {
            final int n = repo.size();
            if (n == 0) {
                Toast.makeText(requireContext(), R.string.tasks_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.tasks_clear_confirm_title)
                    .setMessage(getString(R.string.tasks_clear_confirm_msg, n))
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.tasks_action_delete, (d, w) -> {
                        repo.clear();
                        Toast.makeText(requireContext(), R.string.tasks_cleared, Toast.LENGTH_SHORT).show();
                    })
                    .show();
        });
    }
}
