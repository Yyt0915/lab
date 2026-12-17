// AuditLog.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("audit_log")
public class AuditLog {
    @TableId(type = IdType.AUTO) private Long auditId;
    private Long userId; private String action; private String objectType; private Long objectId;
    private String beforeValue; private String afterValue; private String ip;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
}