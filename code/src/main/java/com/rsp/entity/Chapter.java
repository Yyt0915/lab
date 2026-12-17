// Chapter.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("chapter")
public class Chapter {
    @TableId(type = IdType.AUTO) private Long chapterId;
    private Long storyId; private String title; private String summary; private Long sceneAssetId;
    private Integer unlockMode; private LocalDateTime unlockTime; private Integer sortNo;
    private Integer status; private Integer isDeleted; private LocalDateTime deletedAt;
    @Version private Integer version;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updatedAt;
}