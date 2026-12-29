package com.kiram.builddemo.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.kiram.builddemo.BuildConfig;
import com.kiram.builddemo.DemoApp;
import com.kiram.builddemo.MainActivity;
import com.kiram.builddemo.R;
import com.kiram.builddemo.core.BuildInfo;
import com.kiram.builddemo.core.TaskRepository;
import com.kiram.builddemo.core.TipProvider;

import java.util.Calendar;

/** 首页：应用信息卡、今日提示卡、任务进度卡。 */
public class HomeFragment extends Fragment {
    private TextView tvTip;
    private TextView tvTotal;
    private TextView tvDone;
    private TextView tvTodo;
    private TextView tvPercent;
    private TextView tvEmptyHint;
    private LinearProgressIndicator progress;
    private MaterialButton btnGoTasks;
    private int tipIndex = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        final String[] tips = getResources().getStringArray(R.array.tips);
        tipIndex = TipProvider.indexForDay(Calendar.getInstance().get(Calendar.DAY_OF_YEAR));

        ((TextView) v.findViewById(R.id.tvAppName)).setText(getString(R.string.app_name));
        ((TextView) v.findViewById(R.id.tvVersion)).setText(getString(R.string.home_version_fmt, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE));
        ((TextView) v.findViewById(R.id.tvPackage)).setText(getString(R.string.home_package_fmt, BuildConfig.APPLICATION_ID));
        String flavor = BuildConfig.FLAVOR == null || BuildConfig.FLAVOR.isEmpty() ? "standard" : BuildConfig.FLAVOR;
        ((TextView) v.findViewById(R.id.tvBuild)).setText(getString(R.string.home_build_fmt, flavor, BuildConfig.BUILD_TYPE));
        ((TextView) v.findViewById(R.id.tvEdition)).setText(BuildConfig.PREMIUM ? R.string.home_edition_pro : R.string.home_edition_free);
        ((TextView) v.findViewById(R.id.tvCore)).setText(getString(R.string.home_core_fmt, BuildInfo.CORE_VERSION));

        tvTip = v.findViewById(R.id.tvTip);
        showTip(tips);
        v.findViewById(R.id.btnNextTip).setOnClickListener(view -> {
            tipIndex = TipProvider.next(tipIndex);
            showTip(tips);
        });

        tvTotal = v.findViewById(R.id.tvTotal);
        tvDone = v.findViewById(R.id.tvDone);
        tvTodo = v.findViewById(R.id.tvTodo);
        tvPercent = v.findViewById(R.id.tvPercent);
        progress = v.findViewById(R.id.progressDone);
        tvEmptyHint = v.findViewById(R.id.tvEmptyHint);
        btnGoTasks = v.findViewById(R.id.btnGoTasks);
        btnGoTasks.setOnClickListener(view -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(R.id.nav_tasks);
            }
        });
    }

    private void showTip(String[] tips) {
        if (tvTip == null || tips == null || tips.length == 0) return;
        // TipProvider.COUNT 与 tips 数组长度一致；用数组长度取模防止数组被改短后越界
        tvTip.setText(tips[Math.floorMod(tipIndex, tips.length)]);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshStats();
    }

    private void refreshStats() {
        if (tvTotal == null || getActivity() == null) return;
        android.app.Application app = requireActivity().getApplication();
        if (!(app instanceof DemoApp)) return;
        TaskRepository repo = ((DemoApp) app).repo();
        int total = repo.size();
        int done = repo.doneCount();
        int todo = repo.pendingCount();
        int pct = total == 0 ? 0 : (int) Math.round(done * 100.0 / total);
        tvTotal.setText(String.valueOf(total));
        tvDone.setText(String.valueOf(done));
        tvTodo.setText(String.valueOf(todo));
        tvPercent.setText(getString(R.string.home_progress_fmt, pct));
        progress.setProgressCompat(pct, true);
        boolean empty = total == 0;
        tvEmptyHint.setVisibility(empty ? View.VISIBLE : View.GONE);
        btnGoTasks.setVisibility(empty ? View.VISIBLE : View.GONE);
    }
}
