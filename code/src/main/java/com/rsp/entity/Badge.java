package com.rsp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("badge")
public class Badge {

    @TableId(type = IdType.AUTO)
    private Long badgeId;

    private String badgeCode;
    private String badgeName;
    private Integer ruleType;
    private String ruleValue;
    private Long iconAssetId;
    private String description;
    private Integer status;
}
