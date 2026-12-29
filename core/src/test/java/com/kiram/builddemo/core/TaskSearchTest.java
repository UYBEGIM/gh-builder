package com.kiram.builddemo.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

/** TaskRepository.search 的单元测试：空关键字返回全部，其它按标题不区分大小写包含匹配。 */
public class TaskSearchTest {

    private static TaskRepository freshRepo() {
        return new TaskRepository(new TaskRepositoryTest.MemStore());
    }

    @Test
    public void nullOrBlankKeywordReturnsEverything() {
        TaskRepository repo = freshRepo();
        repo.add("写文档");
        repo.add("Fix build");

        List<TaskItem> all = repo.search(null);
        assertNotNull(all);
        assertEquals(2, all.size());

        assertEquals(2, repo.search("").size());
        assertEquals(2, repo.search("   ").size());
        assertEquals(2, repo.all().size());
    }

    @Test
    public void keywordIsTrimmedAndCaseInsensitive() {
        TaskRepository repo = freshRepo();
        repo.add("Fix build script");
        repo.add("Write BUILD docs");
        repo.add("写文档");

        // 新添加的排在最前面：写文档 -> Write BUILD docs -> Fix build script
        List<TaskItem> hit = repo.search("  build ");
        assertEquals(2, hit.size());
        assertTrue(hit.get(0).title.contains("BUILD"));
        assertTrue(hit.get(1).title.contains("build"));

        List<TaskItem> upper = repo.search("FIX");
        assertEquals(1, upper.size());
        assertEquals("Fix build script", upper.get(0).title);

        List<TaskItem> cn = repo.search("文档");
        assertEquals(1, cn.size());
        assertEquals("写文档", cn.get(0).title);
    }

    @Test
    public void noMatchReturnsEmptyListAndDoesNotTouchData() {
        TaskRepository repo = freshRepo();
        repo.add("只有一个任务");
        repo.toggle(repo.all().get(0).id);

        List<TaskItem> none = repo.search("不存在的关键字");
        assertNotNull(none);
        assertTrue(none.isEmpty());

        // 搜索不能影响原有数据和统计
        assertEquals(1, repo.size());
        assertEquals(1, repo.doneCount());
        assertEquals(0, repo.pendingCount());
    }
}