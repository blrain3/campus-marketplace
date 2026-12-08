package com.campus.marketplace.storage;

import com.campus.marketplace.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** 本地磁盘存储：落在 app.upload.dir，由 WebConfig 映射到 /uploads/**。 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalImageStorage implements ImageStorage {

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir = "./uploads";

    @Override
    public String store(MultipartFile file) {
        String name = FileNames.randomName(file.getContentType());
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(name).toFile());
        } catch (IOException e) {
            throw new BizException(500, "图片保存失败：" + e.getMessage());
        }
        return "/uploads/" + name;
    }
}
