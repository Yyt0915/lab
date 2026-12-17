// Story.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("story")
public class Story {
    @TableId(type = IdType.AUTO) private Long storyId;
    private String title; private String subtitle; private String summary; private String era;
    private Long coverAssetId; private Integer sortNo; private Integer publishStatus;
    private LocalDateTime publishedAt; private Integer isDeleted; private LocalDateTime deletedAt;
    @Version private Integer version;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updatedAt;
}