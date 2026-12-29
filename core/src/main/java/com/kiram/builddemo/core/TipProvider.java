package com.kiram.builddemo.core;

/**
 * 「今日提示」的下标计算（提示文案本身放在 App 模块的 res/values/strings.xml，方便多语言）。
 */
public final class TipProvider {
    /** 提示总条数，必须与 App 里 R.array.tips 的长度一致。 */
    public static final int COUNT = 6;

    private TipProvider() {
    }

    /** 按一年中的第几天算出显示哪条：同一天打开看到的提示相同。 */
    public static int indexForDay(int dayOfYear) {
        return Math.floorMod(dayOfYear, COUNT);
    }

    /** 下一条（循环）。 */
    public static int next(int index) {
        return Math.floorMod(index + 1, COUNT);
    }
}
