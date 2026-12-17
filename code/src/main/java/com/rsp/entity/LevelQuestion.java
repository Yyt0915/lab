// LevelQuestion.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;

@Data @TableName("level_question")
public class LevelQuestion {
    @TableId(type = IdType.INPUT) private Long levelId;
    private Long questionId; private Integer seq; private BigDecimal score; private Integer questionVersion;
}