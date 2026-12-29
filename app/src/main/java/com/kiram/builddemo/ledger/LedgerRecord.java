package com.kiram.builddemo.ledger;

/**
 * 一条记账记录（不可变对象）。
 * 金额用「分」存储（long），避免浮点误差。
 */
public final class LedgerRecord {
    /** 支出。 */
    public static final int TYPE_EXPENSE = 0;
    /** 收入。 */
    public static final int TYPE_INCOME = 1;

    public final long id;
    public final int type;
    public final long amountCents;
    public final String category;
    public final String note;
    /** 日期，格式 yyyy-MM-dd。 */
    public final String date;
    /** 创建时间戳（毫秒），用于同一天内的排序。 */
    public final long createdAt;

    public LedgerRecord(long id, int type, long amountCents, String category, String note, String date, long createdAt) {
        this.id = id;
        this.type = type == TYPE_INCOME ? TYPE_INCOME : TYPE_EXPENSE;
        this.amountCents = amountCents;
        this.category = (category == null || category.trim().isEmpty()) ? "其他" : category.trim();
        this.note = note == null ? "" : note;
        this.date = date == null ? "" : date;
        this.createdAt = createdAt;
    }

    public boolean isIncome() {
        return type == TYPE_INCOME;
    }
}