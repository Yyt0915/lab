// Level.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @TableName("level")
public class Level {
    @TableId(type = IdType.AUTO) private Long levelId;
    private Long chapterId; private String title; private String intro; private Long coverAssetId;
    private Integer questionCount; private Integer timeLimitSec; private BigDecimal passScore;
    private Integer maxAttemptPerDay; private String starRule; private Integer randomQuestion;
    private Integer randomOption; private Integer sortNo; private Integer status;
    private Integer isDeleted;
    @Version private Integer version;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updatedAt;
}