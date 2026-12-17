package com.rsp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("attempt_question")
public class AttemptQuestion {

    @TableId(type = IdType.AUTO)
    private Long attemptQuestionId;

    private Long attemptId;
    private Long questionId;
    private Integer questionVersion;
    private Integer seq;
    private BigDecimal score;
    private String optionOrder;
    private LocalDateTime startedAt;
}
