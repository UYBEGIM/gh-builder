package com.kiram.builddemo.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kiram.builddemo.DemoApp;
import com.kiram.builddemo.R;
import com.kiram.builddemo.core.TaskItem;
import com.kiram.builddemo.core.TaskRepository;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/** 任务页：添加任务、搜索过滤、勾选完成、查看详情、删除，数据保存在本机。 */
public class TasksFragment extends Fragment implements TaskAdapter.Listener {
    private EditText etTitle;
    private EditText etSearch;
    private RecyclerView rv;
    private TextView tvEmpty;
    private TaskAdapter adapter;
    private TaskRepository repo;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tasks, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        repo = ((DemoApp) requireActivity().getApplication()).repo();
        etTitle = v.findViewById(R.id.etTaskTitle);
        etSearch = v.findViewById(R.id.etSearchTasks);
        rv = v.findViewById(R.id.rvTasks);
        tvEmpty = v.findViewById(R.id.tvEmptyTasks);
        MaterialButton btnAdd = v.findViewById(R.id.btnAddTask);

        adapter = new TaskAdapter(this);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        btnAdd.setOnClickListener(view -> addTask());
        etTitle.setOnEditorActionListener((tv, actionId, event) -> {
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_DONE || enter) {
                addTask();
                return true;
            }
            return false;
        });

        // 搜索框：输入即过滤（标题包含关键字），空关键字显示全部
        if (etSearch != null) {
            etSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    reload();
                }
            });
        }
        reload();
    }

    private void addTask() {
        if (etTitle == null) return;
        String title = etTitle.getText() == null ? "" : etTitle.getText().toString().trim();
        if (TextUtils.isEmpty(title)) {
            Toast.makeText(requireContext(), R.string.tasks_input_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        if (repo == null) return;
        repo.add(title);
        etTitle.setText("");
        hideKeyboard();
        reload();
        Toast.makeText(requireContext(), R.string.tasks_added, Toast.LENGTH_SHORT).show();
    }

    private void reload() {
        if (repo == null || adapter == null || rv == null || tvEmpty == null) return;
        String kw = (etSearch == null || etSearch.getText() == null) ? "" : etSearch.getText().toString();
        boolean searching = !TextUtils.isEmpty(kw.trim());
        List<TaskItem> list = searching ? repo.search(kw) : repo.all();
        adapter.submit(list);
        boolean empty = list.isEmpty();
        rv.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            tvEmpty.setText(searching ? R.string.tasks_search_empty : R.string.tasks_empty);
        }
    }

    private void hideKeyboard() {
        if (etTitle == null) return;
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etTitle.getWindowToken(), 0);
    }

    // ---------- TaskAdapter.Listener ----------

    @Override
    public void onToggle(TaskItem item) {
        if (item == null || repo == null) return;
        repo.toggle(item.id);
        reload();
    }

    @Override
    public void onOpen(TaskItem item) {
        if (item == null || repo == null) return;
        final TaskItem cur = repo.findById(item.id);
        if (cur == null) {
            reload();
            return;
        }
        String state = getString(cur.done ? R.string.tasks_state_done : R.string.tasks_state_todo);
        String time = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(cur.createdAt));
        String msg = getString(R.string.tasks_detail_title_fmt, cur.title) + "\n"
                + getString(R.string.tasks_detail_state_fmt, state) + "\n"
                + getString(R.string.tasks_detail_time_fmt, time);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tasks_detail_title)
                .setMessage(msg)
                .setNeutralButton(R.string.tasks_action_delete, (d, w) -> {
                    repo.remove(cur.id);
                    reload();
                    toast(R.string.tasks_deleted);
                })
                .setNegativeButton(R.string.close_btn, null)
                .setPositiveButton(cur.done ? R.string.tasks_action_toggle_todo : R.string.tasks_action_toggle_done, (d, w) -> {
                    repo.toggle(cur.id);
                    reload();
                })
                .show();
    }

    @Override
    public void onLongPress(TaskItem item) {
        if (item == null || repo == null) return;
        final TaskItem cur = repo.findById(item.id);
        if (cur == null) {
            reload();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tasks_delete_confirm_title)
                .setMessage(getString(R.string.tasks_delete_confirm_msg, cur.title))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.tasks_action_delete, (d, w) -> {
                    repo.remove(cur.id);
                    reload();
                    toast(R.string.tasks_deleted);
                })
                .show();
    }

    private void toast(int resId) {
        if (getContext() != null) Toast.makeText(getContext(), resId, Toast.LENGTH_SHORT).show();
    }
}