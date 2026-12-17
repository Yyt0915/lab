package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.service.StoryService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/stories")
public class StoryController {

    private final StoryService service;

    public StoryController(StoryService s) { this.service = s; }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size) {
        return R.ok(service.list(page, Math.min(size, 50)));
    }

    @GetMapping("/{storyId}")
    public Map<String, Object> detail(@PathVariable Long storyId) {
        return R.ok(service.detail(storyId));
    }
}