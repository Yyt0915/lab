package com.rsp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.AnswerRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface AnswerRecordMapper extends BaseMapper<AnswerRecord> {

    @Select("select ar.* from answer_record ar " +
            "join attempt_question aq on aq.attempt_question_id = ar.attempt_question_id " +
            "join attempt a on a.attempt_id = aq.attempt_id " +
            "where a.user_id=#{uid} and ar.is_correct=0 order by ar.answered_at desc")
    List<AnswerRecord> wrongByUser(@Param("uid") Long uid);
}
