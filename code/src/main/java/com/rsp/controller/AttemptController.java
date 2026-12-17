package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.common.UserCtx;
import com.rsp.service.PlayService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/attempts")
@PreAuthorize("hasAuthority('level:play')")
public class AttemptController {

    private final PlayService playService;

    public AttemptController(PlayService playService) {
        this.playService = playService;
    }

    /** 保存作答草稿 */
    @PutMapping("/{id}/answers")
    public Map<String, Object> saveAnswers(@PathVariable Long id,
                                           @RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> answers = (List<Map<String, Object>>) body.get("answers");
        playService.saveAnswers(UserCtx.id(), id, answers);
        return R.ok(null);
    }

    /** API-04 提交判分结算 */
    @PostMapping("/{id}/submit")
    public Map<String, Object> submit(@PathVariable Long id) {
        return R.ok(playService.submit(UserCtx.id(), id));
    }

    /** 结果页详情 */
    @GetMapping("/{id}")
    public Map<String, Object> result(@PathVariable Long id) {
        return R.ok(playService.result(UserCtx.id(), id));
    }

    /** API-05 闯关记录 */
    @GetMapping("/my")
    public Map<String, Object> myAttempts() {
        return R.ok(playService.myAttempts(UserCtx.id()));
    }
}
