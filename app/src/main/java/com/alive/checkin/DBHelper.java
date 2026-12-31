package com.alive.checkin;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * 本地 SQLite：打卡记录 + 紧急联系人。
 */
public class DBHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "alive.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_CHECKIN = "checkin";
    public static final String TABLE_CONTACT = "contact";

    public static final int TYPE_NORMAL = 0;
    public static final int TYPE_MAKEUP = 1;

    private static DBHelper instance;

    public static synchronized DBHelper get(Context ctx) {
        if (instance == null) {
            try {
                if (ctx != null) {
                    Context app = ctx.getApplicationContext();
                    if (app == null) {
                        app = ctx;
                    }
                    instance = new DBHelper(app);
                }
            } catch (Throwable ignored) {
            }
        }
        return instance;
    }

    private DBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CHECKIN + " ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "time INTEGER, "
                    + "note TEXT, "
                    + "type INTEGER DEFAULT 0)");
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CONTACT + " ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT, "
                    + "phone TEXT)");
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CHECKIN + " ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "time INTEGER, "
                    + "note TEXT, "
                    + "type INTEGER DEFAULT 0)");
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CONTACT + " ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT, "
                    + "phone TEXT)");
        } catch (Throwable ignored) {
        }
    }

    /** 打卡记录实体 */
    public static class Checkin {
        public long id;
        public long time;
        public String note = "";
        public int type = TYPE_NORMAL;
    }

    /** 紧急联系人实体 */
    public static class Contact {
        public long id;
        public String name = "";
        public String phone = "";
    }

    // ---------------- 打卡记录 ----------------

    public long addCheckin(long time, String note, int type) {
        long id = -1L;
        try {
            SQLiteDatabase db = getWritableDatabase();
            if (db == null) {
                return -1L;
            }
            ContentValues cv = new ContentValues();
            cv.put("time", time);
            cv.put("note", note == null ? "" : note);
            cv.put("type", type);
            id = db.insert(TABLE_CHECKIN, null, cv);
        } catch (Throwable ignored) {
        }
        return id;
    }

    public List<Checkin> getAllCheckins() {
        List<Checkin> list = new ArrayList<Checkin>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            if (db == null) {
                return list;
            }
            c = db.query(TABLE_CHECKIN, new String[]{"_id", "time", "note", "type"},
                    null, null, null, null, "time DESC");
            if (c != null) {
                while (c.moveToNext()) {
                    Checkin item = new Checkin();
                    item.id = c.getLong(0);
                    item.time = c.getLong(1);
                    String n = c.getString(2);
                    item.note = n == null ? "" : n;
                    item.type = c.getInt(3);
                    list.add(item);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            try {
                if (c != null) {
                    c.close();
                }
            } catch (Throwable ignored) {
            }
        }
        return list;
    }

    public long getLastCheckinTime() {
        long result = 0L;
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            if (db == null) {
                return 0L;
            }
            c = db.rawQuery("SELECT MAX(time) FROM " + TABLE_CHECKIN, null);
            if (c != null && c.moveToFirst()) {
                result = c.getLong(0);
            }
        } catch (Throwable ignored) {
        } finally {
            try {
                if (c != null) {
                    c.close();
                }
            } catch (Throwable ignored) {
            }
        }
        return result;
    }

    public int getCheckinCount() {
        int count = 0;
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            if (db == null) {
                return 0;
            }
            c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_CHECKIN, null);
            if (c != null && c.moveToFirst()) {
                count = c.getInt(0);
            }
        } catch (Throwable ignored) {
        } finally {
            try {
                if (c != null) {
                    c.close();
                }
            } catch (Throwable ignored) {
            }
        }
        return count;
    }

    public boolean updateCheckinNote(long id, String note) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            if (db == null) {
                return false;
            }
            ContentValues cv = new ContentValues();
            cv.put("note", note == null ? "" : note);
            int rows = db.update(TABLE_CHECKIN, cv, "_id=?", new String[]{String.valueOf(id)});
            return rows > 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean deleteCheckin(long id) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            if (db == null) {
                return false;
            }
            int rows = db.delete(TABLE_CHECKIN, "_id=?", new String[]{String.valueOf(id)});
            return rows > 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean clearCheckins() {
        try {
            SQLiteDatabase db = getWritableDatabase();
            if (db == null) {
                return false;
            }
            db.delete(TABLE_CHECKIN, null, null);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    // ---------------- 紧急联系人 ----------------

    public long addContact(String name, String phone) {
        long id = -1L;
        try {
            SQLiteDatabase db = getWritableDatabase();
            if (db == null) {
                return -1L;
            }
            ContentValues cv = new ContentValues();
            cv.put("name", name == null ? "" : name);
            cv.put("phone", phone == null ? "" : phone);
            id = db.insert(TABLE_CONTACT, null, cv);
        } catch (Throwable ignored) {
        }
        return id;
    }

    public List<Contact> getAllContacts() {
        List<Contact> list = new ArrayList<Contact>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            if (db == null) {
                return list;
            }
            c = db.query(TABLE_CONTACT, new String[]{"_id", "name", "phone"},
                    null, null, null, null, "_id ASC");
            if (c != null) {
                while (c.moveToNext()) {
                    Contact item = new Contact();
                    item.id = c.getLong(0);
                    String n = c.getString(1);
                    String p = c.getString(2);
                    item.name = n == null ? "" : n;
                    item.phone = p == null ? "" : p;
                    list.add(item);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            try {
                if (c != null) {
                    c.close();
                }
            } catch (Throwable ignored) {
            }
        }
        return list;
    }

    public boolean deleteContact(long id) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            if (db == null) {
                return false;
            }
            int rows = db.delete(TABLE_CONTACT, "_id=?", new String[]{String.valueOf(id)});
            return rows > 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean clearContacts() {
        try {
            SQLiteDatabase db = getWritableDatabase();
            if (db == null) {
                return false;
            }
            db.delete(TABLE_CONTACT, null, null);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}