// QuestionSourceMapper.java
package com.rsp.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.QuestionSource;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

public interface QuestionSourceMapper extends BaseMapper<QuestionSource> {
    @Delete("delete from question_source where question_id=#{qid}")
    int deleteByQuestion(@Param("qid") Long qid);
}