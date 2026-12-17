// Permission.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data @TableName("permission")
public class Permission {
    @TableId(type = IdType.AUTO) private Long permissionId;
    private String permCode; private String permName; private String moduleCode;
    private Integer dataScope; private String description;
}