package com.backend.controller;

import com.backend.common.BaseResponse;
import com.backend.common.ErrorCode;
import com.backend.common.ResultUtils;
import com.backend.exceptions.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传 Controller
 */
@RestController
@RequestMapping("/api/file")
@Slf4j
public class FileController {

    /**
     * 文件上传
     */
    @PostMapping("/upload")
    public BaseResponse<Map<String, String>> uploadFile(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件不能为空");
        }

        // 获取原始文件名
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件名不能为空");
        }

        // 验证文件类型（只允许 Excel 文件）
        String fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
        if (!fileExtension.equalsIgnoreCase(".xlsx") && !fileExtension.equalsIgnoreCase(".xls")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "只支持 Excel 文件格式（.xlsx 或 .xls）");
        }

        // 验证文件大小（限制为 10MB）
        long maxSize = 10 * 1024 * 1024; // 10MB
        if (file.getSize() > maxSize) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件大小不能超过 10MB");
        }

        try {
            // 生成唯一文件名
            String fileName = UUID.randomUUID().toString() + fileExtension;
            
            // 创建上传目录
            String uploadDir = System.getProperty("user.dir") + "/uploads/";
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 保存文件
            String filePath = uploadDir + fileName;
            file.transferTo(new File(filePath));

            log.info("文件上传成功: {}, 原始文件名: {}", filePath, originalFilename);

            // 返回文件信息
            Map<String, String> result = new HashMap<>();
            result.put("fileName", fileName);
            result.put("originalName", originalFilename);
            result.put("filePath", filePath);
            result.put("fileSize", String.valueOf(file.getSize()));

            return ResultUtils.success(result);

        } catch (IOException e) {
            log.error("文件上传失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "文件上传失败: " + e.getMessage());
        }
    }
}
