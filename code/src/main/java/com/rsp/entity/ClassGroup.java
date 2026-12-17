// ClassGroup.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data @TableName("class_group")
public class ClassGroup {
    @TableId(type = IdType.AUTO) private Long classId;
    private String className; private String college; private Integer grade;
    private Long teacherId; private Integer status;
}