// Question.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("question")
public class Question {
    @TableId(type = IdType.AUTO) private Long questionId;
    private Integer questionType; private String stem; private Long stemAssetId;
    private Integer difficulty; private String analysis; private Integer currentVersion;
    private Integer status; private Long createdBy; private Integer isDeleted;
    @Version private Integer version;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updatedAt;
}