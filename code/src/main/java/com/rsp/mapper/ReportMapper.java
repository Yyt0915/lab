package com.rsp.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface ReportMapper {

    @Select("SELECT w.question_id, w.answer_content, w.answered_at, w.level_id, q.stem " +
            "FROM v_wrong_question w JOIN question q ON q.question_id = w.question_id " +
            "WHERE w.user_id=#{uid} ORDER BY w.answered_at DESC")
    List<Map<String, Object>> wrongByUser(@Param("uid") Long uid);

    @Select("SELECT knowledge_id, mastery, sample_count FROM v_user_mastery WHERE user_id=#{uid}")
    List<Map<String, Object>> masteryByUser(@Param("uid") Long uid);

    @Select("SELECT question_id, stem, knowledge_id, knowledge_name, chapter_id, chapter_title, " +
            "source_id, source_title, quote FROM v_question_trace WHERE question_id=#{qid}")
    List<Map<String, Object>> traceByQuestion(@Param("qid") Long qid);
}
