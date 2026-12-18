package com.rsp.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface LeaderboardMapper {

    @Select("SELECT v.user_id, v.nickname, v.total_points, v.correct_rate, v.avg_duration " +
            "FROM v_leaderboard_total v " +
            "JOIN user u ON u.user_id = v.user_id " +
            "WHERE u.status = 0 " +
            "ORDER BY v.total_points DESC LIMIT #{limit}")
    List<Map<String, Object>> totalTop(@Param("limit") int limit);

    @Select("SELECT id, week_no, user_id, total_points, correct_rate, avg_duration, rank_no, snapshot_at " +
            "FROM leaderboard_week WHERE week_no=#{weekNo} ORDER BY rank_no")
    List<Map<String, Object>> weekly(@Param("weekNo") String weekNo);
}
