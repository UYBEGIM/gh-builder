package com.alive.checkin;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.telephony.SmsManager;

import java.util.ArrayList;
import java.util.List;

public class SmsHelper {

    public static boolean hasSmsPermission(Context ctx) {
        try {
            if (ctx == null) return false;
            if (Build.VERSION.SDK_INT >= 23) {
                return ctx.checkSelfPermission(android.Manifest.permission.SEND_SMS)
                        == PackageManager.PERMISSION_GRANTED;
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static SmsManager getSmsManager(Context ctx) {
        SmsManager sm = null;
        try {
            if (Build.VERSION.SDK_INT >= 31 && ctx != null) {
                sm = ctx.getSystemService(SmsManager.class);
            }
        } catch (Throwable ignored) {
        }
        if (sm == null) {
            try {
                sm = SmsManager.getDefault();
            } catch (Throwable ignored) {
            }
        }
        return sm;
    }

    public static boolean sendOne(Context ctx, String phone, String text) {
        try {
            if (ctx == null || phone == null || text == null) return false;
            String p = phone.trim();
            if (p.length() == 0) return false;
            if (!hasSmsPermission(ctx)) return false;
            SmsManager sm = getSmsManager(ctx);
            if (sm == null) return false;
            ArrayList<String> parts = null;
            try {
                parts = sm.divideMessage(text);
            } catch (Throwable ignored) {
            }
            if (parts == null || parts.isEmpty()) {
                parts = new ArrayList<String>();
                parts.add(text);
            }
            sm.sendMultipartTextMessage(p, null, parts, null, null);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** sendOne 的别名 */
    public static boolean sendSms(Context ctx, String phone, String text) {
        try {
            return sendOne(ctx, phone, text);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean openSmsApp(Context ctx, List<String> phones, String text) {
        try {
            if (ctx == null || phones == null || phones.isEmpty()) return false;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < phones.size(); i++) {
                String p = phones.get(i);
                if (p == null) continue;
                String s = p.trim();
                if (s.length() == 0) continue;
                if (sb.length() > 0) sb.append(';');
                sb.append(s);
            }
            if (sb.length() == 0) return false;
            Intent i = new Intent(Intent.ACTION_SENDTO);
            i.setData(Uri.parse("smsto:" + sb.toString()));
            if (text != null) {
                i.putExtra("sms_body", text);
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            return true;
        } catch (Throwable t) {
            try {
                if (ctx != null && phones != null && !phones.isEmpty()) {
                    String p = phones.get(0);
                    if (p != null && p.trim().length() > 0) {
                        Intent i2 = new Intent(Intent.ACTION_SENDTO);
                        i2.setData(Uri.parse("smsto:" + p.trim()));
                        if (text != null) {
                            i2.putExtra("sms_body", text);
                        }
                        i2.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        ctx.startActivity(i2);
                        return true;
                    }
                }
            } catch (Throwable ignored) {
            }
            return false;
        }
    }

    /**
     * 用系统短信应用发送。phones 支持逗号分隔的多个号码。
     */
    public static boolean sendViaSmsApp(Context ctx, String phones, String text) {
        try {
            if (ctx == null || phones == null) return false;
            String raw = phones.trim();
            if (raw.length() == 0) return false;
            List<String> list = new ArrayList<String>();
            String[] arr = raw.split("[,;]");
            for (int i = 0; i < arr.length; i++) {
                String s = arr[i];
                if (s != null && s.trim().length() > 0) {
                    list.add(s.trim());
                }
            }
            if (list.isEmpty()) return false;
            return openSmsApp(ctx, list, text);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 向多个联系人发送短信。有 SEND_SMS 权限时直接发送，否则调起系统短信应用。
     * 返回给用户看的结果文字。
     */
    public static String sendToContacts(Context ctx, List<String> phones, String text) {
        try {
            if (phones == null || phones.isEmpty()) {
                return "没有紧急联系人，未发送短信";
            }
            if (hasSmsPermission(ctx)) {
                int ok = 0;
                int fail = 0;
                for (int i = 0; i < phones.size(); i++) {
                    String p = phones.get(i);
                    if (p == null || p.trim().length() == 0) {
                        fail++;
                        continue;
                    }
                    if (sendOne(ctx, p, text)) {
                        ok++;
                    } else {
                        fail++;
                    }
                }
                String s = "已发送短信给 " + ok + " 位联系人";
                if (fail > 0) {
                    s = s + "，失败 " + fail + " 位";
                }
                return s;
            } else {
                boolean opened = openSmsApp(ctx, phones, text);
                if (opened) {
                    return "未授予短信权限，已打开系统短信应用，请手动点击发送";
                }
                return "未授予短信权限，且无法打开系统短信应用";
            }
        } catch (Throwable t) {
            return "发送失败，请稍后重试";
        }
    }
}