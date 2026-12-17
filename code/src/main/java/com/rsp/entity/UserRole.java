// UserRole.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("user_role")
public class UserRole {
    @TableId(type = IdType.INPUT) private Long userId;
    private Long roleId; private Long grantedBy; private LocalDateTime grantedAt;
}