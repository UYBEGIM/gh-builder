package com.alive.checkin;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_NOTIFY = 1001;
    private static final int REQ_SMS = 1002;

    private DBHelper db;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);

    private LinearLayout pageCheckin;
    private LinearLayout pageRecords;
    private ScrollView pageSettings;

    private TextView tabCheckin;
    private TextView tabRecords;
    private TextView tabSettings;

    private TextView textStatus;
    private TextView textElapsed;
    private TextView textLastCheckin;

    private TextView textRecordsCount;
    private TextView textRecordsEmpty;
    private ListView listRecords;

    private LinearLayout containerContacts;
    private EditText editName;
    private EditText editPhone;
    private RadioGroup radioGroup;
    private RadioButton radio24;
    private RadioButton radio48;
    private RadioButton radio72;
    private TextView btnNotifyPerm;
    private TextView btnSmsPerm;

    private CheckinAdapter adapter;
    private int currentTab = 0;
    private boolean updatingSettings = false;

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            try {
                if (currentTab == 0) {
                    refreshElapsed();
                }
            } catch (Throwable ignored) {
            }
            try {
                handler.postDelayed(this, 1000);
            } catch (Throwable ignored) {
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);
        } catch (Throwable ignored) {
        }
        try {
            db = DBHelper.get(this);
        } catch (Throwable ignored) {
        }
        try {
            bindViews();
            initListeners();
        } catch (Throwable ignored) {
        }
        try {
            adapter = new CheckinAdapter();
            if (listRecords != null) {
                listRecords.setAdapter(adapter);
                listRecords.setEmptyView(textRecordsEmpty);
            }
        } catch (Throwable ignored) {
        }
        try {
            switchTab(0);
            loadRecords();
            loadSettings();
        } catch (Throwable ignored) {
        }
        try {
            ReminderScheduler.schedule(this);
        } catch (Throwable ignored) {
        }
        try {
            Prefs.get(this).getFirstRunTime();
        } catch (Throwable ignored) {
        }
    }

    private void bindViews() {
        try {
            pageCheckin = (LinearLayout) findViewById(R.id.pageCheckin);
            pageRecords = (LinearLayout) findViewById(R.id.pageRecords);
            pageSettings = (ScrollView) findViewById(R.id.pageSettings);

            tabCheckin = (TextView) findViewById(R.id.tabCheckin);
            tabRecords = (TextView) findViewById(R.id.tabRecords);
            tabSettings = (TextView) findViewById(R.id.tabSettings);

            textStatus = (TextView) findViewById(R.id.textStatus);
            textElapsed = (TextView) findViewById(R.id.textElapsed);
            textLastCheckin = (TextView) findViewById(R.id.textLastCheckin);

            textRecordsCount = (TextView) findViewById(R.id.textRecordsCount);
            textRecordsEmpty = (TextView) findViewById(R.id.textRecordsEmpty);
            listRecords = (ListView) findViewById(R.id.listRecords);

            containerContacts = (LinearLayout) findViewById(R.id.containerContacts);
            editName = (EditText) findViewById(R.id.editName);
            editPhone = (EditText) findViewById(R.id.editPhone);
            radioGroup = (RadioGroup) findViewById(R.id.radioGroup);
            radio24 = (RadioButton) findViewById(R.id.radio24);
            radio48 = (RadioButton) findViewById(R.id.radio48);
            radio72 = (RadioButton) findViewById(R.id.radio72);
            btnNotifyPerm = (TextView) findViewById(R.id.btnNotifyPerm);
            btnSmsPerm = (TextView) findViewById(R.id.btnSmsPerm);
        } catch (Throwable ignored) {
        }
    }

    private void initListeners() {
        try {
            View v = findViewById(R.id.btnCheckin);
            if (v != null) {
                v.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        doCheckin();
                    }
                });
            }
        } catch (Throwable ignored) {
        }

        try {
            if (tabCheckin != null) {
                tabCheckin.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        switchTab(0);
                    }
                });
            }
            if (tabRecords != null) {
                tabRecords.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        switchTab(1);
                    }
                });
            }
            if (tabSettings != null) {
                tabSettings.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        switchTab(2);
                    }
                });
            }
        } catch (Throwable ignored) {
        }

        try {
            View v = findViewById(R.id.btnMakeup);
            if (v != null) {
                v.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        showMakeupDialog();
                    }
                });
            }
            View v2 = findViewById(R.id.btnExport);
            if (v2 != null) {
                v2.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        doExport();
                    }
                });
            }
        } catch (Throwable ignored) {
        }

        try {
            if (listRecords != null) {
                listRecords.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                    @Override
                    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                        try {
                            if (adapter == null) {
                                return;
                            }
                            DBHelper.Checkin c = adapter.getItemAt(position);
                            if (c != null) {
                                showNoteDialog(c);
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                });
                listRecords.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
                    @Override
                    public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                        try {
                            if (adapter == null) {
                                return true;
                            }
                            DBHelper.Checkin c = adapter.getItemAt(position);
                            if (c != null) {
                                confirmDeleteRecord(c);
                            }
                        } catch (Throwable ignored) {
                        }
                        return true;
                    }
                });
            }
        } catch (Throwable ignored) {
        }

        try {
            View v = findViewById(R.id.btnAddContact);
            if (v != null) {
                v.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        addContact();
                    }
                });
            }
        } catch (Throwable ignored) {
        }

        try {
            if (radioGroup != null) {
                radioGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(RadioGroup group, int checkedId) {
                        if (updatingSettings) {
                            return;
                        }
                        int h = 24;
                        if (checkedId == R.id.radio48) {
                            h = 48;
                        } else if (checkedId == R.id.radio72) {
                            h = 72;
                        }
                        try {
                            Prefs.get(MainActivity.this).setThresholdHours(h);
                            ReminderScheduler.schedule(MainActivity.this);
                            refreshElapsed();
                            toast(getString(R.string.threshold_changed, h));
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        } catch (Throwable ignored) {
        }

        try {
            if (btnNotifyPerm != null) {
                btnNotifyPerm.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        requestPerm(Manifest.permission.POST_NOTIFICATIONS, REQ_NOTIFY);
                    }
                });
            }
            if (btnSmsPerm != null) {
                btnSmsPerm.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        requestPerm(Manifest.permission.SEND_SMS, REQ_SMS);
                    }
                });
            }
        } catch (Throwable ignored) {
        }

        try {
            View v = findViewById(R.id.btnBattery);
            if (v != null) {
                v.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        openBatterySettings();
                    }
                });
            }
            View v2 = findViewById(R.id.btnClear);
            if (v2 != null) {
                v2.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        confirmClearAll();
                    }
                });
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            handler.removeCallbacks(tickRunnable);
            handler.post(tickRunnable);
            refreshElapsed();
            loadRecords();
            loadContacts();
            updatePermState();
        } catch (Throwable ignored) {
        }
        try {
            OverdueChecker.check(this);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            handler.removeCallbacks(tickRunnable);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            handler.removeCallbacks(tickRunnable);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        try {
            updatePermState();
            boolean ok = grantResults != null && grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            toast(getString(ok ? R.string.perm_granted : R.string.perm_denied));
        } catch (Throwable ignored) {
        }
    }

    private void switchTab(int index) {
        currentTab = index;
        try {
            if (pageCheckin != null) {
                pageCheckin.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
            }
            if (pageRecords != null) {
                pageRecords.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
            }
            if (pageSettings != null) {
                pageSettings.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
            }
            TextView[] tabs = new TextView[]{tabCheckin, tabRecords, tabSettings};
            for (int i = 0; i < tabs.length; i++) {
                if (tabs[i] == null) {
                    continue;
                }
                tabs[i].setTextColor(i == index ? color(R.color.primary) : color(R.color.textDim));
                tabs[i].setBackgroundColor(i == index ? 0xFF262626 : color(R.color.card));
            }
            if (index == 0) {
                refreshElapsed();
            } else if (index == 1) {
                loadRecords();
            } else {
                loadSettings();
            }
        } catch (Throwable ignored) {
        }
    }

    private void refreshElapsed() {
        try {
            if (db == null || textElapsed == null || textStatus == null || textLastCheckin == null) {
                return;
            }
            long last = db.getLastCheckinTime();
            long now = System.currentTimeMillis();
            int hours = Prefs.get(this).getThresholdHours();
            if (last <= 0) {
                textElapsed.setText(R.string.elapsed_placeholder);
                textLastCheckin.setText(R.string.last_checkin_none);
                textStatus.setText(R.string.status_idle);
                textStatus.setTextColor(color(R.color.textDim));
                return;
            }
            long diff = now - last;
            if (diff < 0) {
                diff = 0;
            }
            textElapsed.setText(formatDuration(diff));
            textLastCheckin.setText(getString(R.string.label_last_checkin_fmt, timeFmt.format(new Date(last))));
            long limit = hours * 3600L * 1000L;
            if (diff > limit) {
                textStatus.setText(R.string.status_overdue);
                textStatus.setTextColor(color(R.color.danger));
            } else {
                textStatus.setText(R.string.status_normal);
                textStatus.setTextColor(color(R.color.ok));
            }
        } catch (Throwable ignored) {
        }
    }

    private String formatDuration(long ms) {
        if (ms < 0) {
            ms = 0;
        }
        long totalSec = ms / 1000L;
        long d = totalSec / 86400L;
        long h = (totalSec % 86400L) / 3600L;
        long m = (totalSec % 3600L) / 60L;
        long s = totalSec % 60L;
        try {
            return getString(R.string.duration_fmt, (int) d, (int) h, (int) m, (int) s);
        } catch (Throwable t) {
            return "00:00:00";
        }
    }

    private void doCheckin() {
        try {
            if (db == null) {
                toast(R.string.checkin_fail);
                return;
            }
            long now = System.currentTimeMillis();
            long row = db.addCheckin(now, "", DBHelper.TYPE_NORMAL);
            if (row < 0) {
                toast(R.string.checkin_fail);
                return;
            }
            Prefs.get(this).setLastAlertTime(0L);
            try {
                ReminderScheduler.schedule(this);
            } catch (Throwable ignored) {
            }
            refreshElapsed();
            loadRecords();
            toast(R.string.checkin_success);
        } catch (Throwable t) {
            toast(R.string.checkin_fail);
        }
    }

    private void loadRecords() {
        try {
            if (db == null) {
                return;
            }
            List<DBHelper.Checkin> list = db.getAllCheckins();
            if (list == null) {
                list = new ArrayList<DBHelper.Checkin>();
            }
            if (adapter != null) {
                adapter.setData(list);
            }
            if (textRecordsCount != null) {
                textRecordsCount.setText(getString(R.string.records_count_fmt, list.size()));
            }
        } catch (Throwable ignored) {
        }
    }

    private void loadSettings() {
        try {
            int h = Prefs.get(this).getThresholdHours();
            updatingSettings = true;
            if (radio24 != null) {
                radio24.setChecked(h <= 24);
            }
            if (radio48 != null) {
                radio48.setChecked(h > 24 && h <= 48);
            }
            if (radio72 != null) {
                radio72.setChecked(h > 48);
            }
            updatingSettings = false;
            loadContacts();
            updatePermState();
        } catch (Throwable ignored) {
            updatingSettings = false;
        }
    }

    private void updatePermState() {
        try {
            boolean sms = checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
            if (btnSmsPerm != null) {
                btnSmsPerm.setText(getString(R.string.btn_sms_perm) + "：" + getString(sms ? R.string.perm_granted : R.string.perm_denied));
            }
            boolean notify = true;
            if (Build.VERSION.SDK_INT >= 33) {
                notify = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            }
            if (btnNotifyPerm != null) {
                btnNotifyPerm.setText(getString(R.string.btn_notify_perm) + "：" + getString(notify ? R.string.perm_granted : R.string.perm_denied));
            }
        } catch (Throwable ignored) {
        }
    }

    private void requestPerm(String perm, int reqCode) {
        try {
            if (checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED) {
                toast(R.string.perm_granted);
                return;
            }
            requestPermissions(new String[]{perm}, reqCode);
        } catch (Throwable t) {
            toast(R.string.permission_needed);
        }
    }

    private void openBatterySettings() {
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
            toast(R.string.battery_hint);
            return;
        } catch (Throwable ignored) {
        }
        try {
            Intent i2 = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
            startActivity(i2);
        } catch (Throwable t) {
            toast(R.string.battery_unavailable);
        }
    }

    private void loadContacts() {
        try {
            if (containerContacts == null || db == null) {
                return;
            }
            containerContacts.removeAllViews();
            List<DBHelper.Contact> list = db.getAllContacts();
            if (list == null || list.isEmpty()) {
                TextView tv = new TextView(this);
                tv.setText(R.string.empty_contacts);
                tv.setTextSize(18);
                tv.setTextColor(color(R.color.textDim));
                tv.setPadding(dp(14), dp(12), dp(14), dp(12));
                containerContacts.addView(tv);
                return;
            }
            for (int i = 0; i < list.size(); i++) {
                final DBHelper.Contact c = list.get(i);
                if (c == null) {
                    continue;
                }
                TextView tv = new TextView(this);
                String name = c.name == null ? "" : c.name;
                String phone = c.phone == null ? "" : c.phone;
                tv.setText(name + "   " + phone);
                tv.setTextSize(20);
                tv.setTextColor(color(R.color.text));
                tv.setPadding(dp(14), dp(12), dp(14), dp(12));
                tv.setBackgroundResource(R.drawable.bg_card);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(8);
                tv.setLayoutParams(lp);
                tv.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        confirmDeleteContact(c);
                    }
                });
                containerContacts.addView(tv);
            }
        } catch (Throwable ignored) {
        }
    }

    private void addContact() {
        try {
            if (db == null || editName == null || editPhone == null) {
                return;
            }
            String name = editName.getText() == null ? "" : editName.getText().toString().trim();
            String phone = editPhone.getText() == null ? "" : editPhone.getText().toString().trim();
            if (name.length() == 0 || phone.length() == 0) {
                toast(R.string.contact_error);
                return;
            }
            db.addContact(name, phone);
            editName.setText("");
            editPhone.setText("");
            loadContacts();
            toast(R.string.contact_added);
        } catch (Throwable t) {
            toast(R.string.contact_error);
        }
    }

    private void confirmDeleteContact(final DBHelper.Contact c) {
        try {
            if (c == null || db == null) {
                return;
            }
            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(R.string.contact_delete_confirm);
            b.setMessage((c.name == null ? "" : c.name) + "  " + (c.phone == null ? "" : c.phone));
            b.setPositiveButton(R.string.btn_delete, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    try {
                        db.deleteContact(c.id);
                        loadContacts();
                        toast(R.string.contact_deleted);
                    } catch (Throwable ignored) {
                    }
                }
            });
            b.setNegativeButton(R.string.btn_cancel, null);
            b.show();
        } catch (Throwable ignored) {
        }
    }

    private void confirmDeleteRecord(final DBHelper.Checkin c) {
        try {
            if (c == null || db == null) {
                return;
            }
            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(R.string.title_records);
            b.setMessage(R.string.delete_confirm);
            b.setPositiveButton(R.string.btn_delete, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    try {
                        db.deleteCheckin(c.id);
                        loadRecords();
                        refreshElapsed();
                        toast(R.string.deleted);
                    } catch (Throwable ignored) {
                    }
                }
            });
            b.setNegativeButton(R.string.btn_cancel, null);
            b.show();
        } catch (Throwable ignored) {
        }
    }

    private void showMakeupDialog() {
        try {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(20), dp(10), dp(20), dp(10));

            final EditText eDate = new EditText(this);
            eDate.setHint(R.string.hint_date);
            eDate.setSingleLine(true);
            eDate.setTextSize(18);
            eDate.setTextColor(color(R.color.text));

            final EditText eTime = new EditText(this);
            eTime.setHint(R.string.hint_time);
            eTime.setSingleLine(true);
            eTime.setTextSize(18);
            eTime.setTextColor(color(R.color.text));

            final EditText eNote = new EditText(this);
            eNote.setHint(R.string.dialog_note_hint);
            eNote.setTextSize(18);
            eNote.setTextColor(color(R.color.text));

            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
            SimpleDateFormat tf = new SimpleDateFormat("HH:mm", Locale.CHINA);
            long now = System.currentTimeMillis();
            eDate.setText(df.format(new Date(now)));
            eTime.setText(tf.format(new Date(now)));

            box.addView(eDate);
            box.addView(eTime);
            box.addView(eNote);

            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(R.string.dialog_makeup_title);
            b.setView(box);
            b.setPositiveButton(R.string.btn_ok, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    saveMakeup(eDate, eTime, eNote);
                }
            });
            b.setNegativeButton(R.string.btn_cancel, null);
            b.show();
        } catch (Throwable ignored) {
        }
    }

    private void saveMakeup(EditText eDate, EditText eTime, EditText eNote) {
        try {
            if (db == null) {
                return;
            }
            String ds = eDate == null || eDate.getText() == null ? "" : eDate.getText().toString().trim();
            String ts = eTime == null || eTime.getText() == null ? "" : eTime.getText().toString().trim();
            String note = eNote == null || eNote.getText() == null ? "" : eNote.getText().toString().trim();
            long time = -1L;
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
                sdf.setLenient(false);
                Date d = sdf.parse(ds + " " + ts);
                if (d != null) {
                    time = d.getTime();
                }
            } catch (Throwable ignored) {
                time = -1L;
            }
            if (time <= 0) {
                toast(R.string.makeup_time_error);
                return;
            }
            long row = db.addCheckin(time, note, DBHelper.TYPE_MAKEUP);
            if (row < 0) {
                toast(R.string.checkin_fail);
                return;
            }
            loadRecords();
            refreshElapsed();
            toast(R.string.makeup_success);
        } catch (Throwable t) {
            toast(R.string.checkin_fail);
        }
    }

    private void showNoteDialog(final DBHelper.Checkin item) {
        try {
            if (item == null || db == null) {
                return;
            }
            final EditText eNote = new EditText(this);
            eNote.setHint(R.string.dialog_note_hint);
            eNote.setTextSize(18);
            eNote.setTextColor(color(R.color.text));
            if (item.note != null) {
                eNote.setText(item.note);
            }
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(20), dp(10), dp(20), dp(10));
            box.addView(eNote);

            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(R.string.dialog_note_title);
            b.setView(box);
            b.setPositiveButton(R.string.btn_ok, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    try {
                        String note = eNote.getText() == null ? "" : eNote.getText().toString().trim();
                        db.updateCheckinNote(item.id, note);
                        loadRecords();
                        toast(R.string.note_saved);
                    } catch (Throwable ignored) {
                    }
                }
            });
            b.setNegativeButton(R.string.btn_cancel, null);
            b.show();
        } catch (Throwable ignored) {
        }
    }

    private void confirmClearAll() {
        try {
            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(R.string.btn_clear);
            b.setMessage(R.string.clear_confirm);
            b.setPositiveButton(R.string.btn_ok, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    try {
                        if (db != null) {
                            db.clearCheckins();
                            db.clearContacts();
                        }
                        Prefs.get(MainActivity.this).setLastAlertTime(0L);
                        loadRecords();
                        loadContacts();
                        refreshElapsed();
                        toast(R.string.cleared);
                    } catch (Throwable t) {
                        toast(R.string.checkin_fail);
                    }
                }
            });
            b.setNegativeButton(R.string.btn_cancel, null);
            b.show();
        } catch (Throwable ignored) {
        }
    }

    private void doExport() {
        try {
            if (db == null) {
                return;
            }
            List<DBHelper.Checkin> list = db.getAllCheckins();
            if (list == null || list.isEmpty()) {
                toast(R.string.export_empty);
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append(getString(R.string.app_name)).append(" - ").append(getString(R.string.title_records)).append("\n");
            for (int i = 0; i < list.size(); i++) {
                DBHelper.Checkin c = list.get(i);
                if (c == null) {
                    continue;
                }
                try {
                    sb.append(timeFmt.format(new Date(c.time)));
                } catch (Throwable ignored) {
                    sb.append(c.time);
                }
                if (c.type == DBHelper.TYPE_MAKEUP) {
                    sb.append(" [").append(getString(R.string.makeup_tag)).append("]");
                }
                if (c.note != null && c.note.trim().length() > 0) {
                    sb.append(" ").append(getString(R.string.note_prefix, c.note));
                }
                sb.append("\n");
            }
            final String content = sb.toString();
            String path = "";
            try {
                File dir = getExternalFilesDir(null);
                if (dir == null) {
                    dir = getFilesDir();
                }
                if (dir != null) {
                    if (!dir.exists()) {
                        dir.mkdirs();
                    }
                    String name = "checkin_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(new Date()) + ".txt";
                    File f = new File(dir, name);
                    FileOutputStream fos = new FileOutputStream(f);
                    try {
                        fos.write(content.getBytes("UTF-8"));
                        fos.flush();
                    } finally {
                        try {
                            fos.close();
                        } catch (Throwable ignored) {
                        }
                    }
                    path = f.getAbsolutePath();
                }
            } catch (Throwable ignored) {
                path = "";
            }
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("alive", content));
                }
            } catch (Throwable ignored) {
            }
            if (path.length() > 0) {
                toast(getString(R.string.export_success, path));
            } else {
                toast(R.string.copied);
            }

            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(R.string.export_dialog_title);
            b.setMessage(content);
            b.setPositiveButton(R.string.btn_copy, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    try {
                        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("alive", content));
                        }
                        toast(R.string.copied);
                    } catch (Throwable ignored) {
                    }
                }
            });
            b.setNegativeButton(R.string.dialog_close, null);
            b.show();
        } catch (Throwable t) {
            toast(R.string.export_failed);
        }
    }

    private int color(int resId) {
        try {
            return getColor(resId);
        } catch (Throwable t) {
            return 0xFFFFFFFF;
        }
    }

    private int dp(int value) {
        try {
            float d = getResources().getDisplayMetrics().density;
            return (int) (value * d + 0.5f);
        } catch (Throwable t) {
            return value;
        }
    }

    private void toast(int resId) {
        try {
            Toast.makeText(this, resId, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private void toast(String msg) {
        try {
            Toast.makeText(this, msg == null ? "" : msg, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private class CheckinAdapter extends BaseAdapter {

        private List<DBHelper.Checkin> data = new ArrayList<DBHelper.Checkin>();

        void setData(List<DBHelper.Checkin> list) {
            if (list == null) {
                data = new ArrayList<DBHelper.Checkin>();
            } else {
                data = list;
            }
            try {
                notifyDataSetChanged();
            } catch (Throwable ignored) {
            }
        }

        DBHelper.Checkin getItemAt(int position) {
            try {
                if (position < 0 || position >= data.size()) {
                    return null;
                }
                return data.get(position);
            } catch (Throwable t) {
                return null;
            }
        }

        @Override
        public int getCount() {
            try {
                return data.size();
            } catch (Throwable t) {
                return 0;
            }
        }

        @Override
        public Object getItem(int position) {
            return getItemAt(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView;
            try {
                if (v == null) {
                    v = LayoutInflater.from(MainActivity.this).inflate(R.layout.item_checkin, parent, false);
                }
                if (v == null) {
                    v = new TextView(MainActivity.this);
                }
                DBHelper.Checkin item = getItemAt(position);
                TextView tvTime = (TextView) v.findViewById(R.id.textItemTime);
                TextView tvTag = (TextView) v.findViewById(R.id.textItemTag);
                TextView tvNote = (TextView) v.findViewById(R.id.textItemNote);
                if (item != null) {
                    if (tvTime != null) {
                        try {
                            tvTime.setText(timeFmt.format(new Date(item.time)));
                        } catch (Throwable ignored) {
                            tvTime.setText(String.valueOf(item.time));
                        }
                    }
                    if (tvTag != null) {
                        tvTag.setText(R.string.makeup_tag);
                        tvTag.setVisibility(item.type == DBHelper.TYPE_MAKEUP ? View.VISIBLE : View.GONE);
                    }
                    if (tvNote != null) {
                        String note = item.note == null ? "" : item.note.trim();
                        if (note.length() > 0) {
                            tvNote.setText(getString(R.string.note_prefix, note));
                            tvNote.setVisibility(View.VISIBLE);
                        } else {
                            tvNote.setVisibility(View.GONE);
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            return v;
        }
    }
}