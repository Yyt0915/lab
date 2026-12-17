package com.rsp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.AttemptQuestion;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface AttemptQuestionMapper extends BaseMapper<AttemptQuestion> {

    @Select("select * from attempt_question where attempt_id=#{aid} order by seq")
    List<AttemptQuestion> byAttempt(@Param("aid") Long aid);
}
