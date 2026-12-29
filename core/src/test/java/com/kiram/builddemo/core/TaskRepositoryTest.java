package com.kiram.builddemo.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TaskRepositoryTest {

    /** 用内存字符串模拟 SharedPreferences 的存储。 */
    static class MemStore implements TaskRepository.Store {
        String data = "";

        @Override public String load() {
            return data;
        }

        @Override public void save(String d) {
            data = d;
        }
    }

    @Test
    public void addToggleRemoveAndReload() {
        MemStore store = new MemStore();
        TaskRepository repo = new TaskRepository(store);
        assertTrue(repo.isEmpty());

        TaskItem a = repo.add("  第一件事  ");
        assertNotNull(a);
        assertEquals("第一件事", a.title);
        assertFalse(a.done);
        assertEquals(1, a.id);

        TaskItem b = repo.add("第二件事");
        assertNull(repo.add("   "));
        assertNull(repo.add(null));
        assertEquals(2, repo.size());
        assertEquals(0, repo.doneCount());
        assertEquals(2, repo.pendingCount());

        // 切换完成状态
        assertTrue(repo.toggle(a.id));
        assertEquals(1, repo.doneCount());
        assertEquals(1, repo.pendingCount());
        assertFalse(repo.toggle(999));

        // 删除
        assertTrue(repo.remove(b.id));
        assertFalse(repo.remove(b.id));
        assertEquals(1, repo.size());

        // 模拟杀掉 App 重新打开：从同一个 Store 重新加载
        TaskRepository again = new TaskRepository(store);
        assertEquals(1, again.size());
        assertTrue(again.all().get(0).done);
        assertEquals("第一件事", again.all().get(0).title);

        // 重新加载后从当前最大 id 往后继续编号（已删除的最大 id 会被复用，不会与现存任务冲突）
        TaskItem c = again.add("第三件事");
        assertEquals(2, c.id);
        assertNotNull(again.findById(1));
        assertEquals(2, again.size());
        // 新添加的排在最前面
        assertEquals("第三件事", again.all().get(0).title);
    }

    @Test
    public void specialCharactersSurviveRoundTrip() {
        MemStore store = new MemStore();
        TaskRepository repo = new TaskRepository(store);
        repo.add("a\tb\nc\\d");
        repo.add("x\ry");

        TaskRepository again = new TaskRepository(store);
        assertEquals(2, again.size());
        assertEquals("x\ry", again.all().get(0).title);
        assertEquals("a\tb\nc\\d", again.all().get(1).title);
    }

    @Test
    public void corruptLinesAreIgnored() {
        MemStore store = new MemStore();
        store.data = "garbage\n1\t正常任务\t0\t100\n\n2\t\t0\t1\nx\ty\tz\tw\n-5\t负数\t0\t1\n";
        TaskRepository repo = new TaskRepository(store);
        assertEquals(1, repo.size());
        assertEquals("正常任务", repo.all().get(0).title);
        assertEquals(1, repo.all().get(0).id);
    }

    @Test
    public void samplesOnlyAddedWhenEmpty() {
        TaskRepository repo = new TaskRepository(new MemStore());
        assertTrue(repo.addSamplesIfEmpty("一", "二", "三"));
        assertEquals(3, repo.size());
        assertEquals("一", repo.all().get(0).title);
        assertFalse(repo.addSamplesIfEmpty("四"));
        assertEquals(3, repo.size());

        int id = repo.all().get(0).id;
        repo.clear();
        assertEquals(0, repo.size());
        assertNull(repo.findById(id));
        assertTrue(repo.addSamplesIfEmpty("重新开始"));
        assertEquals(1, repo.size());
        assertEquals("重新开始", repo.all().get(0).title);
    }
}
