package com.kiram.builddemo.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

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
import com.kiram.builddemo.ledger.LedgerActivity;

import java.util.Calendar;

/** 首页：记账本入口、应用信息卡、今日提示卡、任务进度卡。 */
public class HomeFragment extends Fragment {
    private static final String TEXT_OPEN_LEDGER_FAILED = "记账本打开失败，请重试";

    private TextView tvTip;
    private TextView tvTotal;
    private TextView tvDone;
    private TextView tvTodo;
    private TextView tvPercent;
    private TextView tvEmptyHint;
    private LinearProgressIndicator progress;
    private MaterialButton btnGoTasks;
    private MaterialButton btnOpenLedger;
    private int tipIndex = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        final String[] tips = safeTips();
        tipIndex = TipProvider.indexForDay(Calendar.getInstance().get(Calendar.DAY_OF_YEAR));

        // ---------- 记账本入口 ----------
        btnOpenLedger = v.findViewById(R.id.btnOpenLedger);
        if (btnOpenLedger != null) {
            btnOpenLedger.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    openLedger();
                }
            });
        }

        // ---------- 应用信息 ----------
        TextView tvAppName = v.findViewById(R.id.tvAppName);
        if (tvAppName != null) tvAppName.setText(getString(R.string.app_name));

        TextView tvVersion = v.findViewById(R.id.tvVersion);
        if (tvVersion != null) {
            tvVersion.setText(getString(R.string.home_version_fmt, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE));
        }

        TextView tvPackage = v.findViewById(R.id.tvPackage);
        if (tvPackage != null) {
            tvPackage.setText(getString(R.string.home_package_fmt, BuildConfig.APPLICATION_ID));
        }

        String flavor = BuildConfig.FLAVOR == null || BuildConfig.FLAVOR.isEmpty() ? "standard" : BuildConfig.FLAVOR;
        TextView tvBuild = v.findViewById(R.id.tvBuild);
        if (tvBuild != null) {
            tvBuild.setText(getString(R.string.home_build_fmt, flavor, BuildConfig.BUILD_TYPE));
        }

        TextView tvEdition = v.findViewById(R.id.tvEdition);
        if (tvEdition != null) {
            tvEdition.setText(BuildConfig.PREMIUM ? R.string.home_edition_pro : R.string.home_edition_free);
        }

        TextView tvCore = v.findViewById(R.id.tvCore);
        if (tvCore != null) {
            tvCore.setText(getString(R.string.home_core_fmt, BuildInfo.CORE_VERSION));
        }

        // ---------- 今日提示 ----------
        tvTip = v.findViewById(R.id.tvTip);
        showTip(tips);
        View btnNextTip = v.findViewById(R.id.btnNextTip);
        if (btnNextTip != null) {
            btnNextTip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    tipIndex = TipProvider.next(tipIndex);
                    showTip(tips);
                }
            });
        }

        // ---------- 任务进度 ----------
        tvTotal = v.findViewById(R.id.tvTotal);
        tvDone = v.findViewById(R.id.tvDone);
        tvTodo = v.findViewById(R.id.tvTodo);
        tvPercent = v.findViewById(R.id.tvPercent);
        progress = v.findViewById(R.id.progressDone);
        tvEmptyHint = v.findViewById(R.id.tvEmptyHint);
        btnGoTasks = v.findViewById(R.id.btnGoTasks);
        if (btnGoTasks != null) {
            btnGoTasks.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    try {
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).selectTab(R.id.nav_tasks);
                        }
                    } catch (Exception ignored) {
                    }
                }
            });
        }
    }

    private String[] safeTips() {
        try {
            String[] tips = getResources().getStringArray(R.array.tips);
            return tips == null ? new String[0] : tips;
        } catch (Exception e) {
            return new String[0];
        }
    }

    /** 打开记账本页面；出现任何异常都不会让 App 闪退。 */
    private void openLedger() {
        try {
            if (getActivity() == null) return;
            Intent it = new Intent(getActivity(), LedgerActivity.class);
            startActivity(it);
        } catch (Exception e) {
            try {
                if (getContext() != null) {
                    Toast.makeText(getContext(), TEXT_OPEN_LEDGER_FAILED, Toast.LENGTH_SHORT).show();
                }
            } catch (Exception ignored) {
            }
        }
    }

    private void showTip(String[] tips) {
        if (tvTip == null || tips == null || tips.length == 0) return;
        try {
            tvTip.setText(tips[Math.floorMod(tipIndex, tips.length)]);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshStats();
    }

    private void refreshStats() {
        if (tvTotal == null || getActivity() == null) return;
        try {
            android.app.Application app = requireActivity().getApplication();
            if (!(app instanceof DemoApp)) return;
            TaskRepository repo = ((DemoApp) app).repo();
            if (repo == null) return;
            int total = repo.size();
            int done = repo.doneCount();
            int todo = repo.pendingCount();
            int pct = total == 0 ? 0 : (int) Math.round(done * 100.0 / total);
            tvTotal.setText(String.valueOf(total));
            if (tvDone != null) tvDone.setText(String.valueOf(done));
            if (tvTodo != null) tvTodo.setText(String.valueOf(todo));
            if (tvPercent != null) tvPercent.setText(getString(R.string.home_progress_fmt, pct));
            if (progress != null) progress.setProgressCompat(pct, true);
            boolean empty = total == 0;
            if (tvEmptyHint != null) tvEmptyHint.setVisibility(empty ? View.VISIBLE : View.GONE);
            if (btnGoTasks != null) btnGoTasks.setVisibility(empty ? View.VISIBLE : View.GONE);
        } catch (Exception e) {
            // 首页统计出错不影响使用，忽略即可
        }
    }
}