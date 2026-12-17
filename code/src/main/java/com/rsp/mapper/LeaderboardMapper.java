package com.rsp.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface LeaderboardMapper {

    @Select("SELECT user_id, nickname, total_points, correct_rate, avg_duration " +
            "FROM v_leaderboard_total ORDER BY total_points DESC LIMIT #{limit}")
    List<Map<String, Object>> totalTop(@Param("limit") int limit);

    @Select("SELECT id, week_no, user_id, total_points, correct_rate, avg_duration, rank_no, snapshot_at " +
            "FROM leaderboard_week WHERE week_no=#{weekNo} ORDER BY rank_no")
    List<Map<String, Object>> weekly(@Param("weekNo") String weekNo);
}
