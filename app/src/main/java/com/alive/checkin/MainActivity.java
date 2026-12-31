package com.alive.checkin;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_SMS = 1001;

    private TextView textLast;
    private TextView textCountdown;
    private TextView textStatus;
    private TextView textResult;
    private View btnTap;

    private DBHelper db;
    private Handler handler;
    private Runnable ticker;
    private SimpleDateFormat fmt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);
            fmt = new SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault());
            db = new DBHelper(getApplicationContext());
            handler = new Handler(Looper.getMainLooper());

            textLast = (TextView) findViewById(R.id.textLast);
            textCountdown = (TextView) findViewById(R.id.textCountdown);
            textStatus = (TextView) findViewById(R.id.textStatus);
            textResult = (TextView) findViewById(R.id.textResult);
            btnTap = findViewById(R.id.btnTap);

            if (btnTap != null) {
                btnTap.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            onCheckInClicked();
                        } catch (Throwable t) {
                            toastSafely("操作失败：" + describe(t));
                        }
                    }
                });
            }

            View btnContacts = findViewById(R.id.btnContacts);
            if (btnContacts != null) {
                btnContacts.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            startActivity(new Intent(MainActivity.this, ContactsActivity.class));
                        } catch (Throwable t) {
                            toastSafely("打开联系人失败");
                        }
                    }
                });
            }

            View btnHistory = findViewById(R.id.btnHistory);
            if (btnHistory != null) {
                btnHistory.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            startActivity(new Intent(MainActivity.this, HistoryActivity.class));
                        } catch (Throwable t) {
                            toastSafely("打开历史记录失败");
                        }
                    }
                });
            }

            View btnSettings = findViewById(R.id.btnSettings);
            if (btnSettings != null) {
                btnSettings.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                        } catch (Throwable t) {
                            toastSafely("打开设置失败");
                        }
                    }
                });
            }

            ticker = new Runnable() {
                @Override
                public void run() {
                    try {
                        updateStatus();
                    } catch (Throwable ignored) {
                    }
                    try {
                        if (handler != null) {
                            handler.postDelayed(this, 1000L);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            };

            updateStatus();
            scheduleGuard();
        } catch (Throwable t) {
            toastSafely("界面初始化失败");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            if (handler != null && ticker != null) {
                handler.removeCallbacks(ticker);
                handler.post(ticker);
            }
        } catch (Throwable ignored) {
        }
        try {
            scheduleGuard();
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            if (handler != null && ticker != null) {
                handler.removeCallbacks(ticker);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (handler != null && ticker != null) {
                handler.removeCallbacks(ticker);
            }
            if (db != null) {
                db.close();
            }
        } catch (Throwable ignored) {
        }
    }

    private void scheduleGuard() {
        try {
            Guard.schedule(getApplicationContext());
        } catch (Throwable ignored) {
        }
    }

    private int getIntervalHours() {
        int hours = 12;
        try {
            hours = Prefs.getIntervalHours(getApplicationContext());
        } catch (Throwable ignored) {
        }
        if (hours <= 0) {
            hours = 12;
        }
        return hours;
    }

    private void setStatusColor(int colorRes) {
        try {
            if (textStatus != null) {
                textStatus.setTextColor(getResources().getColor(colorRes));
            }
        } catch (Throwable ignored) {
        }
    }

    private void updateStatus() {
        try {
            long last = 0L;
            try {
                last = Prefs.getLastCheckIn(getApplicationContext());
            } catch (Throwable ignored) {
            }
            int hours = getIntervalHours();
            long now = System.currentTimeMillis();

            if (last <= 0L) {
                if (textLast != null) {
                    textLast.setText("暂无记录");
                }
                if (textCountdown != null) {
                    textCountdown.setText("--");
                }
                if (textStatus != null) {
                    textStatus.setText("今天还没有报平安，点一下大按钮吧");
                    setStatusColor(R.color.textSecondary);
                }
                return;
            }

            long deadline = last + (long) hours * 3600L * 1000L;
            String lastText = "--";
            try {
                if (fmt != null) {
                    lastText = fmt.format(new Date(last));
                }
            } catch (Throwable ignored) {
            }
            if (textLast != null) {
                textLast.setText(lastText);
            }

            if (deadline > now) {
                if (textCountdown != null) {
                    textCountdown.setText(formatDuration(deadline - now));
                }
                if (textStatus != null) {
                    textStatus.setText("今日已报平安 · 状态良好");
                    setStatusColor(R.color.primaryDark);
                }
            } else {
                if (textCountdown != null) {
                    textCountdown.setText("已超时 " + formatDuration(now - deadline));
                }
                if (textStatus != null) {
                    textStatus.setText("已超时未确认，请尽快打卡");
                    setStatusColor(R.color.danger);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private String formatDuration(long ms) {
        if (ms < 0L) {
            ms = 0L;
        }
        try {
            long totalSec = ms / 1000L;
            long h = totalSec / 3600L;
            long m = (totalSec % 3600L) / 60L;
            long s = totalSec % 60L;
            return h + "小时" + m + "分" + s + "秒";
        } catch (Throwable t) {
            return "--";
        }
    }

    private boolean hasSmsPermission() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                return checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private void onCheckInClicked() {
        try {
            vibrate();
        } catch (Throwable ignored) {
        }
        try {
            if (!hasSmsPermission() && !Prefs.hasAskedSms(getApplicationContext())) {
                try {
                    Prefs.setAskedSms(getApplicationContext(), true);
                } catch (Throwable ignored) {
                }
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        requestPermissions(new String[]{Manifest.permission.SEND_SMS}, REQ_SMS);
                    } else {
                        doCheckIn();
                    }
                } catch (Throwable t) {
                    doCheckIn();
                }
                return;
            }
        } catch (Throwable ignored) {
        }
        doCheckIn();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        try {
            if (requestCode == REQ_SMS) {
                doCheckIn();
            }
        } catch (Throwable ignored) {
        }
    }

    private void doCheckIn() {
        long now = System.currentTimeMillis();
        String result;
        try {
            Prefs.setLastCheckIn(getApplicationContext(), now);
        } catch (Throwable ignored) {
        }

        List<DBHelper.Contact> contacts = null;
        try {
            if (db != null) {
                contacts = db.getContacts();
            }
        } catch (Throwable ignored) {
        }
        if (contacts == null) {
            contacts = new ArrayList<DBHelper.Contact>();
        }

        String body = "我还活着，刚刚完成报平安打卡。";
        try {
            body = getString(R.string.sms_body);
        } catch (Throwable ignored) {
        }

        if (contacts.isEmpty()) {
            result = "打卡成功（还没有紧急联系人，未发送短信）";
            toastSafely("打卡成功，但还没有紧急联系人");
        } else if (hasSmsPermission()) {
            int sent = sendDirect(contacts, body);
            if (sent > 0) {
                result = "打卡成功，已发送短信给 " + sent + " 位联系人";
            } else {
                result = "打卡成功，但短信发送失败";
            }
            toastSafely(result);
        } else {
            String phone = firstPhone(contacts);
            if (phone != null) {
                sendViaSmsApp(phone, body);
                result = "打卡成功，已调起系统短信应用发送";
            } else {
                result = "打卡成功，但联系人手机号无效";
            }
            toastSafely(result);
        }

        try {
            if (db != null) {
                db.addHistory(now, result);
            }
        } catch (Throwable ignored) {
        }

        try {
            if (textResult != null) {
                String t = "--";
                if (fmt != null) {
                    t = fmt.format(new Date(now));
                }
                textResult.setText(t + "  " + result);
            }
        } catch (Throwable ignored) {
        }

        try {
            updateStatus();
            Guard.schedule(getApplicationContext());
        } catch (Throwable ignored) {
        }
    }

    private String firstPhone(List<DBHelper.Contact> contacts) {
        try {
            for (int i = 0; i < contacts.size(); i++) {
                DBHelper.Contact c = contacts.get(i);
                if (c != null && c.phone != null && c.phone.trim().length() > 0) {
                    return c.phone.trim();
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private int sendDirect(List<DBHelper.Contact> contacts, String body) {
        int ok = 0;
        try {
            SmsManager sm = SmsManager.getDefault();
            if (sm == null) {
                return 0;
            }
            for (int i = 0; i < contacts.size(); i++) {
                DBHelper.Contact c = contacts.get(i);
                if (c == null || c.phone == null) {
                    continue;
                }
                String phone = c.phone.trim();
                if (phone.length() == 0) {
                    continue;
                }
                try {
                    ArrayList<String> parts = sm.divideMessage(body);
                    if (parts == null || parts.isEmpty()) {
                        sm.sendTextMessage(phone, null, body, null, null);
                    } else {
                        sm.sendMultipartTextMessage(phone, null, parts, null, null);
                    }
                    ok++;
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return ok;
    }

    private void sendViaSmsApp(String phone, String body) {
        try {
            Intent it = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + phone));
            it.putExtra("sms_body", body);
            startActivity(it);
        } catch (Throwable t) {
            toastSafely("未找到可用的短信应用");
        }
    }

    private void vibrate() {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null) {
                return;
            }
            if (!v.hasVibrator()) {
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(80L, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(80L);
            }
        } catch (Throwable ignored) {
        }
    }

    private void toastSafely(String msg) {
        try {
            Toast.makeText(getApplicationContext(), msg == null ? "" : msg, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private String describe(Throwable t) {
        try {
            if (t == null || t.getMessage() == null) {
                return "未知错误";
            }
            return t.getMessage();
        } catch (Throwable ignored) {
            return "未知错误";
        }
    }

    // auto overload by gh-builder local fix
    public void sendViaSmsApp(android.content.Context _c, String _a1, String _a2) {
        sendViaSmsApp(_a1, _a2);
    }
}