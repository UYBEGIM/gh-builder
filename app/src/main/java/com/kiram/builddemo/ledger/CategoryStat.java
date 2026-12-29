package com.kiram.builddemo.ledger;

/** 按分类汇总的一项统计结果。 */
public final class CategoryStat {
    public final String category;
    public final long totalCents;

    public CategoryStat(String category, long totalCents) {
        this.category = category == null ? "其他" : category;
        this.totalCents = totalCents;
    }
}