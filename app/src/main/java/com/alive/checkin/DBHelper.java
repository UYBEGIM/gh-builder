package com.alive.checkin;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DBHelper extends SQLiteOpenHelper {

    /** 紧急联系人最大数量 */
    public static final int MAX_CONTACTS = 5;

    private static final String DB_NAME = "alive.db";
    private static final int DB_VERSION = 1;

    private static final String T_CONTACTS = "contacts";
    private static final String T_HISTORY = "history";

    public static class Contact {
        public long id;
        public String name;
        public String phone;

        public Contact() {
        }

        public Contact(long id, String name, String phone) {
            this.id = id;
            this.name = name;
            this.phone = phone;
        }
    }

    public static class Record {
        public long id;
        public long time;
        public String result;
        public String status;

        public Record() {
        }

        public Record(long id, long time, String result) {
            this.id = id;
            this.time = time;
            this.result = result;
            this.status = result;
        }
    }

    private static DBHelper instance;

    public static synchronized DBHelper get(Context ctx) {
        if (instance == null && ctx != null) {
            Context c = ctx.getApplicationContext();
            if (c == null) {
                c = ctx;
            }
            instance = new DBHelper(c);
        }
        return instance;
    }

    public DBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + T_CONTACTS
                    + " (_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, phone TEXT)");
            db.execSQL("CREATE TABLE IF NOT EXISTS " + T_HISTORY
                    + " (_id INTEGER PRIMARY KEY AUTOINCREMENT, time INTEGER, result TEXT)");
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        try {
            onCreate(db);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        try {
            super.onOpen(db);
            if (!db.isReadOnly()) {
                db.execSQL("CREATE TABLE IF NOT EXISTS " + T_CONTACTS
                        + " (_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, phone TEXT)");
                db.execSQL("CREATE TABLE IF NOT EXISTS " + T_HISTORY
                        + " (_id INTEGER PRIMARY KEY AUTOINCREMENT, time INTEGER, result TEXT)");
            }
        } catch (Throwable ignored) {
        }
    }

    private void closeQuietly(Cursor c) {
        try {
            if (c != null && !c.isClosed()) {
                c.close();
            }
        } catch (Throwable ignored) {
        }
    }

    public List<Contact> getContacts() {
        List<Contact> list = new ArrayList<Contact>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            c = db.query(T_CONTACTS, new String[]{"_id", "name", "phone"},
                    null, null, null, null, "_id ASC");
            while (c != null && c.moveToNext()) {
                Contact ct = new Contact();
                ct.id = c.getLong(0);
                ct.name = c.getString(1);
                ct.phone = c.getString(2);
                if (ct.name == null) ct.name = "";
                if (ct.phone == null) ct.phone = "";
                list.add(ct);
            }
        } catch (Throwable ignored) {
        } finally {
            closeQuietly(c);
        }
        return list;
    }

    /** getContacts 的别名 */
    public List<Contact> listContacts() {
        try {
            return getContacts();
        } catch (Throwable t) {
            return new ArrayList<Contact>();
        }
    }

    public List<String> getPhones() {
        List<String> phones = new ArrayList<String>();
        try {
            List<Contact> list = getContacts();
            for (int i = 0; i < list.size(); i++) {
                Contact ct = list.get(i);
                if (ct != null && ct.phone != null && ct.phone.trim().length() > 0) {
                    phones.add(ct.phone.trim());
                }
            }
        } catch (Throwable ignored) {
        }
        return phones;
    }

    public int countContacts() {
        int count = 0;
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            c = db.rawQuery("SELECT COUNT(*) FROM " + T_CONTACTS, null);
            if (c != null && c.moveToFirst()) {
                count = c.getInt(0);
            }
        } catch (Throwable ignored) {
        } finally {
            closeQuietly(c);
        }
        return count;
    }

    public long addContact(String name, String phone) {
        long id = -1;
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("name", name == null ? "" : name);
            cv.put("phone", phone == null ? "" : phone);
            id = db.insert(T_CONTACTS, null, cv);
        } catch (Throwable ignored) {
        }
        return id;
    }

    public int updateContact(long id, String name, String phone) {
        int rows = 0;
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("name", name == null ? "" : name);
            cv.put("phone", phone == null ? "" : phone);
            rows = db.update(T_CONTACTS, cv, "_id = ?", new String[]{String.valueOf(id)});
        } catch (Throwable ignored) {
        }
        return rows;
    }

    public int deleteContact(long id) {
        int rows = 0;
        try {
            SQLiteDatabase db = getWritableDatabase();
            rows = db.delete(T_CONTACTS, "_id = ?", new String[]{String.valueOf(id)});
        } catch (Throwable ignored) {
        }
        return rows;
    }

    public long addRecord(long time, String result) {
        long id = -1;
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("time", time);
            cv.put("result", result == null ? "" : result);
            id = db.insert(T_HISTORY, null, cv);
        } catch (Throwable ignored) {
        }
        return id;
    }

    /** addRecord 的别名 */
    public long addHistory(long time, String result) {
        try {
            return addRecord(time, result);
        } catch (Throwable t) {
            return -1L;
        }
    }

    public List<Record> getRecords(int limit) {
        List<Record> list = new ArrayList<Record>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            String lim = (limit > 0) ? String.valueOf(limit) : null;
            c = db.query(T_HISTORY, new String[]{"_id", "time", "result"},
                    null, null, null, null, "time DESC", lim);
            while (c != null && c.moveToNext()) {
                Record r = new Record();
                r.id = c.getLong(0);
                r.time = c.getLong(1);
                r.result = c.getString(2);
                if (r.result == null) r.result = "";
                r.status = r.result;
                list.add(r);
            }
        } catch (Throwable ignored) {
        } finally {
            closeQuietly(c);
        }
        return list;
    }

    /** getRecords 的别名 */
    public List<Record> getHistory(int limit) {
        try {
            return getRecords(limit);
        } catch (Throwable t) {
            return new ArrayList<Record>();
        }
    }

    public int clearHistory() {
        int rows = 0;
        try {
            SQLiteDatabase db = getWritableDatabase();
            rows = db.delete(T_HISTORY, null, null);
        } catch (Throwable ignored) {
        }
        return rows;
    }
}