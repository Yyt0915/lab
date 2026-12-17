package com.rsp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("point_transaction")
public class PointTransaction {

    @TableId(type = IdType.AUTO)
    private Long txnId;

    private String txnNo;
    private Long userId;
    private Long attemptId;
    private Integer bizType;
    private Integer points;
    private Integer balanceAfter;
    private LocalDate txnDate;
    private String remark;
    private LocalDateTime createdAt;
}
