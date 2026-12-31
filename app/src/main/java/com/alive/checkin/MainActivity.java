package com.alive.checkin;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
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
    private final SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);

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
            db = new DBHelper(this);
            bindViews();
            initListeners();
            adapter = new CheckinAdapter();
            if (listRecords != null) {
                listRecords.setAdapter(adapter);
                listRecords.setEmptyView(textRecordsEmpty);
            }
            switchTab(0);
            loadRecords();
            loadSettings();
            try {
                ReminderScheduler.schedule(this);
            } catch (Throwable ignored) {
            }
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
                        showCheckinDialog(null);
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
                listRecords.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                    @Override
                    public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                        try {
                            if (adapter == null) {
                                return;
                            }
                            DBHelper.Checkin c = adapter.getItemAt(position);
                            if (c != null) {
                                showCheckinDialog(c);
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                });
                listRecords.setOnItemLongClickListener(new android.widget.AdapterView.OnItemLongClickListener() {
                    @Override
                    public boolean onItemLongClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                        try {
                            if (adapter == null) {
                                return true;
                            }
                            final DBHelper.Checkin c = adapter.getItemAt(position);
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
                            Prefs.setThresholdHours(MainActivity.this, h);
                            ReminderScheduler.schedule(MainActivity.this);
                            refreshElapsed();
                            toast(getString(R.string.msg_threshold_saved, h));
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
            try {
                OverdueChecker.check(this);
            } catch (Throwable ignored) {
            }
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
        try {
            if (db != null) {
                db.close();
            }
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
                tabs[i].setBackgroundResource(i == index ? R.drawable.bg_tab_on : R.drawable.bg_tab_off);
                tabs[i].setTextColor(i == index ? getColor(R.color.primary) : getColor(R.color.textDim));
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
            int hours = Prefs.getThresholdHours(this);
            if (last <= 0) {
                textElapsed.setText(R.string.elapsed_placeholder);
                textLastCheckin.setText(R.string.last_checkin_none);
                textStatus.setText(R.string.status_idle);
                textStatus.setTextColor(getColor(R.color.textDim));
                return;
            }
            long diff = now - last;
            if (diff < 0) {
                diff = 0;
            }
            textElapsed.setText(formatDuration(diff));
            textLastCheckin.setText(getString(R.string.last_checkin_time, fmt.format(new Date(last))));
            long limit = hours * 3600L * 1000L;
            if (diff > limit) {
                textStatus.setText(R.string.status_overdue);
                textStatus.setTextColor(getColor(R.color.danger));
            } else {
                textStatus.setText(getString(R.string.status_normal, formatDuration(limit - diff)));
                textStatus.setTextColor(getColor(R.color.primary));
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
            if (d > 0) {
                return String.format(Locale.CHINA, "%d天 %02d:%02d:%02d", d, h, m, s);
            }
            return String.format(Locale.CHINA, "%02d:%02d:%02d", h, m, s);
        } catch (Throwable t) {
            return "00:00:00";
        }
    }

    private void doCheckin() {
        try {
            long now = System.currentTimeMillis();
            db.insertCheckin(now, "", false);
            Prefs.setLastAlertAt(this, 0);
            ReminderScheduler.schedule(this);
            refreshElapsed();
            loadRecords();
            toast(R.string.checkin_done);
        } catch (Throwable t) {
            toast(R.string.msg_operate_fail);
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
                textRecordsCount.setText(getString(R.string.records_count, list.size()));
            }
        } catch (Throwable ignored) {
        }
    }

    private void loadSettings() {
        try {
            int h = Prefs.getThresholdHours(this);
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

    private void loadContacts() {
        try {
            if (containerContacts == null || db == null) {
                return;
            }
            containerContacts.removeAllViews();
            List<DBHelper.Contact> list = db.getAllContacts();
            if (list == null || list.isEmpty()) {
                TextView tv = new TextView(this);
                tv.setText(R.string.settings_no_contact);
                tv.setTextSize(18);
                tv.setTextColor(getColor(R.color.textDim));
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
                tv.setTextColor(getColor(R.color.text));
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
            if (editName == null || editPhone == null) {
                return;
            }
            String name = editName.getText() == null ? "" : editName.getText().toString().trim();
            String phone = editPhone.getText() == null ? "" : editPhone.getText().toString().trim();
            if (name.length() == 0 || phone.length() == 0) {
                toast(R.string.msg_contact_invalid);
                return;
            }
            db.addContact(name, phone);
            editName.setText("");
            editPhone.setText("");
            loadContacts();
            toast(R.string.msg_contact_added);
        } catch (Throwable t) {
            toast(R.string.msg_operate_fail);
        }
    }

    private void confirmDeleteContact(final DBHelper.Contact c) {
        try {
            if (c == null) {
                return;
            }
            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(R.string.title_confirm);
            b.setMessage(getString(R.string.msg_confirm_delete_contact, c.name == null ? "" : c.name));
            b.setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    try {
                        db.deleteContact(c.id);
                        loadContacts();
                        toast(R.string.msg_contact_deleted);
                    } catch (Throwable ignored) {
                    }
                }
            });
            b.setNegativeButton(R.string.cancel, null);
            b.show();
        } catch (Throwable ignored) {
        }
    }

    private void confirmDeleteRecord(final DBHelper.Checkin c) {
        try {
            if (c == null) {
                return;
            }
            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(R.string.title_confirm);
            b.setMessage(R.string.msg_confirm_delete_record);
            b.setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    try {
                        db.deleteCheckin(c.id);
                        loadRecords();
                        refreshElapsed();
                        toast(R.string.msg_record_deleted);
                    } catch (Throwable ignored) {
                    }
                }
            });
            b.setNegativeButton(R.string.cancel, null);
            b.show();
        } catch (Throwable ignored) {
        }
    }

    private void showCheckinDialog(final DBHelper.Checkin editing) {
        try {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(20), dp(10), dp(20), dp(10));

            final EditText eDate = new EditText(this);
            eDate.setHint(R.string.hint_date);
            eDate.setSingleLine(true);
            eDate.setTextSize(18);
            eDate.setTextColor(getColor(R.color.text));

            final EditText eTime = new EditText(this);
            eTime.setHint(R.string.hint_time);
            eTime.setSingleLine(true);
            eTime.setTextSize(18);
            eTime.setTextColor(getColor(R.color.text));

            final EditText eNote = new EditText(this);
            eNote.setHint(R.string.hint_note);
            eNote.setTextSize(18);
            eNote.setTextColor(getColor(R.color.text));

            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
            SimpleDateFormat tf = new SimpleDateFormat("HH:mm", Locale.CHINA);
            long t = (editing == null) ? System.currentTimeMillis() : editing.time;
            eDate.setText(df.format(new Date(t)));
            eTime.setText(tf.format(new Date(t)));
            if (editing != null && editing.note != null) {
                eNote.setText(editing.note);
            }

            box.addView(eDate);
            box.addView(eTime);
            box.addView(eNote);

            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(editing == null ? R.string.dialog_add_title : R.string.dialog_edit_title);
            b.setView(box);
            b.setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    saveCheckinDialog(editing, eDate, eTime, eNote);
                }
            });
            b.setNegativeButton(R.string.cancel, null);
            b.show();
        } catch (Throwable ignored) {
        }
    }

    private void saveCheckinDialog(DBHelper.Checkin editing, EditText eDate, EditText eTime, EditText eNote) {
        try {
            String ds = eDate.getText() == null ? "" : eDate.getText().toString().trim();
            String ts = eTime.getText() == null ? "" : eTime.getText().toString().trim();
            String note = eNote.getText() == null ? "" : eNote.getText().toString().trim();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
            sdf.setLenient(false);
            Date parsed;
            try {
                parsed = sdf.parse(ds + " " + ts);
                if (parsed == null) {
                    throw new IllegalArgumentException("bad time");
                }
            } catch (Throwable e) {
                toast(R.string.msg_date_invalid);
                return;
            }
            long time = parsed.getTime();
            long now = System.currentTimeMillis();
            if (time > now + 60000L) {
                toast(R.string.msg_future_time);
                return;
            }
            if (editing == null) {
                db.insertCheckin(time, note, true);
            } else {
                db.updateCheckin(editing.id, time, note, true);
            }
            if (time >= db.getLastCheckinTime()) {
                Prefs.setLastAlertAt(this, 0);
            }
            ReminderScheduler.schedule(this);
            loadRecords();
            refreshElapsed();
            toast(R.string.msg_saved);
        } catch (Throwable t) {
            toast(R.string.msg_operate_fail);
        }
    }

    private void doExport() {
        try {
            List<DBHelper.Checkin> list = db.getAllCheckins();
            if (list == null) {
                list = new ArrayList<DBHelper.Checkin>();
            }
            StringBuilder sb = new StringBuilder();
            sb.append(getString(R.string.export_header)).append("\n");
            sb.append(getString(R.string.export_time, fmt.format(new Date()))).append("\n\n");
            if (list.isEmpty()) {
                sb.append(getString(R.string.export_empty)).append("\n");
            } else {
                for (int i = 0; i < list.size(); i++) {
                    DBHelper.Checkin c = list.get(i);
                    if (c == null) {
                        continue;
                    }
                    sb.append(fmt.format(new Date(c.time))).append("  [")
                            .append(getString(c.makeup == 1 ? R.string.tag_makeup : R.string.tag_normal)).append("]");
                    if (c.note != null && c.note.length() > 0) {
                        sb.append("  ").append(getString(R.string.export_note, c.note));
                    }
                    sb.append("\n");
                }
            }
            final String content = sb.toString();

            String savedPath = "";
            try {
                File dir = getExternalFilesDir(null);
                if (dir == null) {
                    dir = getFilesDir();
                }
                if (dir != null) {
                    if (!dir.exists()) {
                        dir.mkdirs();
                    }
                    File f = new File(dir, "checkin_" + System.currentTimeMillis() + ".txt");
                    FileOutputStream fos = new FileOutputStream(f);
                    try {
                        fos.write(content.getBytes("UTF-8"));
                    } finally {
                        fos.close();
                    }
                    savedPath = f.getAbsolutePath();
                }
            } catch (Throwable ignored) {
                savedPath = "";
            }

            String pathText = savedPath.length() > 0
                    ? getString(R.string.msg_export_done, savedPath)
                    : getString(R.string.msg_export_fail);

            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(R.string.export_title);
            b.setMessage(content + "\n" + pathText);
            b.setPositiveButton(R.string.btn_copy, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    copyText(content);
                }
            });
            b.setNegativeButton(R.string.close, null);
            b.show();
        } catch (Throwable t) {
            toast(R.string.msg_export_fail);
        }
    }

    private void copyText(String content) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("checkin", content == null ? "" : content));
                toast(R.string.msg_copied);
            }
        } catch (Throwable ignored) {
        }
    }

    private void confirmClearAll() {
        try {
            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(R.string.title_confirm);
            b.setMessage(R.string.msg_confirm_clear);
            b.setPositiveButton(R.string.confirm, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    try {
                        db.clearAllCheckins();
                        db.clearAllContacts();
                        Prefs.setLastAlertAt(MainActivity.this, 0);
                        Prefs.setThresholdHours(MainActivity.this, 24);
                        ReminderScheduler.schedule(MainActivity.this);
                        loadRecords();
                        loadSettings();
                        refreshElapsed();
                        toast(R.string.msg_cleared);
                    } catch (Throwable ignored) {
                    }
                }
            });
            b.setNegativeButton(R.string.cancel, null);
            b.show();
        } catch (Throwable ignored) {
        }
    }

    private void requestPerm(String perm, int code) {
        try {
            if (checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED) {
                toast(R.string.msg_permission_granted);
                updatePermState();
                return;
            }
            requestPermissions(new String[]{perm}, code);
        } catch (Throwable ignored) {
            toast(R.string.msg_permission_denied);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        try {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        } catch (Throwable ignored) {
        }
        try {
            boolean granted = grantResults != null && grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                toast(R.string.msg_permission_granted);
            } else {
                toast(R.string.msg_permission_denied);
            }
            updatePermState();
        } catch (Throwable ignored) {
        }
    }

    private void updatePermState() {
        try {
            boolean notifyOk = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            if (btnNotifyPerm != null) {
                btnNotifyPerm.setText(notifyOk ? R.string.btn_notify_perm_on : R.string.btn_notify_perm);
            }
        } catch (Throwable ignored) {
        }
        try {
            boolean smsOk = checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
            if (btnSmsPerm != null) {
                btnSmsPerm.setText(smsOk ? R.string.btn_sms_perm_on : R.string.btn_sms_perm);
            }
        } catch (Throwable ignored) {
        }
    }

    private void openBatterySettings() {
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable t) {
            try {
                Intent i2 = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                startActivity(i2);
            } catch (Throwable t2) {
                toast(R.string.msg_battery_fail);
            }
        }
    }

    private int dp(int value) {
        try {
            return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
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

    private void toast(String text) {
        try {
            Toast.makeText(this, text == null ? "" : text, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private class CheckinAdapter extends BaseAdapter {
        private List<DBHelper.Checkin> data = new ArrayList<DBHelper.Checkin>();

        public void setData(List<DBHelper.Checkin> list) {
            this.data = list == null ? new ArrayList<DBHelper.Checkin>() : list;
            try {
                notifyDataSetChanged();
            } catch (Throwable ignored) {
            }
        }

        public DBHelper.Checkin getItemAt(int position) {
            try {
                if (position >= 0 && position < data.size()) {
                    return data.get(position);
                }
            } catch (Throwable ignored) {
            }
            return null;
        }

        @Override
        public int getCount() {
            return data == null ? 0 : data.size();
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
                    v = getLayoutInflater().inflate(R.layout.item_checkin, parent, false);
                }
                DBHelper.Checkin c = getItemAt(position);
                TextView t = (TextView) v.findViewById(R.id.textItemTime);
                TextView n = (TextView) v.findViewById(R.id.textItemNote);
                TextView tag = (TextView) v.findViewById(R.id.textItemTag);
                if (c == null) {
                    return v;
                }
                if (t != null) {
                    t.setText(fmt.format(new Date(c.time)));
                }
                if (n != null) {
                    if (c.note == null || c.note.length() == 0) {
                        n.setVisibility(View.GONE);
                    } else {
                        n.setVisibility(View.VISIBLE);
                        n.setText(c.note);
                    }
                }
                if (tag != null) {
                    tag.setVisibility(c.makeup == 1 ? View.VISIBLE : View.GONE);
                }
            } catch (Throwable ignored) {
            }
            return v;
        }
    }
}