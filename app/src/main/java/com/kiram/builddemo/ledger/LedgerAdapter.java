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

/** 账目列表适配器（系统自带的 ListView + BaseAdapter，不依赖任何第三方库）。 */
public class LedgerAdapter extends BaseAdapter {

    private static final String TEXT_UNKNOWN_CATEGORY = "未分类";
    private static final String TEXT_EMPTY_NOTE = "无备注";
    /** 收入绿色 / 支出红色（直接写死，不依赖颜色资源）。 */
    private static final int COLOR_INCOME = 0xFF2E7D32;
    private static final int COLOR_EXPENSE = 0xFFD32F2F;

    private final Context context;
    private final LayoutInflater inflater;
    private final List<LedgerRecord> items = new ArrayList<LedgerRecord>();

    public LedgerAdapter(Context context) {
        this.context = context;
        LayoutInflater li = null;
        try {
            li = context == null ? null : LayoutInflater.from(context);
        } catch (Exception ignored) {
        }
        this.inflater = li;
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
            if (v == null && inflater != null) {
                v = inflater.inflate(R.layout.item_record, parent, false);
            }
            if (v == null) {
                if (context != null) return new View(context);
                return convertView;
            }
            Holder h = (Holder) v.getTag();
            if (h == null) {
                h = new Holder(v);
                v.setTag(h);
            }
            final LedgerRecord r = getItem(position);
            if (r == null) {
                setText(h.tvCategory, "");
                setText(h.tvNote, "");
                setText(h.tvTime, "");
                setText(h.tvAmount, "");
                return v;
            }

            String cat = r.category == null ? "" : r.category.trim();
            setText(h.tvCategory, cat.isEmpty() ? TEXT_UNKNOWN_CATEGORY : cat);

            String note = r.note == null ? "" : r.note.trim();
            setText(h.tvNote, note.isEmpty() ? TEXT_EMPTY_NOTE : note);

            setText(h.tvTime, formatTime(r));

            boolean income = r.isIncome();
            String money = formatMoney(r.amountCents);
            setText(h.tvAmount, (income ? "+" : "-") + money);
            if (h.tvAmount != null) {
                try {
                    h.tvAmount.setTextColor(income ? COLOR_INCOME : COLOR_EXPENSE);
                } catch (Exception ignored) {
                }
            }
        } catch (Exception e) {
            // 任何异常都吞掉，列表照常显示，不能因为一条数据闪退
        }
        if (v == null && context != null) return new View(context);
        return v;
    }

    private void setText(TextView tv, String text) {
        if (tv == null) return;
        try {
            tv.setText(text == null ? "" : text);
        } catch (Exception ignored) {
        }
    }

    private String formatMoney(long cents) {
        try {
            long v = cents < 0L ? 0L : cents;
            return new DecimalFormat("#,##0.00").format(v / 100.0d);
        } catch (Exception e) {
            return "0.00";
        }
    }

    private String formatTime(LedgerRecord r) {
        try {
            String date = r == null || r.date == null ? "" : r.date.trim();
            if (date.length() >= 10) return date.substring(0, 10);
            long t = (r == null || r.createdAt <= 0L) ? System.currentTimeMillis() : r.createdAt;
            return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date(t));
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