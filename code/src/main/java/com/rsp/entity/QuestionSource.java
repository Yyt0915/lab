// QuestionSource.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data @TableName("question_source")
public class QuestionSource {
    @TableId(type = IdType.INPUT) private Long questionId;
    private Long sourceId; private String quote; private Integer isPrimary;
}