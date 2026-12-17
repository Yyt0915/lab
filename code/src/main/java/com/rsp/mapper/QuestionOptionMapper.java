// QuestionOptionMapper.java
package com.rsp.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.QuestionOption;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

public interface QuestionOptionMapper extends BaseMapper<QuestionOption> {
    @Delete("delete from question_option where question_id=#{qid}")
    int deleteByQuestion(@Param("qid") Long qid);
}