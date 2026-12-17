// QuestionVersion.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data @TableName("question_version")
public class QuestionVersion {
    @TableId(type = IdType.INPUT) private Long questionId;
    private Integer version; private String stem; private String optionsJson; private String answerJson;
    private String analysis; private Integer difficulty; private Long createdBy;
    private LocalDateTime createdAt;
}