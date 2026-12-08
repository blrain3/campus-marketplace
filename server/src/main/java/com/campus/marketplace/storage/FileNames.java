package com.campus.marketplace.storage;

import java.util.UUID;

/** 生成随机对象名，扩展名由 MIME 决定，避免用客户端文件名。 */
final class FileNames {
    private FileNames() {}

    static String randomName(String contentType) {
        String ext = switch (contentType == null ? "" : contentType.toLowerCase()) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
        return UUID.randomUUID().toString().replace("-", "") + ext;
    }
}
