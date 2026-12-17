// MediaAsset.java
package com.rsp.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data @TableName("media_asset")
public class MediaAsset {
    @TableId(type = IdType.AUTO) private Long assetId;
    private Integer assetType; private String fileName; private String fileUrl; private String mimeType;
    private Long fileSize; private String copyrightNote; private Integer storageType;
    private Long uploaderId; private Integer status;
}