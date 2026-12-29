package com.kiram.builddemo.ledger;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 账目仓库：基于 SQLite（LedgerDbHelper）的增 / 改 / 删 / 查。
 * 所有数据库操作都用 try/catch 包住，失败时返回空结果或 -1，绝不把异常抛给界面。
 */
public class LedgerRepository {

    /** 支出 */
    public static final int TYPE_EXPENSE = LedgerRecord.TYPE_EXPENSE;
    /** 收入 */
    public static final int TYPE_INCOME = LedgerRecord.TYPE_INCOME;

    private final LedgerDbHelper helper;

    public LedgerRepository(Context context) {
        Context c = null;
        try {
            if (context != null) {
                Context app = context.getApplicationContext();
                c = app != null ? app : context;
            }
        } catch (Exception ignored) {
        }
        this.helper = new LedgerDbHelper(c);
    }

    /** 新增一条账目（金额单位为「元」，日期取今天）。 */
    public long add(int type, String category, double amount, String note, long createdAt) {
        return add(type, category, amount, note, today(), createdAt);
    }

    /** 新增一条账目（金额单位为「元」，可指定日期 yyyy-MM-dd）。 */
    public long add(int type, String category, double amount, String note, String date, long createdAt) {
        long cents;
        try {
            if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0d) return -1L;
            cents = Math.round(amount * 100.0d);
        } catch (Exception e) {
            return -1L;
        }
        if (cents <= 0L) return -1L;
        return addCents(type, category, cents, note, date, createdAt);
    }

    /** 新增一条账目（金额单位为「分」）。 */
    public long addCents(int type, String category, long amountCents, String note, String date, long createdAt) {
        if (amountCents <= 0L) return -1L;
        try {
            SQLiteDatabase db = helper.getWritableDatabase();
            if (db == null) return -1L;
            ContentValues cv = new ContentValues();
            cv.put(LedgerDbHelper.COL_TYPE, type == TYPE_INCOME ? TYPE_INCOME : TYPE_EXPENSE);
            cv.put(LedgerDbHelper.COL_AMOUNT, amountCents);
            String cat = category == null ? "" : category.trim();
            cv.put(LedgerDbHelper.COL_CATEGORY, cat.isEmpty() ? "其他" : cat);
            cv.put(LedgerDbHelper.COL_NOTE, note == null ? "" : note.trim());
            cv.put(LedgerDbHelper.COL_DATE, date == null ? "" : date.trim());
            cv.put(LedgerDbHelper.COL_CREATED, createdAt <= 0L ? System.currentTimeMillis() : createdAt);
            long id = db.insert(LedgerDbHelper.TABLE, null, cv);
            return id <= 0L ? -1L : id;
        } catch (Exception e) {
            return -1L;
        }
    }

    /**
     * 修改一条账目（金额单位为「分」）。
     *
     * @return 修改成功返回 true
     */
    public boolean update(long id, int type, String category, long amountCents, String note, String date) {
        if (id <= 0L || amountCents <= 0L) return false;
        try {
            SQLiteDatabase db = helper.getWritableDatabase();
            if (db == null) return false;
            ContentValues cv = new ContentValues();
            cv.put(LedgerDbHelper.COL_TYPE, type == TYPE_INCOME ? TYPE_INCOME : TYPE_EXPENSE);
            cv.put(LedgerDbHelper.COL_AMOUNT, amountCents);
            String cat = category == null ? "" : category.trim();
            cv.put(LedgerDbHelper.COL_CATEGORY, cat.isEmpty() ? "其他" : cat);
            cv.put(LedgerDbHelper.COL_NOTE, note == null ? "" : note.trim());
            cv.put(LedgerDbHelper.COL_DATE, date == null ? "" : date.trim());
            int n = db.update(LedgerDbHelper.TABLE, cv,
                    LedgerDbHelper.COL_ID + "=?",
                    new String[]{String.valueOf(id)});
            return n > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /** 按 id 删除；成功返回 true。 */
    public boolean delete(long id) {
        if (id <= 0L) return false;
        try {
            SQLiteDatabase db = helper.getWritableDatabase();
            if (db == null) return false;
            int n = db.delete(LedgerDbHelper.TABLE,
                    LedgerDbHelper.COL_ID + "=?",
                    new String[]{String.valueOf(id)});
            return n > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /** 全部账目，按日期倒序（最新的在最上面）。 */
    public List<LedgerRecord> all() {
        return query(null, null);
    }

    /** 按类型筛选：TYPE_EXPENSE / TYPE_INCOME。 */
    public List<LedgerRecord> all(int type) {
        int t = type == TYPE_INCOME ? TYPE_INCOME : TYPE_EXPENSE;
        return query(LedgerDbHelper.COL_TYPE + "=?",
                new String[]{String.valueOf(t)});
    }

    /** 账目总条数；失败返回 0。 */
    public int count() {
        Cursor c = null;
        try {
            SQLiteDatabase db = helper.getReadableDatabase();
            if (db == null) return 0;
            c = db.rawQuery("SELECT COUNT(*) FROM " + LedgerDbHelper.TABLE, null);
            if (c != null && c.moveToFirst()) return c.getInt(0);
        } catch (Exception e) {
            return 0;
        } finally {
            closeCursor(c);
        }
        return 0;
    }

    // ---------------- 内部实现 ----------------

    private List<LedgerRecord> query(String selection, String[] selectionArgs) {
        List<LedgerRecord> list = new ArrayList<LedgerRecord>();
        Cursor c = null;
        try {
            SQLiteDatabase db = helper.getReadableDatabase();
            if (db == null) return list;
            c = db.query(LedgerDbHelper.TABLE,
                    new String[]{
                            LedgerDbHelper.COL_ID,
                            LedgerDbHelper.COL_TYPE,
                            LedgerDbHelper.COL_AMOUNT,
                            LedgerDbHelper.COL_CATEGORY,
                            LedgerDbHelper.COL_NOTE,
                            LedgerDbHelper.COL_DATE,
                            LedgerDbHelper.COL_CREATED
                    },
                    selection,
                    selectionArgs,
                    null,
                    null,
                    LedgerDbHelper.COL_DATE + " DESC, "
                            + LedgerDbHelper.COL_CREATED + " DESC, "
                            + LedgerDbHelper.COL_ID + " DESC");
            if (c != null) {
                while (c.moveToNext()) {
                    LedgerRecord r = read(c);
                    if (r != null) list.add(r);
                }
            }
        } catch (Exception e) {
            // 查询失败时返回已经读到的部分
        } finally {
            closeCursor(c);
        }
        return list;
    }

    private LedgerRecord read(Cursor c) {
        try {
            long id = c.getLong(0);
            int type = c.getInt(1);
            long cents = c.getLong(2);
            String cat = c.getString(3);
            String note = c.getString(4);
            String date = c.getString(5);
            long created = c.getLong(6);
            return new LedgerRecord(id, type, cents, cat, note, date, created);
        } catch (Exception e) {
            return null;
        }
    }

    private void closeCursor(Cursor c) {
        if (c != null) {
            try {
                c.close();
            } catch (Exception ignored) {
            }
        }
    }

    private String today() {
        try {
            return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        } catch (Exception e) {
            return "";
        }
    }

    public void close() {
        try {
            helper.close();
        } catch (Exception ignored) {
        }
    }
}