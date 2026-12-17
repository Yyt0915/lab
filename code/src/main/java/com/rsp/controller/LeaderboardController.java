package com.rsp.controller;

import com.rsp.common.R;
import com.rsp.service.LeaderboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/leaderboards")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    /** P09 总榜 */
    @GetMapping("/total")
    public Map<String, Object> total() {
        return R.ok(leaderboardService.total());
    }

    /** P09 周榜（leaderboard_week 暂无定时快照，MVP 返回空列表） */
    @GetMapping("/weekly")
    public Map<String, Object> weekly() {
        return R.ok(leaderboardService.weekly());
    }
}
