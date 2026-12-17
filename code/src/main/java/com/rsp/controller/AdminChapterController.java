package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.entity.Chapter;
import com.rsp.service.StoryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 章节维护接口（人员1 契约表 10 未列出，属新增，不修改任何已定接口）。
 * 契约 5.2 的故事详情要返回 chapters，且关卡必须挂在章节下，所以这组接口是必需的。
 */
@RestController
@RequestMapping("/api/admin/chapters")
@PreAuthorize("hasAuthority('story:manage')")
public class AdminChapterController {

    private final StoryService storyService;

    public AdminChapterController(StoryService storyService) {
        this.storyService = storyService;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam(required = false) Long storyId,
                                    @RequestParam(required = false) Integer status) {
        return R.ok(storyService.chapters(storyId, status));
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody Chapter chapter) {
        return R.ok(R.m("chapterId", storyService.createChapter(chapter), "version", 1));
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody Chapter chapter) {
        chapter.setChapterId(id);
        storyService.updateChapter(chapter);
        return R.ok(null);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        storyService.deleteChapter(id);
        return R.ok(null);
    }
}
