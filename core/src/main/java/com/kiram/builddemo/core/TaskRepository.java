package com.kiram.builddemo.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * 任务仓库：纯 Java 的内存 + 文本存储逻辑，不依赖 Android API，
 * 所以可以在 JVM 上直接跑单元测试（见 src/test）。
 */
public final class TaskRepository {

    /** 存储抽象：App 里用 SharedPreferences 实现，测试里用内存字符串实现。 */
    public interface Store {
        String load();

        void save(String data);
    }

    private final Store store;
    private final List<TaskItem> items = new ArrayList<>();
    private int nextId = 1;

    public TaskRepository(Store store) {
        this.store = store;
        load();
    }

    private void load() {
        items.clear();
        nextId = 1;
        String raw = store == null ? null : store.load();
        if (raw == null || raw.isEmpty()) return;
        for (String line : raw.split("\n")) {
            TaskItem it = TaskItem.decode(line);
            if (it == null) continue;
            items.add(it);
            if (it.id >= nextId) nextId = it.id + 1;
        }
    }

    private void persist() {
        if (store == null) return;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append(items.get(i).encode());
        }
        store.save(sb.toString());
    }

    /** 全部任务（新添加的排最前面）。返回的是只读副本。 */
    public List<TaskItem> all() {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }

    /**
     * 按标题关键字过滤（忽略大小写与首尾空格）。
     * 关键字为 null / 空白时返回全部任务。返回的是只读快照，不会随仓库变化而变。
     */
    public List<TaskItem> search(String keyword) {
        if (keyword == null) return all();
        String kw = keyword.trim();
        if (kw.isEmpty()) return all();
        String low = kw.toLowerCase(Locale.ROOT);
        List<TaskItem> out = new ArrayList<>();
        for (TaskItem it : items) {
            if (it.title != null && it.title.toLowerCase(Locale.ROOT).contains(low)) {
                out.add(it);
            }
        }
        return Collections.unmodifiableList(out);
    }

    public TaskItem findById(int id) {
        for (TaskItem it : items) {
            if (it.id == id) return it;
        }
        return null;
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int doneCount() {
        int n = 0;
        for (TaskItem it : items) if (it.done) n++;
        return n;
    }

    public int pendingCount() {
        return items.size() - doneCount();
    }

    /** 添加任务；标题为空返回 null。 */
    public TaskItem add(String title) {
        if (title == null) return null;
        String t = title.trim();
        if (t.isEmpty()) return null;
        TaskItem it = new TaskItem(nextId++, t, false, System.currentTimeMillis());
        items.add(0, it);
        persist();
        return it;
    }

    /** 切换完成状态；找不到返回 false。 */
    public boolean toggle(int id) {
        for (int i = 0; i < items.size(); i++) {
            TaskItem it = items.get(i);
            if (it.id == id) {
                items.set(i, it.withDone(!it.done));
                persist();
                return true;
            }
        }
        return false;
    }

    /** 删除任务；找不到返回 false。 */
    public boolean remove(int id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id == id) {
                items.remove(i);
                persist();
                return true;
            }
        }
        return false;
    }

    public void clear() {
        items.clear();
        persist();
    }

    /** 仅当列表为空时才写入示例任务（避免覆盖用户数据）。返回是否写入。 */
    public boolean addSamplesIfEmpty(String... titles) {
        if (!items.isEmpty() || titles == null || titles.length == 0) return false;
        // 按传入顺序依次追加，最终列表顺序与参数一致（第一条在最上面）
        for (int i = 0; i < titles.length; i++) {
            String t = titles[i];
            if (t == null || t.trim().isEmpty()) continue;
            items.add(new TaskItem(nextId++, t.trim(), false, System.currentTimeMillis()));
        }
        persist();
        return true;
    }
}