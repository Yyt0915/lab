package com.rsp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("level_progress")
public class LevelProgress {

    @TableId(type = IdType.AUTO)
    private Long progressId;

    private Long userId;
    private Long levelId;
    private Integer status;
    private BigDecimal bestScore;
    private Integer bestStars;
    private Integer passCount;
    private Long lastAttemptId;
    private Integer unlockType;
    private LocalDateTime unlockedAt;
    private LocalDateTime firstPassedAt;
}
