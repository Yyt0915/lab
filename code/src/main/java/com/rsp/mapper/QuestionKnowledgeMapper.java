// QuestionKnowledgeMapper.java
package com.rsp.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.QuestionKnowledge;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

public interface QuestionKnowledgeMapper extends BaseMapper<QuestionKnowledge> {
    @Delete("delete from question_knowledge where question_id=#{qid}")
    int deleteByQuestion(@Param("qid") Long qid);
}