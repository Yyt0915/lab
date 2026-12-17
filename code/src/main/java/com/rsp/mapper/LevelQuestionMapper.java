// LevelQuestionMapper.java
package com.rsp.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.LevelQuestion;
import org.apache.ibatis.annotations.*;
import java.util.List;

public interface LevelQuestionMapper extends BaseMapper<LevelQuestion> {
    @Delete("delete from level_question where level_id=#{lid}")
    int deleteByLevel(@Param("lid") Long lid);

    @Select("select * from level_question where level_id=#{lid} order by seq")
    List<LevelQuestion> byLevel(@Param("lid") Long lid);

    @Update("update level_question set question_version=#{v} where question_id=#{qid}")
    int syncVersion(@Param("qid") Long qid, @Param("v") Integer v);
}