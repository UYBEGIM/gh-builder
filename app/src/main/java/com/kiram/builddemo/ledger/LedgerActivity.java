package com.kiram.builddemo.ledger;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.kiram.builddemo.R;
import com.kiram.builddemo.ThemePrefs;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 记账本主界面：
 * 顶部是本月汇总（结余 / 收入 / 支出），中间是筛选与「本月统计」，下面是账目列表。
 * 点「记一笔」弹出输入框；点某条看明细（可编辑 / 删除）；长按删除。
 * 所有文案都写在本类里，避免依赖额外的字符串资源，任何异常都不会闪退。
 */
public class LedgerActivity extends AppCompatActivity {

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");
    /** 回填到输入框的金额一律用小数点 + 固定 Locale，避免某些语言用逗号做小数点导致再次保存失败。 */
    private static final DecimalFormat PLAIN =
            new DecimalFormat("0.00", new DecimalFormatSymbols(Locale.US));

    private static final String[] CATS_EXPENSE = new String[]{
            "餐饮", "交通", "购物", "居家", "娱乐", "医疗", "学习", "其他"};
    private static final String[] CATS_INCOME = new String[]{
            "工资", "奖金", "理财", "报销", "红包", "其他"};
    private static final String[] FILTERS = new String[]{
            "全部记录", "只看收入", "只看支出"};

    private static final String TEXT_ERR = "操作失败，请重试";
    private static final String TEXT_NO_CATEGORY = "未分类";

    private LedgerRepository repo;
    private LedgerAdapter adapter;

    private TextView tvMonth;
    private TextView tvIncome;
    private TextView tvExpense;
    private TextView tvBalance;
    private TextView tvEmpty;
    private ListView lvRecords;
    private Spinner spFilter;

    /** 当前列表显示的数据（顺序与 adapter 一致，供点击 / 长按使用）。 */
    private final List<LedgerRecord> shown = new ArrayList<LedgerRecord>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemePrefs.applySaved(this);
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_ledger);
        } catch (Exception e) {
            toast("记账本加载失败");
            finish();
            return;
        }

        try {
            repo = new LedgerRepository(this);
            adapter = new LedgerAdapter(this);

            tvMonth = (TextView) findViewById(R.id.tvMonth);
            tvIncome = (TextView) findViewById(R.id.tvIncome);
            tvExpense = (TextView) findViewById(R.id.tvExpense);
            tvBalance = (TextView) findViewById(R.id.tvBalance);
            tvEmpty = (TextView) findViewById(R.id.tvEmpty);
            lvRecords = (ListView) findViewById(R.id.lvRecords);
            spFilter = (Spinner) findViewById(R.id.spFilter);

            View btnBack = findViewById(R.id.btnBack);
            if (btnBack != null) {
                btnBack.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        finish();
                    }
                });
            }

            if (lvRecords != null) {
                lvRecords.setAdapter(adapter);
                lvRecords.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                    @Override
                    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                        if (position >= 0 && position < shown.size()) showDetail(shown.get(position));
                    }
                });
                lvRecords.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
                    @Override
                    public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                        if (position >= 0 && position < shown.size()) {
                            confirmDelete(shown.get(position));
                            return true;
                        }
                        return false;
                    }
                });
            }

            View btnAdd = findViewById(R.id.btnAdd);
            if (btnAdd != null) {
                btnAdd.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showRecordDialog(null);
                    }
                });
            }

            // 「本月分类统计」入口（布局里不存在时忽略，不影响其他功能）
            View btnStats = findViewById(R.id.btnStats);
            if (btnStats != null) {
                btnStats.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showMonthlyStats();
                    }
                });
            }

            if (spFilter != null) {
                ArrayAdapter<String> fa = new ArrayAdapter<String>(this,
                        android.R.layout.simple_spinner_item, FILTERS);
                fa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spFilter.setAdapter(fa);
                spFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        reload();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                });
            }
        } catch (Exception e) {
            toast(TEXT_ERR);
            return;
        }

        reload();
    }

    // ---------------- 数据刷新 ----------------

    private void reload() {
        try {
            if (repo == null || adapter == null) return;
            List<LedgerRecord> all = repo.all();
            shown.clear();
            int filter = spFilter == null ? 0 : spFilter.getSelectedItemPosition();
            if (all != null) {
                for (LedgerRecord r : all) {
                    if (r == null) continue;
                    if (filter == 1 && !r.isIncome()) continue;
                    if (filter == 2 && r.isIncome()) continue;
                    shown.add(r);
                }
            }
            adapter.submit(shown);

            boolean empty = shown.isEmpty();
            if (tvEmpty != null) tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            if (lvRecords != null) lvRecords.setVisibility(empty ? View.GONE : View.VISIBLE);

            updateSummary(all);
        } catch (Exception e) {
            // 刷新失败时保留上一次的界面内容，不闪退
        }
    }

    /** 汇总本月收入 / 支出 / 结余（金额单位：分）。 */
    private void updateSummary(List<LedgerRecord> all) {
        long income = 0L;
        long expense = 0L;
        try {
            Calendar now = Calendar.getInstance();
            int year = now.get(Calendar.YEAR);
            int month = now.get(Calendar.MONTH);
            String prefix = new SimpleDateFormat("yyyy-MM", Locale.US).format(now.getTime()) + "-";
            if (tvMonth != null) tvMonth.setText(year + "年" + (month + 1) + "月");

            if (all != null) {
                for (LedgerRecord r : all) {
                    if (r == null) continue;
                    if (!isInMonth(r, year, month, prefix, now)) continue;
                    if (r.isIncome()) income += r.amountCents;
                    else expense += r.amountCents;
                }
            }
        } catch (Exception ignored) {
        }
        if (tvIncome != null) tvIncome.setText("+" + formatMoney(income));
        if (tvExpense != null) tvExpense.setText("-" + formatMoney(expense));
        if (tvBalance != null) tvBalance.setText(formatMoney(income - expense));
    }

    /** 判断一条记录是否属于指定年月（优先用 yyyy-MM-dd 字符串，缺失时回退到创建时间）。 */
    private boolean isInMonth(LedgerRecord r, int year, int month, String prefix, Calendar now) {
        if (r == null) return false;
        try {
            String d = r.date == null ? "" : r.date.trim();
            if (d.length() >= 10) {
                return prefix != null && d.startsWith(prefix);
            }
            Calendar t = Calendar.getInstance();
            long ts = r.createdAt <= 0L
                    ? (now == null ? System.currentTimeMillis() : now.getTimeInMillis())
                    : r.createdAt;
            t.setTimeInMillis(ts);
            return t.get(Calendar.YEAR) == year && t.get(Calendar.MONTH) == month;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------------- 本月分类统计 ----------------

    /** 按分类汇总本月的收入 / 支出，弹出统计对话框。 */
    private void showMonthlyStats() {
        try {
            if (repo == null) return;
            Calendar now = Calendar.getInstance();
            int year = now.get(Calendar.YEAR);
            int month = now.get(Calendar.MONTH);
            String prefix = new SimpleDateFormat("yyyy-MM", Locale.US).format(now.getTime()) + "-";

            Map<String, Long> incomeMap = new LinkedHashMap<String, Long>();
            Map<String, Long> expenseMap = new LinkedHashMap<String, Long>();
            long totalIncome = 0L;
            long totalExpense = 0L;

            List<LedgerRecord> all = repo.all();
            if (all != null) {
                for (LedgerRecord r : all) {
                    if (r == null) continue;
                    if (!isInMonth(r, year, month, prefix, now)) continue;
                    String cat = (r.category == null || r.category.trim().isEmpty())
                            ? TEXT_NO_CATEGORY : r.category.trim();
                    if (r.isIncome()) {
                        totalIncome += r.amountCents;
                        accumulate(incomeMap, cat, r.amountCents);
                    } else {
                        totalExpense += r.amountCents;
                        accumulate(expenseMap, cat, r.amountCents);
                    }
                }
            }

            String msg = buildStatSection("本月支出  ", "-", totalExpense, expenseMap)
                    + "\n\n" + buildStatSection("本月收入  ", "+", totalIncome, incomeMap)
                    + "\n\n本月结余  " + formatMoney(totalIncome - totalExpense);

            new AlertDialog.Builder(this)
                    .setTitle(year + "年" + (month + 1) + "月分类统计")
                    .setMessage(msg)
                    .setNegativeButton("关闭", null)
                    .show();
        } catch (Exception e) {
            toast(TEXT_ERR);
        }
    }

    private void accumulate(Map<String, Long> map, String cat, long cents) {
        if (map == null || cat == null || cents <= 0L) return;
        try {
            Long old = map.get(cat);
            map.put(cat, (old == null ? 0L : old.longValue()) + cents);
        } catch (Exception ignored) {
        }
    }

    private String buildStatSection(String title, String sign, long total, Map<String, Long> map) {
        StringBuilder sb = new StringBuilder();
        try {
            sb.append(title == null ? "" : title)
                    .append(sign == null ? "" : sign)
                    .append(formatMoney(total));
            if (map == null || map.isEmpty()) {
                sb.append("\n  （本月暂无记录）");
                return sb.toString();
            }
            List<CategoryStat> list = new ArrayList<CategoryStat>();
            for (Map.Entry<String, Long> e : map.entrySet()) {
                if (e == null) continue;
                long v = e.getValue() == null ? 0L : e.getValue().longValue();
                list.add(new CategoryStat(e.getKey(), v));
            }
            Collections.sort(list, new Comparator<CategoryStat>() {
                @Override
                public int compare(CategoryStat a, CategoryStat b) {
                    if (a == null || b == null) return 0;
                    return Long.compare(b.totalCents, a.totalCents);
                }
            });
            int maxItems = Math.min(list.size(), 8);
            for (int i = 0; i < maxItems; i++) {
                CategoryStat s = list.get(i);
                if (s == null) continue;
                String pct = "";
                if (total > 0L) {
                    long p = Math.round(s.totalCents * 100.0d / (double) total);
                    pct = "  " + p + "%";
                }
                sb.append("\n  ").append(s.category).append("  ")
                        .append(formatMoney(s.totalCents)).append(pct);
            }
            if (list.size() > maxItems) {
                sb.append("\n  … 共 ").append(list.size()).append(" 个分类");
            }
        } catch (Exception ignored) {
        }
        return sb.toString();
    }

    private String formatMoney(long cents) {
        try {
            if (cents < 0) {
                long v = cents == Long.MIN_VALUE ? Long.MAX_VALUE : -cents;
                return "-" + MONEY.format(v / 100.0);
            }
            return MONEY.format(cents / 100.0);
        } catch (Exception e) {
            return "0.00";
        }
    }

    private String formatCentsPlain(long cents) {
        try {
            if (cents <= 0) return "";
            return PLAIN.format(cents / 100.0d);
        } catch (Exception e) {
            return "";
        }
    }

    private String formatDate(long millis) {
        try {
            long t = millis <= 0 ? System.currentTimeMillis() : millis;
            return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(t));
        } catch (Exception e) {
            return "";
        }
    }

    // ---------------- 记一笔 / 编辑 ----------------

    private void showRecordDialog(final LedgerRecord editing) {
        if (repo == null) return;
        try {
            LayoutInflater inflater = LayoutInflater.from(this);
            View v = inflater.inflate(R.layout.dialog_add_record, null);

            final RadioGroup rgType = (RadioGroup) v.findViewById(R.id.rgType);
            final EditText etAmount = (EditText) v.findViewById(R.id.etAmount);
            final EditText etNote = (EditText) v.findViewById(R.id.etNote);
            final Spinner spCategory = (Spinner) v.findViewById(R.id.spCategory);
            final TextView tvDate = (TextView) v.findViewById(R.id.tvDate);

            final boolean isIncome = editing != null && editing.isIncome();
            final String[] dateHolder = new String[]{formatDate(System.currentTimeMillis())};
            if (editing != null && editing.date != null && editing.date.trim().length() >= 10) {
                dateHolder[0] = editing.date.trim();
            }

            setCategories(spCategory, isIncome ? CATS_INCOME : CATS_EXPENSE,
                    editing == null ? null : editing.category);

            if (rgType != null) {
                rgType.check(isIncome ? R.id.rbIncome : R.id.rbExpense);
                rgType.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(RadioGroup group, int checkedId) {
                        boolean inc = checkedId == R.id.rbIncome;
                        setCategories(spCategory, inc ? CATS_INCOME : CATS_EXPENSE, null);
                    }
                });
            }

            if (editing != null) {
                if (etAmount != null) etAmount.setText(formatCentsPlain(editing.amountCents));
                if (etNote != null) etNote.setText(editing.note == null ? "" : editing.note);
            }

            if (tvDate != null) {
                tvDate.setText("日期：" + dateHolder[0]);
                tvDate.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View w) {
                        pickDate(dateHolder, tvDate);
                    }
                });
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle(editing == null ? "记一笔" : "编辑记录");
            builder.setView(v);
            builder.setNegativeButton("取消", null);
            builder.setPositiveButton("保存", null);

            final AlertDialog dialog = builder.create();
            dialog.show();

            if (dialog.getButton(DialogInterface.BUTTON_POSITIVE) != null) {
                dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View w) {
                        try {
                            String txt = (etAmount == null || etAmount.getText() == null)
                                    ? "" : etAmount.getText().toString();
                            // 容错：去掉千分位逗号（中英文）与空格，避免误判格式错误
                            txt = txt.replace(",", "").replace("，", "").replace(" ", "").trim();
                            if (txt.isEmpty()) {
                                toast("请输入金额");
                                return;
                            }
                            double amount;
                            try {
                                amount = Double.parseDouble(txt);
                            } catch (NumberFormatException nfe) {
                                toast("金额格式不正确");
                                return;
                            }
                            if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
                                toast("金额必须大于 0");
                                return;
                            }
                            long cents = Math.round(amount * 100d);
                            if (cents <= 0) {
                                toast("金额必须大于 0");
                                return;
                            }

                            boolean income = rgType != null
                                    && rgType.getCheckedRadioButtonId() == R.id.rbIncome;
                            int type = income ? LedgerRepository.TYPE_INCOME : LedgerRepository.TYPE_EXPENSE;

                            String cat = "";
                            if (spCategory != null && spCategory.getSelectedItem() != null) {
                                cat = String.valueOf(spCategory.getSelectedItem()).trim();
                            }
                            if (cat.isEmpty()) {
                                cat = income ? CATS_INCOME[0] : CATS_EXPENSE[0];
                            }
                            String note = (etNote == null || etNote.getText() == null)
                                    ? "" : etNote.getText().toString().trim();
                            String date = dateHolder[0] == null || dateHolder[0].trim().isEmpty()
                                    ? formatDate(System.currentTimeMillis()) : dateHolder[0];

                            boolean ok;
                            if (editing == null) {
                                ok = repo.addCents(type, cat, cents, note, date, System.currentTimeMillis()) > 0;
                            } else {
                                ok = repo.update(editing.id, type, cat, cents, note, date);
                            }

                            if (ok) {
                                dialog.dismiss();
                                reload();
                                toast(editing == null ? "已保存" : "已更新");
                            } else {
                                toast(TEXT_ERR);
                            }
                        } catch (Exception e) {
                            toast(TEXT_ERR);
                        }
                    }
                });
            }
        } catch (Exception e) {
            toast(TEXT_ERR);
        }
    }

    private void pickDate(final String[] dateHolder, final TextView tvDate) {
        try {
            Calendar c = Calendar.getInstance();
            try {
                Date parsed = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateHolder[0]);
                if (parsed != null) c.setTime(parsed);
            } catch (Exception ignored) {
            }
            DatePickerDialog dpd = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
                @Override
                public void onDateSet(DatePicker view, int year, int monthOfYear, int dayOfMonth) {
                    try {
                        Calendar picked = Calendar.getInstance();
                        picked.set(year, monthOfYear, dayOfMonth);
                        dateHolder[0] = formatDate(picked.getTimeInMillis());
                        if (tvDate != null) {
                            tvDate.setText("日期：" + dateHolder[0]);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            dpd.show();
        } catch (Exception e) {
            toast(TEXT_ERR);
        }
    }

    private void setCategories(Spinner sp, String[] cats, String preselect) {
        if (sp == null) return;
        try {
            String[] data = (cats == null || cats.length == 0)
                    ? new String[]{CATS_EXPENSE[CATS_EXPENSE.length - 1]} : cats;
            ArrayAdapter<String> a = new ArrayAdapter<String>(this,
                    android.R.layout.simple_spinner_item, data);
            a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            sp.setAdapter(a);
            if (preselect != null) {
                for (int i = 0; i < data.length; i++) {
                    if (preselect.equals(data[i])) {
                        sp.setSelection(i);
                        break;
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    // ---------------- 明细 / 删除 ----------------

    private void showDetail(final LedgerRecord r) {
        if (r == null) return;
        try {
            boolean income = r.isIncome();
            String cat = (r.category == null || r.category.trim().isEmpty())
                    ? TEXT_NO_CATEGORY : r.category.trim();
            String note = (r.note == null || r.note.trim().isEmpty()) ? "无备注" : r.note.trim();
            String date = (r.date == null || r.date.trim().isEmpty()) ? "-" : r.date.trim();
            String money = formatMoney(r.amountCents);

            String msg = "类型：" + (income ? "收入" : "支出")
                    + "\n分类：" + cat
                    + "\n金额：" + (income ? "+" : "-") + money
                    + "\n备注：" + note
                    + "\n日期：" + date;

            new AlertDialog.Builder(this)
                    .setTitle("账目明细")
                    .setMessage(msg)
                    .setNegativeButton("关闭", null)
                    .setNeutralButton("删除", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int which) {
                            confirmDelete(r);
                        }
                    })
                    .setPositiveButton("编辑", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int which) {
                            showRecordDialog(r);
                        }
                    })
                    .show();
        } catch (Exception e) {
            toast(TEXT_ERR);
        }
    }

    private void confirmDelete(final LedgerRecord r) {
        if (r == null) return;
        try {
            String cat = (r.category == null || r.category.trim().isEmpty())
                    ? TEXT_NO_CATEGORY : r.category.trim();
            new AlertDialog.Builder(this)
                    .setTitle("删除这条账目？")
                    .setMessage("分类：" + cat + "\n金额：" + formatMoney(r.amountCents)
                            + "\n删除后无法恢复。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int which) {
                            doDelete(r);
                        }
                    })
                    .show();
        } catch (Exception e) {
            toast(TEXT_ERR);
        }
    }

    private void doDelete(LedgerRecord r) {
        if (r == null || repo == null) return;
        try {
            if (repo.delete(r.id)) {
                reload();
                toast("已删除");
            } else {
                toast(TEXT_ERR);
            }
        } catch (Exception e) {
            toast(TEXT_ERR);
        }
    }

    // ---------------- 工具 ----------------

    private void toast(String msg) {
        try {
            Toast.makeText(this, msg == null ? "" : msg, Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (repo != null) repo.close();
        } catch (Exception ignored) {
        }
    }
}