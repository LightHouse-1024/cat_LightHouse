package light.house.basic.controller;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.region.Region;
import light.house.basic.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api")
public class UploadController {

    @Value("${cos.secret-id:}")
    private String secretId;
    @Value("${cos.secret-key:}")
    private String secretKey;
    @Value("${cos.bucket:}")
    private String bucket;
    @Value("${cos.region:ap-nanjing}")
    private String region;

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("cloudPath") String cloudPath) {

        if (file.isEmpty()) return Result.fail("文件不能为空");
        log.info("上传文件: {} -> {}, size={}", file.getOriginalFilename(), cloudPath, file.getSize());

        try {
            COSCredentials cred = new BasicCOSCredentials(secretId, secretKey);
            ClientConfig clientConfig = new ClientConfig(new Region(region));
            COSClient cosClient = new COSClient(cred, clientConfig);

            // cloudPath 以 / 开头，去掉前缀
            String key = cloudPath.startsWith("/") ? cloudPath.substring(1) : cloudPath;

            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());

            PutObjectRequest putRequest = new PutObjectRequest(bucket, key, file.getInputStream(), metadata);
            cosClient.putObject(putRequest);
            cosClient.shutdown();

            String fileUrl = String.format("https://%s.cos.%s.myqcloud.com/%s", bucket, region, key);
            String fileId = "cloud://" + bucket + "/" + key;

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("fileUrl", fileUrl);
            result.put("fileId", fileId);
            log.info("上传成功: {}", fileUrl);
            return Result.ok(result);
        } catch (Exception e) {
            log.error("COS上传失败", e);
            return Result.fail("上传失败: " + e.getMessage());
        }
    }
}
