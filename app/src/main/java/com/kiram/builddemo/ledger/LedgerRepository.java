package com.kiram.builddemo.ledger;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * 账目仓库：基于 SQLite（LedgerDbHelper）的增 / 删 / 查。
 * 所有数据库操作都用 try/catch 包住，失败时返回空结果，绝不把异常抛给界面。
 */
public class LedgerRepository {

    /** 支出 */
    public static final int TYPE_EXPENSE = 0;
    /** 收入 */
    public static final int TYPE_INCOME = 1;

    private static final String TABLE = "records";
    private static final String COL_ID = "_id";
    private static final String COL_TYPE = "type";
    private static final String COL_CATEGORY = "category";
    private static final String COL_AMOUNT = "amount";
    private static final String COL_NOTE = "note";
    private static final String COL_TIME = "created_at";

    private final LedgerDbHelper helper;

    public LedgerRepository(Context context) {
        Context c = null;
        try {
            c = context == null ? null : context.getApplicationContext();
        } catch (Exception ignored) {
        }
        if (c == null) c = context;
        this.helper = new LedgerDbHelper(c);
    }

    /**
     * 新增一条账目。
     *
     * @return 新记录 id；参数非法或写入失败返回 -1
     */
    public long add(int type, String category, double amount, String note, long createdAt) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) return -1;
        try {
            SQLiteDatabase db = helper.getWritableDatabase();
            if (db == null) return -1;
            ContentValues cv = new ContentValues();
            cv.put(COL_TYPE, type == TYPE_INCOME ? TYPE_INCOME : TYPE_EXPENSE);
            cv.put(COL_CATEGORY, category == null ? "" : category.trim());
            cv.put(COL_AMOUNT, amount);
            cv.put(COL_NOTE, note == null ? "" : note.trim());
            cv.put(COL_TIME, createdAt <= 0 ? System.currentTimeMillis() : createdAt);
            return db.insert(TABLE, null, cv);
        } catch (Exception e) {
            return -1;
        }
    }

    /** 按 id 删除；成功返回 true。 */
    public boolean delete(long id) {
        if (id <= 0) return false;
        try {
            SQLiteDatabase db = helper.getWritableDatabase();
            if (db == null) return false;
            int n = db.delete(TABLE, COL_ID + "=?", new String[]{String.valueOf(id)});
            return n > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /** 全部账目，按时间倒序（最新的在最上面）。 */
    public List<LedgerRecord> all() {
        List<LedgerRecord> list = new ArrayList<LedgerRecord>();
        Cursor c = null;
        try {
            SQLiteDatabase db = helper.getReadableDatabase();
            if (db == null) return list;
            c = db.query(TABLE,
                    new String[]{COL_ID, COL_TYPE, COL_CATEGORY, COL_AMOUNT, COL_NOTE, COL_TIME},
                    null, null, null, null,
                    COL_TIME + " DESC, " + COL_ID + " DESC");
            if (c != null) {
                while (c.moveToNext()) {
                    LedgerRecord r = read(c);
                    if (r != null) list.add(r);
                }
            }
        } catch (Exception e) {
            // 查询失败时返回已经读到的部分
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Exception ignored) {
                }
            }
        }
        return list;
    }

    /** 账目总条数；失败返回 0。 */
    public int count() {
        Cursor c = null;
        try {
            SQLiteDatabase db = helper.getReadableDatabase();
            if (db == null) return 0;
            c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE, null);
            if (c != null && c.moveToFirst()) return c.getInt(0);
        } catch (Exception e) {
            return 0;
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Exception ignored) {
                }
            }
        }
        return 0;
    }

    private LedgerRecord read(Cursor c) {
        try {
            LedgerRecord r = new LedgerRecord();
            r.id = c.getLong(0);
            r.type = c.getInt(1);
            String cat = c.getString(2);
            r.category = cat == null ? "" : cat;
            r.amount = c.getDouble(3);
            String note = c.getString(4);
            r.note = note == null ? "" : note;
            r.createdAt = c.getLong(5);
            return r;
        } catch (Exception e) {
            return null;
        }
    }

    public void close() {
        try {
            helper.close();
        } catch (Exception ignored) {
        }
    }
}