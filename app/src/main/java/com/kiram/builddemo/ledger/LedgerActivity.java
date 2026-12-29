package com.kiram.builddemo.ledger;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.kiram.builddemo.R;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 记账本主界面：顶部本月收支概览，中间筛选，下面是账目列表。
 * 点「记一笔」弹出输入框；点某条看明细；长按删除。
 */
public class LedgerActivity extends Activity {

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");

    private LedgerRepository repo;
    private LedgerAdapter adapter;

    private TextView tvMonth;
    private TextView tvIncome;
    private TextView tvExpense;
    private TextView tvBalance;
    private TextView tvEmpty;
    private ListView lvRecords;
    private Spinner spFilter;

    /** 当前列表里显示的数据（和 adapter 里的顺序一致，供点击/长按使用）。 */
    private final List<LedgerRecord> shown = new ArrayList<LedgerRecord>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_ledger);
        } catch (Exception e) {
            toast(getString(R.string.ledger_error));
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
                        showAddDialog();
                    }
                });
            }

            if (spFilter != null) {
                ArrayAdapter<CharSequence> fa = ArrayAdapter.createFromResource(
                        this, R.array.ledger_filter, android.R.layout.simple_spinner_item);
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
            toast(getString(R.string.ledger_error));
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
            for (LedgerRecord r : all) {
                if (r == null) continue;
                if (filter == 1 && r.type != LedgerRepository.TYPE_EXPENSE) continue;
                if (filter == 2 && r.type != LedgerRepository.TYPE_INCOME) continue;
                shown.add(r);
            }
            adapter.submit(shown);

            boolean empty = shown.isEmpty();
            if (tvEmpty != null) tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            if (lvRecords != null) lvRecords.setVisibility(empty ? View.GONE : View.VISIBLE);

            updateSummary(all);
        } catch (Exception e) {
            // 刷新失败时保持上一次的界面内容，不闪退
        }
    }

    private void updateSummary(List<LedgerRecord> all) {
        double income = 0d;
        double expense = 0d;
        try {
            Calendar now = Calendar.getInstance();
            int year = now.get(Calendar.YEAR);
            int month = now.get(Calendar.MONTH);
            if (all != null) {
                for (LedgerRecord r : all) {
                    if (r == null) continue;
                    Calendar t = Calendar.getInstance();
                    t.setTimeInMillis(r.createdAt <= 0 ? now.getTimeInMillis() : r.createdAt);
                    if (t.get(Calendar.YEAR) != year || t.get(Calendar.MONTH) != month) continue;
                    if (r.type == LedgerRepository.TYPE_INCOME) income += r.amount;
                    else expense += r.amount;
                }
            }
            if (tvMonth != null) tvMonth.setText(getString(R.string.ledger_month_fmt, year, month + 1));
        } catch (Exception ignored) {
        }
        if (tvIncome != null) tvIncome.setText(formatMoney(income));
        if (tvExpense != null) tvExpense.setText(formatMoney(expense));
        if (tvBalance != null) tvBalance.setText(formatMoney(income - expense));
    }

    private String formatMoney(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "0.00";
        try {
            return MONEY.format(v);
        } catch (Exception e) {
            return "0.00";
        }
    }

    // ---------------- 记一笔 ----------------

    private void showAddDialog() {
        if (repo == null) return;
        try {
            LayoutInflater inflater = LayoutInflater.from(this);
            View v = inflater.inflate(R.layout.dialog_add_record, null);

            final RadioGroup rgType = (RadioGroup) v.findViewById(R.id.rgType);
            final EditText etAmount = (EditText) v.findViewById(R.id.etAmount);
            final EditText etNote = (EditText) v.findViewById(R.id.etNote);
            final Spinner spCategory = (Spinner) v.findViewById(R.id.spCategory);

            final String[] expenseCats = safeArray(R.array.ledger_categories_expense);
            final String[] incomeCats = safeArray(R.array.ledger_categories_income);
            setCategories(spCategory, expenseCats);

            if (rgType != null) {
                rgType.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(RadioGroup group, int checkedId) {
                        boolean income = checkedId == R.id.rbIncome;
                        setCategories(spCategory, income ? incomeCats : expenseCats);
                    }
                });
            }

            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle(R.string.ledger_add_title);
            builder.setView(v);
            builder.setNegativeButton(R.string.cancel, null);
            builder.setPositiveButton(R.string.ledger_save, null);

            final AlertDialog dialog = builder.create();
            dialog.show();

            if (dialog.getButton(DialogInterface.BUTTON_POSITIVE) != null) {
                dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View w) {
                        try {
                            String txt = etAmount == null || etAmount.getText() == null
                                    ? "" : etAmount.getText().toString().trim();
                            if (txt.isEmpty()) {
                                toast(getString(R.string.ledger_amount_empty));
                                return;
                            }
                            double amount;
                            try {
                                amount = Double.parseDouble(txt);
                            } catch (NumberFormatException nfe) {
                                toast(getString(R.string.ledger_amount_invalid));
                                return;
                            }
                            if (amount <= 0 || Double.isNaN(amount) || Double.isInfinite(amount)) {
                                toast(getString(R.string.ledger_amount_invalid));
                                return;
                            }
                            int type = (rgType != null && rgType.getCheckedRadioButtonId() == R.id.rbIncome)
                                    ? LedgerRepository.TYPE_INCOME : LedgerRepository.TYPE_EXPENSE;
                            String cat = "";
                            if (spCategory != null && spCategory.getSelectedItem() != null) {
                                cat = String.valueOf(spCategory.getSelectedItem());
                            }
                            String note = etNote == null || etNote.getText() == null
                                    ? "" : etNote.getText().toString().trim();

                            long id = repo.add(type, cat, amount, note, System.currentTimeMillis());
                            if (id > 0) {
                                dialog.dismiss();
                                reload();
                                toast(getString(R.string.ledger_saved));
                            } else {
                                toast(getString(R.string.ledger_error));
                            }
                        } catch (Exception e) {
                            toast(getString(R.string.ledger_error));
                        }
                    }
                });
            }
        } catch (Exception e) {
            toast(getString(R.string.ledger_error));
        }
    }

    private String[] safeArray(int arrayRes) {
        try {
            String[] a = getResources().getStringArray(arrayRes);
            return a == null ? new String[0] : a;
        } catch (Exception e) {
            return new String[0];
        }
    }

    private void setCategories(Spinner sp, String[] cats) {
        if (sp == null) return;
        try {
            String[] data = (cats == null || cats.length == 0) ? new String[]{""} : cats;
            ArrayAdapter<String> a = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, data);
            a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            sp.setAdapter(a);
        } catch (Exception ignored) {
        }
    }

    // ---------------- 明细 / 删除 ----------------

    private void showDetail(final LedgerRecord r) {
        if (r == null) return;
        try {
            boolean income = r.type == LedgerRepository.TYPE_INCOME;
            String money = (income ? "+" : "-") + formatMoney(r.amount);
            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    .format(new Date(r.createdAt <= 0 ? System.currentTimeMillis() : r.createdAt));
            String cat = r.category == null || r.category.trim().isEmpty()
                    ? getString(R.string.ledger_no_category) : r.category;
            String note = r.note == null || r.note.trim().isEmpty()
                    ? getString(R.string.ledger_no_note) : r.note;

            String msg = getString(R.string.ledger_detail_type_fmt,
                    getString(income ? R.string.ledger_type_income : R.string.ledger_type_expense))
                    + "\n" + getString(R.string.ledger_detail_category_fmt, cat)
                    + "\n" + getString(R.string.ledger_detail_amount_fmt, money)
                    + "\n" + getString(R.string.ledger_detail_note_fmt, note)
                    + "\n" + getString(R.string.ledger_detail_time_fmt, time);

            new AlertDialog.Builder(this)
                    .setTitle(R.string.ledger_detail_title)
                    .setMessage(msg)
                    .setNegativeButton(R.string.ledger_close, null)
                    .setNeutralButton(R.string.ledger_delete, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int which) {
                            doDelete(r);
                        }
                    })
                    .show();
        } catch (Exception e) {
            toast(getString(R.string.ledger_error));
        }
    }

    private void confirmDelete(final LedgerRecord r) {
        if (r == null) return;
        try {
            String cat = r.category == null || r.category.trim().isEmpty()
                    ? getString(R.string.ledger_no_category) : r.category;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.ledger_delete_title)
                    .setMessage(getString(R.string.ledger_delete_msg, cat, formatMoney(r.amount)))
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.ledger_delete, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int which) {
                            doDelete(r);
                        }
                    })
                    .show();
        } catch (Exception e) {
            toast(getString(R.string.ledger_error));
        }
    }

    private void doDelete(LedgerRecord r) {
        if (r == null || repo == null) return;
        try {
            if (repo.delete(r.id)) {
                reload();
                toast(getString(R.string.ledger_deleted));
            } else {
                toast(getString(R.string.ledger_error));
            }
        } catch (Exception e) {
            toast(getString(R.string.ledger_error));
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