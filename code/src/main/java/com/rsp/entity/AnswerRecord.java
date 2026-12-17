package com.rsp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("answer_record")
public class AnswerRecord {

    @TableId(type = IdType.AUTO)
    private Long answerId;

    private Long attemptQuestionId;
    private Long questionId;
    private String answerContent;
    private Integer isCorrect;
    private BigDecimal scoreGot;
    private Integer timeSpent;
    private LocalDateTime answeredAt;
    private Integer changedCount;
}
