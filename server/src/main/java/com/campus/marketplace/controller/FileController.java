package com.campus.marketplace.controller;

import com.campus.marketplace.common.BizException;
import com.campus.marketplace.common.Result;
import com.campus.marketplace.storage.ImageStorage;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** 商品图片上传：只接受 jpg/png/webp，单文件 ≤5MB；存储后端由 app.storage.type 决定（local / minio）。 */
@RestController
@RequestMapping("/api")
public class FileController {

    private static final List<String> ALLOWED = List.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final ImageStorage storage;

    public FileController(ImageStorage storage) { this.storage = storage; }

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) throw BizException.of("文件为空");
        if (file.getSize() > MAX_BYTES) throw BizException.of("图片超过 5MB");
        String type = file.getContentType();
        if (type == null || !ALLOWED.contains(type.toLowerCase())) {
            throw BizException.of("只支持 jpg / png / webp");
        }
        String url = storage.store(file);
        return Result.ok(Map.of("url", url, "size", file.getSize(), "type", type));
    }
}
