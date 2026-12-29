package com.kiram.builddemo.core;

/**
 * 一条待办任务（不可变对象）。
 * 为了不依赖任何第三方库，序列化用一行一个的 TSV 文本，字段内的特殊字符做转义。
 */
public final class TaskItem {
    public final int id;
    public final String title;
    public final boolean done;
    public final long createdAt;

    public TaskItem(int id, String title, boolean done, long createdAt) {
        this.id = id;
        this.title = title == null ? "" : title;
        this.done = done;
        this.createdAt = createdAt;
    }

    public TaskItem withDone(boolean newDone) {
        return new TaskItem(id, title, newDone, createdAt);
    }

    /** 编码成一行文本：id \t 标题(转义) \t done(1/0) \t 创建时间戳 */
    public String encode() {
        return id + "\t" + escape(title) + "\t" + (done ? "1" : "0") + "\t" + createdAt;
    }

    /** 解析一行文本；格式不对返回 null（旧数据损坏时跳过这一行，不影响其它任务）。 */
    public static TaskItem decode(String line) {
        if (line == null || line.isEmpty()) return null;
        String[] p = line.split("\t", 4);
        if (p.length != 4) return null;
        try {
            int id = Integer.parseInt(p[0]);
            String title = unescape(p[1]);
            boolean done = "1".equals(p[2]);
            long ts = Long.parseLong(p[3]);
            if (id <= 0 || title.isEmpty()) return null;
            return new TaskItem(id, title, done, ts);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static String escape(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') sb.append("\\\\");
            else if (c == '\t') sb.append("\\t");
            else if (c == '\n') sb.append("\\n");
            else if (c == '\r') sb.append("\\r");
            else sb.append(c);
        }
        return sb.toString();
    }

    static String unescape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                if (n == 't') sb.append('\t');
                else if (n == 'n') sb.append('\n');
                else if (n == 'r') sb.append('\r');
                else if (n == '\\') sb.append('\\');
                else sb.append('\\').append(n);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
