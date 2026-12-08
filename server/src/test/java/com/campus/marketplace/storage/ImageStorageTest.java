package com.campus.marketplace.storage;

import com.adobe.testing.s3mock.S3MockApplication;
import com.adobe.testing.s3mock.junit5.S3MockExtension;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/** 对象存储实现在 S3 兼容服务（S3Mock）上的真实读写验证。 */
class ImageStorageTest {

    @RegisterExtension
    static final S3MockExtension S3 = S3MockExtension.builder()
            .silent()
            .withSecureConnection(false)
            // 注意：S3Mock 是独立 Spring Boot 应用，会加载 classpath 的 application.yml，
            // 默认占用 8080，跑测试前需保证本机没有服务占用该端口（CI 中测试先于启动服务执行）
            .withInitialBuckets("campus-test")
            .build();

    private static final byte[] PNG = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8AAAwAB/wD/AP8AAAD//wMAUEsBAi0AFAAGAAgAAAAhAJxOXiHiAAAABgEAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA==");

    @Test
    void minioStorageWritesObjectAndReturnsPublicUrl() throws Exception {
        String endpoint = "http://127.0.0.1:" + S3.getHttpPort();
        MinioImageStorage storage = new MinioImageStorage();
        storage.configure(endpoint, "foo", "bar", "campus-test", "");

        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", PNG);
        String url = storage.store(file);

        assertTrue(url.startsWith(endpoint + "/campus-test/"), "URL 应以 endpoint/桶名 开头：" + url);
        assertTrue(url.endsWith(".png"));

        String object = url.substring((endpoint + "/campus-test/").length());
        MinioClient client = MinioClient.builder().endpoint(endpoint).credentials("foo", "bar").build();
        try (InputStream in = client.getObject(GetObjectArgs.builder().bucket("campus-test").object(object).build())) {
            assertArrayEquals(PNG, in.readAllBytes(), "对象内容应与上传内容一致");
        }
    }

    @Test
    void localStorageWritesFileAndReturnsUploadPath() {
        LocalImageStorage storage = new LocalImageStorage();
        String url = storage.store(new MockMultipartFile("file", "a.png", "image/png", PNG));
        assertTrue(url.startsWith("/uploads/") && url.endsWith(".png"), url);
    }
}
