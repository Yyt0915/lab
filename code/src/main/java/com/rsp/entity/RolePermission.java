// RolePermission.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data @TableName("role_permission")
public class RolePermission {
    @TableId(type = IdType.INPUT) private Long roleId;
    private Long permissionId;
}