package com.backend.utils;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.PutObjectRequest;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Component
public class AliyunOSSOperator {

    private final OssProperties ossProperties;
    private OSS ossClient;

    // 使用构造器注入替代 @Value
    public AliyunOSSOperator(OssProperties ossProperties) {
        this.ossProperties = ossProperties;
    }

    /**
     * 初始化OSS客户端 - 容器启动后自动执行
     */
    @PostConstruct
    public void init() {
        if (ossClient != null) {
            return;
        }

        try {
            // 使用配置类的属性
            this.ossClient = new OSSClientBuilder().build(
                    ossProperties.getEndpoint(),
                    ossProperties.getAccessKeyId(),
                    ossProperties.getAccessKeySecret()
            );

            System.out.println("✅ OSS客户端初始化成功");
            System.out.println("🔧 配置信息 - Endpoint: " + ossProperties.getEndpoint() + ", Bucket: " + ossProperties.getBucketName());

        } catch (Exception e) {
            throw new RuntimeException("OSS客户端初始化失败: " + e.getMessage(), e);
        }
    }

    /**
     * 上传文件 - 字节数组版本
     */
    public String upload(byte[] content, String originalFilename) {
        // 确保客户端已初始化
        if (ossClient == null) {
            init();
        }

        // 生成对象名称
        String objectName = generateObjectName(originalFilename);

        try {
            // 检查Bucket是否存在 - 使用配置类的属性
            if (!ossClient.doesBucketExist(ossProperties.getBucketName())) {
                throw new RuntimeException("Bucket不存在: " + ossProperties.getBucketName());
            }

            // 设置文件元数据
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(content.length);
            metadata.setContentType(getContentType(originalFilename));
            metadata.setContentDisposition("inline");

            PutObjectRequest putObjectRequest = new PutObjectRequest(
                    ossProperties.getBucketName(),  // 使用配置类的属性
                    objectName,
                    new ByteArrayInputStream(content),
                    metadata
            );

            ossClient.putObject(putObjectRequest);
            String fileUrl = generateFileUrl(objectName);
            System.out.println("📤 文件上传成功: " + fileUrl);
            return fileUrl;

        } catch (Exception e) {
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }

    /**
     * 增强：支持MultipartFile直接上传
     */
    public String upload(MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                throw new IllegalArgumentException("文件不能为空");
            }
            return upload(file.getBytes(), file.getOriginalFilename());
        } catch (IOException e) {
            throw new RuntimeException("读取文件失败: " + e.getMessage(), e);
        }
    }

    /**
     * 增强：删除单个文件
     */
    public void deleteFile(String fileUrl) {
        if (ossClient == null) {
            init();
        }

        if (fileUrl == null || fileUrl.trim().isEmpty()) {
            System.out.println("⚠️ 文件URL为空，跳过删除");
            return;
        }

        try {
            String objectName = extractObjectNameFromUrl(fileUrl);
            if (objectName == null) {
                throw new RuntimeException("无法从URL中提取对象名称: " + fileUrl);
            }

            ossClient.deleteObject(ossProperties.getBucketName(), objectName);  // 使用配置类的属性
            System.out.println("🗑️ 文件删除成功: " + fileUrl);
        } catch (Exception e) {
            throw new RuntimeException("文件删除失败: " + e.getMessage(), e);
        }
    }

    /**
     * 增强：批量删除文件
     */
    public void deleteFiles(List<String> fileUrls) {
        if (fileUrls == null || fileUrls.isEmpty()) {
            return;
        }

        System.out.println("🗑️ 开始批量删除文件，数量: " + fileUrls.size());
        int successCount = 0;
        int failCount = 0;

        for (String url : fileUrls) {
            try {
                deleteFile(url);
                successCount++;
            } catch (Exception e) {
                failCount++;
                System.err.println("❌ 删除文件失败: " + url + ", error: " + e.getMessage());
            }
        }

        System.out.println("📊 批量删除完成 - 成功: " + successCount + ", 失败: " + failCount);
    }

    /**
     * 增强：检查文件是否存在
     */
    @SuppressWarnings("unused")
    public boolean exists(String fileUrl) {
        if (ossClient == null) {
            init();
        }

        if (fileUrl == null || fileUrl.trim().isEmpty()) {
            return false;
        }

        try {
            String objectName = extractObjectNameFromUrl(fileUrl);
            return ossClient.doesObjectExist(ossProperties.getBucketName(), objectName);  // 使用配置类的属性
        } catch (Exception e) {
            System.err.println("检查文件存在性失败: " + fileUrl + ", error: " + e.getMessage());
            return false;
        }
    }

    /**
     * 从URL中提取objectName
     */
    private String extractObjectNameFromUrl(String fileUrl) {
        if (fileUrl == null) {
            return null;
        }

        // 清理URL中的查询参数
        String cleanUrl = fileUrl.split("\\?")[0];

        // 构建基础URL模式 - 使用配置类的属性
        String baseUrlPattern1 = "https://" + ossProperties.getBucketName() + "." + getCleanEndpoint() + "/";
        String baseUrlPattern2 = "http://" + ossProperties.getBucketName() + "." + getCleanEndpoint() + "/";

        // 尝试匹配第一种模式
        if (cleanUrl.startsWith(baseUrlPattern1)) {
            return cleanUrl.substring(baseUrlPattern1.length());
        }

        // 尝试匹配第二种模式
        if (cleanUrl.startsWith(baseUrlPattern2)) {
            return cleanUrl.substring(baseUrlPattern2.length());
        }

        // 如果都不匹配，尝试直接提取路径部分
        try {
            java.net.URL url = new java.net.URL(cleanUrl);
            String path = url.getPath();
            return path.startsWith("/") ? path.substring(1) : path;
        } catch (Exception e) {
            throw new RuntimeException("无法解析文件URL: " + fileUrl);
        }
    }

    /**
     * 生成对象名称
     */
    private String generateObjectName(String originalFilename) {
        String dir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String fileExtension = originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : "";
        String newFileName = UUID.randomUUID().toString().replace("-", "") + fileExtension;
        return dir + "/" + newFileName;
    }

    /**
     * 根据文件名获取Content-Type
     */
    private String getContentType(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "application/octet-stream";
        }

        String extension = filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "bmp" -> "image/bmp";
            case "webp" -> "image/webp";
            case "txt" -> "text/plain";
            case "pdf" -> "application/pdf";
            case "mp4" -> "video/mp4";
            case "mov" -> "video/quicktime";
            case "avi" -> "video/x-msvideo";
            default -> "application/octet-stream";
        };
    }

    /**
     * 生成文件访问URL - 修复URL生成逻辑
     */
    private String generateFileUrl(String objectName) {
        // 正确的URL格式：https://bucket-name.endpoint/object-name
        // 注意：endpoint可能已经包含https://，需要处理
        String cleanEndpoint = getCleanEndpoint();
        return String.format("https://%s.%s/%s", ossProperties.getBucketName(), cleanEndpoint, objectName);  // 使用配置类的属性
    }

    /**
     * 获取清理后的endpoint
     */
    private String getCleanEndpoint() {
        return ossProperties.getEndpoint().replace("https://", "").replace("http://", "");  // 使用配置类的属性
    }

    /**
     * 关闭OSS客户端 - 容器销毁前自动执行
     */
    @PreDestroy
    public void shutdown() {
        if (ossClient != null) {
            ossClient.shutdown();
            ossClient = null;
            System.out.println("🔚 OSS客户端已关闭");
        }
    }

    /**
     * 增强：获取Bucket信息
     */
    public String getBucketInfo() {
        if (ossClient == null) {
            init();
        }

        try {
            boolean exists = ossClient.doesBucketExist(ossProperties.getBucketName());  // 使用配置类的属性
            return String.format("Bucket: %s, 状态: %s, Endpoint: %s",
                    ossProperties.getBucketName(), exists ? "存在" : "不存在", ossProperties.getEndpoint());  // 使用配置类的属性
        } catch (Exception e) {
            return String.format("获取Bucket信息失败: %s", e.getMessage());
        }
    }
}