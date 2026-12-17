// SourceMaterial.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data @TableName("source_material")
public class SourceMaterial {
    @TableId(type = IdType.AUTO) private Long sourceId;
    private String title; private String author; private String publisher; private Integer publishYear;
    private Integer sourceType; private String url; private String pageRef;
    private Integer verified; private Long verifiedBy;
}