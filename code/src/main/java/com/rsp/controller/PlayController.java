package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.common.UserCtx;
import com.rsp.service.PlayService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class PlayController {

    private final PlayService playService;

    public PlayController(PlayService playService) {
        this.playService = playService;
    }

    /** API-02 关卡地图：章节下关卡 + 本人最佳成绩 */
    @GetMapping("/chapters/{chapterId}/levels")
    public Map<String, Object> levelMap(@PathVariable Long chapterId) {
        return R.ok(playService.levelMap(chapterId, UserCtx.id()));
    }

    /** 全部关卡地图（不按章节过滤） */
    @GetMapping("/levels")
    public Map<String, Object> allLevels() {
        return R.ok(playService.levelMap(null, UserCtx.id()));
    }

    /** API-03 开始答题 */
    @PostMapping("/levels/{levelId}/start")
    @PreAuthorize("hasAuthority('level:play')")
    public Map<String, Object> start(@PathVariable Long levelId,
                                     @RequestBody(required = false) Map<String, Object> body) {
        String idemKey = body == null ? null : (String) body.get("idempotencyKey");
        return R.ok(playService.start(UserCtx.id(), levelId, idemKey));
    }
}
