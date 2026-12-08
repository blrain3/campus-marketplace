package com.campus.marketplace.storage;

import org.springframework.web.multipart.MultipartFile;

/** 图片存储抽象：本地磁盘或 S3 兼容对象存储（MinIO），由 app.storage.type 选择。 */
public interface ImageStorage {
    /** 保存图片，返回可公开访问的 URL */
    String store(MultipartFile file);
}
