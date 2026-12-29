package com.kiram.builddemo.ledger;

/**
 * 一条记账记录（不可变对象）。
 * 金额统一用「分」（long）存储，避免浮点误差；同时提供 amount（元）方便界面直接格式化。
 */
public final class LedgerRecord {
    /** 支出 */
    public static final int TYPE_EXPENSE = 0;
    /** 收入 */
    public static final int TYPE_INCOME = 1;

    public final long id;
    public final int type;
    /** 金额（分） */
    public final long amountCents;
    /** 金额（元），由 amountCents / 100.0 派生，只读 */
    public final double amount;
    public final String category;
    public final String note;
    /** 日期，格式 yyyy-MM-dd，可能为空字符串 */
    public final String date;
    /** 创建时间戳（毫秒） */
    public final long createdAt;

    public LedgerRecord(long id, int type, long amountCents, String category, String note, String date, long createdAt) {
        this.id = id;
        this.type = type == TYPE_INCOME ? TYPE_INCOME : TYPE_EXPENSE;
        this.amountCents = amountCents < 0L ? 0L : amountCents;
        this.amount = this.amountCents / 100.0d;
        String c = category == null ? "" : category.trim();
        this.category = c.isEmpty() ? "其他" : c;
        this.note = note == null ? "" : note;
        this.date = date == null ? "" : date.trim();
        this.createdAt = createdAt;
    }

    /** 用「元」构造的便捷方法（内部转成分，非法金额按 0 处理）。 */
    public static LedgerRecord ofYuan(long id, int type, double yuan, String category, String note, String date, long createdAt) {
        long cents = 0L;
        try {
            if (!Double.isNaN(yuan) && !Double.isInfinite(yuan) && yuan > 0d) {
                cents = Math.round(yuan * 100.0d);
            }
        } catch (Exception ignored) {
        }
        return new LedgerRecord(id, type, cents, category, note, date, createdAt);
    }

    public boolean isIncome() {
        return type == TYPE_INCOME;
    }
}