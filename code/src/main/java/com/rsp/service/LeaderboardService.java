package com.rsp.service;

import com.rsp.common.R;
import com.rsp.mapper.LeaderboardMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class LeaderboardService {

    private final LeaderboardMapper leaderboardMapper;

    public LeaderboardService(LeaderboardMapper leaderboardMapper) {
        this.leaderboardMapper = leaderboardMapper;
    }

    public List<Map<String, Object>> total() {
        List<Map<String, Object>> rows = leaderboardMapper.totalTop(50);
        List<Map<String, Object>> out = new ArrayList<>();
        int rank = 1;
        for (Map<String, Object> r : rows) {
            out.add(R.m(
                    "rankNo", rank++,
                    "userId", r.get("user_id"),
                    "nickname", r.get("nickname"),
                    "totalPoints", r.get("total_points"),
                    "correctRate", r.get("correct_rate"),
                    "avgDuration", r.get("avg_duration")
            ));
        }
        return out;
    }

    public List<Map<String, Object>> weekly() {
        String weekNo = LocalDate.now().format(DateTimeFormatter.ISO_WEEK_DATE);
        List<Map<String, Object>> rows = leaderboardMapper.weekly(weekNo);
        return rows == null ? new ArrayList<>() : rows;
    }
}
