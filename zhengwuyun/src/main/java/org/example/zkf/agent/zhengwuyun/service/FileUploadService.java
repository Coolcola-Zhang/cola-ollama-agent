package org.example.zkf.agent.zhengwuyun.service;

import com.aliyun.oss.OSS;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.domain.ThreadPoolUtil;
import org.example.zkf.agent.zhengwuyun.config.OssConfig;
import org.example.zkf.agent.zhengwuyun.dto.FileInfoVO;
import org.example.zkf.agent.zhengwuyun.model.FileInfo;
import org.example.zkf.agent.zhengwuyun.repository.FileInfoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 文件上传服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileUploadService {

    private final OSS ossClient;
    private final OssConfig ossConfig;
    private final FileInfoRepository fileInfoRepository;
    private final ThreadPoolUtil threadPoolUtil;
    private final RagKnowledgeService ragKnowledgeService;

    /**
     * 上传文件到OSS（异步保存数据库）
     *
     * @param file       文件
     * @param uploaderId 上传者ID
     * @return 文件上传结果（不包含数据库ID）
     */
    public FileUploadResult uploadFile(MultipartFile file, Long uploaderId) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 1. 验证文件
            if (file == null || file.isEmpty()) {
                throw new RuntimeException("文件不能为空");
            }

            // 2. 生成文件key（按日期分类）
            String originalFilename = file.getOriginalFilename();
            String fileExtension = getFileExtension(originalFilename);
            String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String fileKey = datePath + "/" + UUID.randomUUID().toString().replace("-", "") + fileExtension;

            // 3. 上传到OSS
            ossClient.putObject(ossConfig.getBucketName(), fileKey, file.getInputStream());

            // 4. 构建访问URL
            String ossUrl = ossConfig.getDomain() + "/" + fileKey;

            // 5. 准备异步任务参数
            final String finalOriginalFilename = originalFilename;
            final Long finalFileSize = file.getSize();
            final String finalFileType = file.getContentType();
            final Long finalUploaderId = uploaderId;
            final byte[] fileContent = file.getBytes();
            
            // 异步任务1：保存文件信息到数据库
            threadPoolUtil.execute(() -> {
                try {
                    FileInfo fileInfo = new FileInfo();
                    fileInfo.setOssUrl(ossUrl);
                    fileInfo.setFileKey(fileKey);
                    fileInfo.setOriginalName(finalOriginalFilename);
                    fileInfo.setFileSize(finalFileSize);
                    fileInfo.setFileType(finalFileType);
                    fileInfo.setBucketName(ossConfig.getBucketName());
                    fileInfo.setUploaderId(finalUploaderId);

                    fileInfoRepository.save(fileInfo);
                } catch (Exception e) {
                    log.error("[异步任务1] 保存文件信息失败: {}", finalOriginalFilename, e);
                }
            });
            
            // 异步任务2：将文件内容向量化并存入 Milvus（RAG）
            threadPoolUtil.execute(() -> {
                try {
                    processFileForRag(fileKey, finalOriginalFilename, fileContent, finalFileType);
                } catch (Exception e) {
                    log.error("[异步任务2] 文件向量化失败: {}", finalOriginalFilename, e);
                }
            });
            
            // 收集日志信息
            logMap.put("filename", originalFilename);
            logMap.put("fileKey", fileKey);
            logMap.put("ossUrl", ossUrl);
            logMap.put("fileSize", finalFileSize);
            logMap.put("fileType", finalFileType);
            logMap.put("uploaderId", finalUploaderId);

        } catch (IOException e) {
            log.error("文件上传失败", e);
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        } finally {
            if (!logMap.isEmpty()) {
                log.info("文件上传完成: {}", logMap);
            }
        }
        
        // 立即返回，不等待数据库保存完成
        return new FileUploadResult(
                (String) logMap.get("ossUrl"),
                (String) logMap.get("fileKey"),
                (String) logMap.get("filename"),
                (Long) logMap.get("fileSize"),
                (String) logMap.get("fileType")
        );
    }

    /**
     * 删除文件
     *
     * @param fileId 文件ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteFile(Long fileId) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            FileInfo fileInfo = fileInfoRepository.findById(fileId)
                    .orElseThrow(() -> new RuntimeException("文件不存在"));
    
            // 从 OSS 删除
            ossClient.deleteObject(ossConfig.getBucketName(), fileInfo.getFileKey());
    
            // 从数据库删除
            fileInfoRepository.delete(fileInfo);
                
            // 收集日志信息
            logMap.put("fileId", fileId);
            logMap.put("filename", fileInfo.getOriginalName());
            logMap.put("fileKey", fileInfo.getFileKey());
    
        } finally {
            if (!logMap.isEmpty()) {
                log.info("文件删除完成: {}", logMap);
            }
        }
    }

    /**
     * 处理文件并添加到 RAG 知识库
     */
    private void processFileForRag(String fileKey, String filename, byte[] content, String contentType) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 只处理文本类文件
            if (!isTextFile(contentType)) {
                return;
            }

            // 提取文本内容
            String textContent = extractTextContent(content, contentType);
            
            if (textContent == null || textContent.trim().isEmpty()) {
                return;
            }

            // 构建元数据
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("source", "file_upload");
            metadata.put("filename", filename);
            metadata.put("fileKey", fileKey);
            metadata.put("contentType", contentType);
            metadata.put("uploadTime", System.currentTimeMillis());

            // 添加到向量数据库
            String documentId = "file_" + UUID.randomUUID().toString().replace("-", "");
            ragKnowledgeService.addKnowledge(documentId, textContent, metadata);
            
            // 收集日志信息
            logMap.put("filename", filename);
            logMap.put("fileKey", fileKey);
            logMap.put("documentId", documentId);
            logMap.put("contentType", contentType);
            logMap.put("contentLength", textContent.length());
            
        } catch (Exception e) {
            log.error("文件向量化失败: filename={}, fileKey={}", filename, fileKey, e);
            // 不抛出异常，避免影响主流程
        } finally {
            if (!logMap.isEmpty()) {
                log.info("文件向量化完成: {}", logMap);
            }
        }
    }

    /**
     * 判断是否为文本文件
     */
    private boolean isTextFile(String contentType) {
        if (contentType == null) {
            return false;
        }
        return contentType.startsWith("text/") || 
               contentType.equals("application/json") ||
               contentType.equals("application/xml") ||
               contentType.equals("application/pdf");  // PDF 需要额外处理
    }

    /**
     * 提取文本内容
     */
    private String extractTextContent(byte[] content, String contentType) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            String result;
            // 简单文本文件直接转换
            if (contentType.startsWith("text/") || 
                contentType.equals("application/json") ||
                contentType.equals("application/xml")) {
                result = new String(content, StandardCharsets.UTF_8);
            }
            // PDF 等复杂格式需要专门的解析库，这里暂时返回空
            else if (contentType.equals("application/pdf")) {
                logMap.put("contentType", contentType);
                logMap.put("reason", "PDF需要额外解析库支持");
                return null;
            }
            else {
                result = new String(content, StandardCharsets.UTF_8);
            }
            
            // 收集日志信息
            logMap.put("contentType", contentType);
            logMap.put("contentLength", content.length);
            logMap.put("resultLength", result != null ? result.length() : 0);
            
            return result;
            
        } catch (Exception e) {
            log.error("提取文本内容失败: contentType={}", contentType, e);
            return null;
        } finally {
            if (!logMap.isEmpty()) {
                log.debug("文本提取完成: {}", logMap);
            }
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }

    /**
     * 查询文件列表
     *
     * @param uploaderId 上传者ID
     * @param all        是否查询全部
     * @param page       页码
     * @param size       每页大小
     * @return 分页文件信息
     */
    public FilePageResult listFiles(Long uploaderId, Boolean all, Integer page, Integer size) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 按创建时间降序排序
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createTime"));

            Page<FileInfo> fileInfoPage;

            if (all) {
                // 查询所有文件（分页）
                fileInfoPage = fileInfoRepository.findAll(pageable);
            } else {
                // 查询当前用户上传的文件（分页）
                fileInfoPage = fileInfoRepository.findByUploaderId(uploaderId, pageable);
            }

            // 转换为 DTO
            List<FileInfoVO> fileList = fileInfoPage.getContent().stream()
                    .map(fileInfo -> new FileInfoVO(
                            fileInfo.getOssUrl(),
                            fileInfo.getOriginalName(),
                            fileInfo.getFileType()
                    ))
                    .collect(Collectors.toList());

            // 收集日志信息
            logMap.put("uploaderId", uploaderId);
            logMap.put("all", all);
            logMap.put("page", page);
            logMap.put("size", size);
            logMap.put("total", fileInfoPage.getTotalElements());

            return new FilePageResult(
                    fileList,
                    fileInfoPage.getTotalElements(),
                    fileInfoPage.getNumber(),
                    fileInfoPage.getSize(),
                    fileInfoPage.getTotalPages()
            );
        } finally {
            if (!logMap.isEmpty()) {
                log.info("查询文件列表完成: {}", logMap);
            }
        }
    }

    /**
     * 文件分页查询结果
     */
    public record FilePageResult(
            List<FileInfoVO> list,
            Long total,
            Integer page,
            Integer size,
            Integer totalPages
    ) {}

    /**
     * 文件上传结果（用于立即返回）
     */
    public record FileUploadResult(
            String ossUrl,
            String fileKey,
            String originalName,
            Long fileSize,
            String fileType
    ) {}
}
