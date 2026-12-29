package com.kiram.builddemo.ui;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.kiram.builddemo.R;
import com.kiram.builddemo.core.TaskItem;

import java.util.ArrayList;
import java.util.List;

/** 任务列表适配器：勾选框切换完成，点标题看详情，长按删除。 */
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.VH> {

    public interface Listener {
        void onToggle(TaskItem item);

        void onOpen(TaskItem item);

        void onLongPress(TaskItem item);
    }

    private final Listener listener;
    private final List<TaskItem> items = new ArrayList<>();

    public TaskAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<TaskItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull final VH h, int position) {
        final TaskItem item = items.get(position);
        // 先清掉监听再 setChecked，避免复用 item 时误触发 onToggle
        h.cb.setOnCheckedChangeListener(null);
        h.cb.setChecked(item.done);
        h.title.setText(item.title);
        int flags = h.title.getPaintFlags();
        if (item.done) flags |= Paint.STRIKE_THRU_TEXT_FLAG;
        else flags &= ~Paint.STRIKE_THRU_TEXT_FLAG;
        h.title.setPaintFlags(flags);
        h.title.setAlpha(item.done ? 0.6f : 1f);

        h.cb.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (listener != null && isChecked != item.done) listener.onToggle(item);
        });
        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onOpen(item);
        });
        h.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onLongPress(item);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final MaterialCheckBox cb;
        final TextView title;

        VH(@NonNull View v) {
            super(v);
            cb = v.findViewById(R.id.cbDone);
            title = v.findViewById(R.id.tvTaskTitle);
        }
    }
}
