package com.rsp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_badge")
public class UserBadge {

    private Long userId;
    private Long badgeId;
    private LocalDateTime achievedAt;
    private Long attemptId;
}
