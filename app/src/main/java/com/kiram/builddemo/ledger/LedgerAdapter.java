package com.kiram.builddemo.ledger;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.kiram.builddemo.R;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 账目列表适配器（用系统自带的 ListView + BaseAdapter，不依赖任何第三方库）。 */
public class LedgerAdapter extends BaseAdapter {

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");

    private final Context context;
    private final LayoutInflater inflater;
    private final List<LedgerRecord> items = new ArrayList<LedgerRecord>();

    public LedgerAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
    }

    /** 提交新数据（会复制一份，外部改动列表不影响已绑定的内容）。 */
    public void submit(List<LedgerRecord> list) {
        items.clear();
        if (list != null) {
            for (LedgerRecord r : list) {
                if (r != null) items.add(r);
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public LedgerRecord getItem(int position) {
        if (position < 0 || position >= items.size()) return null;
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        LedgerRecord r = getItem(position);
        return r == null ? -1L : r.id;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View v = convertView;
        try {
            if (v == null) v = inflater.inflate(R.layout.item_record, parent, false);
            Holder h = (Holder) v.getTag();
            if (h == null) {
                h = new Holder(v);
                v.setTag(h);
            }
            final LedgerRecord r = getItem(position);
            if (r == null) {
                h.tvCategory.setText("");
                h.tvNote.setText("");
                h.tvTime.setText("");
                h.tvAmount.setText("");
                return v;
            }

            String cat = r.category == null ? "" : r.category.trim();
            if (cat.isEmpty()) cat = context.getString(R.string.ledger_no_category);
            h.tvCategory.setText(cat);

            String note = r.note == null ? "" : r.note.trim();
            h.tvNote.setText(note.isEmpty() ? context.getString(R.string.ledger_no_note) : note);

            h.tvTime.setText(formatTime(r.createdAt));

            boolean income = r.type == LedgerRepository.TYPE_INCOME;
            String money = MONEY.format(r.amount <= 0 ? 0d : r.amount);
            h.tvAmount.setText((income ? "+" : "-") + money);
            try {
                int color = context.getResources().getColor(income ? R.color.ledger_income : R.color.ledger_expense);
                h.tvAmount.setTextColor(color);
            } catch (Exception ignored) {
            }
        } catch (Exception e) {
            // 任何异常都吞掉，列表照常显示
        }
        return v == null ? new View(context) : v;
    }

    private String formatTime(long millis) {
        try {
            long t = millis <= 0 ? System.currentTimeMillis() : millis;
            return new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(new Date(t));
        } catch (Exception e) {
            return "";
        }
    }

    static class Holder {
        final TextView tvCategory;
        final TextView tvNote;
        final TextView tvTime;
        final TextView tvAmount;

        Holder(View v) {
            tvCategory = (TextView) v.findViewById(R.id.tvCategory);
            tvNote = (TextView) v.findViewById(R.id.tvNote);
            tvTime = (TextView) v.findViewById(R.id.tvTime);
            tvAmount = (TextView) v.findViewById(R.id.tvAmount);
        }
    }
}