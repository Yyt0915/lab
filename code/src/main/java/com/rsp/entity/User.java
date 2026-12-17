// com/rsp/entity/User.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {
    @TableId(type = IdType.AUTO) private Long userId;
    private String username; private String passwordHash; private String nickname;
    private String realName; private Long avatarAssetId; private Long classId;
    private Integer status; private Integer loginFailCount;
    private LocalDateTime lockUntil; private LocalDateTime lastLoginAt;
    private byte[] lastLoginIp;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updatedAt;
}