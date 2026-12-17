package com.rsp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("attempt")
public class Attempt {

    @TableId(type = IdType.AUTO)
    private Long attemptId;

    private Long userId;
    private Long levelId;
    private Integer attemptSeq;
    private LocalDate attemptDate;
    private Integer retryNo;
    private Integer status;
    private LocalDateTime startTime;
    private LocalDateTime submitTime;
    private Integer durationSec;
    private BigDecimal score;
    private Integer stars;
    private Integer correctCount;
    private Integer totalCount;
    private String idempotencyKey;
    private Integer switchCount;
    private String clientIp;
    private Integer abnormalFlag;
}
