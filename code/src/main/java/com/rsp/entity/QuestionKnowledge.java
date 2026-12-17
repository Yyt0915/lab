// QuestionKnowledge.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;

@Data @TableName("question_knowledge")
public class QuestionKnowledge {
    @TableId(type = IdType.INPUT) private Long questionId;
    private Long knowledgeId; private BigDecimal weight; private Integer isPrimary;
}