// Role.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data @TableName("role")
public class Role {
    @TableId(type = IdType.AUTO) private Long roleId;
    private String roleCode; private String roleName; private String description;
    private Integer isBuiltin; private Integer status;
}