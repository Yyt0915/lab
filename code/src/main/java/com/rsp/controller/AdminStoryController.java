package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.entity.Story;
import com.rsp.service.StoryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/stories")
@PreAuthorize("hasAuthority('story:manage')")
public class AdminStoryController {

    private final StoryService service;

    public AdminStoryController(StoryService s) { this.service = s; }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size) {
        return R.ok(service.adminList(page, Math.min(size, 50)));
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        return R.ok(service.adminDetail(id));
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody Story s) {
        return R.ok(R.m("storyId", service.create(s)));
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody Story s) {
        s.setStoryId(id);
        service.update(s);
        return R.ok(null);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        service.deleteStory(id);
        return R.ok(null);
    }
}