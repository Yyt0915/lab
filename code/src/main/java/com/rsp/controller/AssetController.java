package com.rsp.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rsp.common.ApiException;
import com.rsp.common.Err;
import com.rsp.common.PageResult;
import com.rsp.common.R;
import com.rsp.common.UserCtx;
import com.rsp.entity.MediaAsset;
import com.rsp.mapper.MediaAssetMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/**
 * 素材接口（人员1 契约表 10 未包含，属新增；不修改任何已定接口）。
 * 新增原因：P06 素材浏览 / P08 素材管理需要，media_asset 表已由人员2 设计。
 */
@RestController
@RequestMapping("/api/admin/assets")
@PreAuthorize("hasAuthority('story:manage')")
public class AssetController {

    @Value("${app.upload-dir}")
    private String uploadDir;

    private final MediaAssetMapper mapper;

    public AssetController(MediaAssetMapper mapper) {
        this.mapper = mapper;
    }

    /** 上传素材：multipart/form-data，字段名 file */
    @PostMapping
    public Map<String, Object> upload(@RequestParam("file") MultipartFile file,
                                      @RequestParam(defaultValue = "1") Integer assetType,
                                      @RequestParam(required = false) String copyrightNote) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new ApiException(Err.PARAM, "文件为空");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new ApiException(Err.PARAM, "文件不能超过 5MB");
        }

        String month = LocalDate.now().toString().substring(0, 7).replace("-", "");
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf(".")) : "";
        String stored = UUID.randomUUID().toString().replace("-", "") + ext;

        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(month);
        Files.createDirectories(dir);
        file.transferTo(dir.resolve(stored).toFile());

        MediaAsset a = new MediaAsset();
        a.setAssetType(assetType);
        a.setFileName(original);
        a.setFileUrl("/uploads/" + month + "/" + stored);
        a.setMimeType(file.getContentType());
        a.setFileSize(file.getSize());
        a.setCopyrightNote(copyrightNote);
        a.setStorageType(1);
        a.setUploaderId(UserCtx.id());
        a.setStatus(0);
        mapper.insert(a);

        return R.ok(R.m("assetId", a.getAssetId(),
                "fileUrl", a.getFileUrl(),
                "fileName", a.getFileName()));
    }

    /** 素材列表 */
    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size,
                                    @RequestParam(required = false) Integer assetType) {
        Page<MediaAsset> p = mapper.selectPage(new Page<>(page, Math.min(size, 50)),
                Wrappers.<MediaAsset>lambdaQuery()
                        .eq(assetType != null, MediaAsset::getAssetType, assetType)
                        .orderByDesc(MediaAsset::getAssetId));
        return R.ok(new PageResult<>(p.getRecords(), p.getTotal(), page, size));
    }
}
