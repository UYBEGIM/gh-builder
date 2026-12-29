package com.kiram.builddemo.ledger;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * 记账数据库：用 Android SDK 自带的 SQLite 本地持久化，不需要任何第三方库。
 * 表结构：records(_id, type, amount_cents, category, note, date, created_at)
 */
public class LedgerDbHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "ledger.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE = "records";
    public static final String COL_ID = "_id";
    public static final String COL_TYPE = "type";
    public static final String COL_AMOUNT = "amount_cents";
    public static final String COL_CATEGORY = "category";
    public static final String COL_NOTE = "note";
    public static final String COL_DATE = "date";
    public static final String COL_CREATED = "created_at";

    public LedgerDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_TYPE + " INTEGER NOT NULL DEFAULT 0, "
                    + COL_AMOUNT + " INTEGER NOT NULL DEFAULT 0, "
                    + COL_CATEGORY + " TEXT NOT NULL DEFAULT '其他', "
                    + COL_NOTE + " TEXT NOT NULL DEFAULT '', "
                    + COL_DATE + " TEXT NOT NULL DEFAULT '', "
                    + COL_CREATED + " INTEGER NOT NULL DEFAULT 0)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_records_date ON " + TABLE
                    + " (" + COL_DATE + " DESC, " + COL_CREATED + " DESC)");
        } catch (Exception e) {
            // 建表失败也不让应用崩溃
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        try {
            onCreate(db);
        } catch (Exception e) {
            // 升级失败也不让应用崩溃
        }
    }
}