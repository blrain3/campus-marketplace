package com.campus.marketplace.storage;

import com.campus.marketplace.common.BizException;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/** MinIO / S3 兼容对象存储：桶设为匿名只读，URL 直接可展示。 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "minio")
public class MinioImageStorage implements ImageStorage {

    @Value("${app.storage.minio.endpoint:http://127.0.0.1:9000}")
    private String endpoint;

    @Value("${app.storage.minio.access-key:minioadmin}")
    private String accessKey;

    @Value("${app.storage.minio.secret-key:minioadmin123}")
    private String secretKey;

    @Value("${app.storage.minio.bucket:campus-marketplace}")
    private String bucket;

    @Value("${app.storage.minio.public-base:}")
    private String publicBase;

    private MinioClient client;

    /** 供测试与手工装配使用；生产环境由 {@link #init()} 读取配置调用 */
    public void configure(String endpoint, String accessKey, String secretKey, String bucket, String publicBase) {
        this.endpoint = endpoint;
        this.accessKey = accessKey;
        this.secretKey = secretKey;
        this.bucket = bucket;
        this.publicBase = publicBase;
        this.init();
    }

    @PostConstruct
    public void init() {
        client = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
        try {
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                try {
                    client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                } catch (Exception ignored) {
                    // 并发初始化或桶已存在：忽略，下面继续设置策略
                }
            }
            // 匿名只读，前端可直接访问图片
            String policy = """
                {"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":["*"]},
                "Action":["s3:GetObject"],"Resource":["arn:aws:s3:::%s/*"]}]}""".formatted(bucket);
            try {
                client.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(policy).build());
            } catch (Exception e) {
                // 部分 S3 兼容实现不支持桶策略：仅告警，不影响上传与读取
                System.err.println("设置桶匿名只读策略失败（可忽略）：" + e.getMessage());
            }
        } catch (Exception e) {
            throw new IllegalStateException("MinIO 初始化失败：" + e.getMessage(), e);
        }
    }

    @Override
    public String store(MultipartFile file) {
        String name = FileNames.randomName(file.getContentType());
        try (InputStream in = file.getInputStream()) {
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket).object(name)
                    .stream(in, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
        } catch (Exception e) {
            throw new BizException(500, "图片上传失败：" + e.getMessage());
        }
        String base = publicBase == null || publicBase.isBlank() ? endpoint : publicBase;
        return base.replaceAll("/+$", "") + "/" + bucket + "/" + name;
    }
}
