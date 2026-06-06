package org.example.zkf.agent.zhengwuyun.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.aiengine.rag.RagKnowledgeService;
import org.example.zkf.agent.domain.ThreadPoolUtil;
import org.example.zkf.agent.zhengwuyun.dto.FileInfoVO;
import org.example.zkf.agent.zhengwuyun.model.FileInfo;
import org.example.zkf.agent.zhengwuyun.repository.FileInfoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文件上传服务 - 基于 Base64 编码存储
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileUploadService {

    private final FileInfoRepository fileInfoRepository;
    private final ThreadPoolUtil threadPoolUtil;
    private final RagKnowledgeService ragKnowledgeService;

    /**
     * 上传文件（Base64 编码存储到数据库）
     *
     * @param file       文件
     * @param uploaderId 上传者ID
     * @return 文件上传结果
     */
    @Transactional(rollbackFor = Exception.class)
    public FileUploadResult uploadFile(MultipartFile file, Long uploaderId) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 1. 验证文件
            if (file == null || file.isEmpty()) {
                throw new RuntimeException("文件不能为空");
            }

            // 2. 读取文件内容
            String originalFilename = file.getOriginalFilename();
            Long fileSize = file.getSize();
            String contentType = file.getContentType();
            byte[] fileContent = file.getBytes();

            // 3. Base64 编码
            String base64Data = Base64.getEncoder().encodeToString(fileContent);
            byte[] encodedData = base64Data.getBytes();

            // 4. 创建文件实体
            FileInfo fileInfo = new FileInfo();
            fileInfo.setFileName(originalFilename);
            fileInfo.setFileSize(fileSize);
            fileInfo.setEncodingType("base64");
            fileInfo.setEncodedData(encodedData);
            fileInfo.setUploaderId(uploaderId);

            // 5. 保存到数据库
            FileInfo savedFile = fileInfoRepository.save(fileInfo);

            // 收集日志信息
            logMap.put("filename", originalFilename);
            logMap.put("fileId", savedFile.getId());
            logMap.put("fileSize", fileSize);
            logMap.put("contentType", contentType);
            logMap.put("uploaderId", uploaderId);
            logMap.put("encodingType", "base64");

            // 6. 异步任务：将文件内容向量化并存入 Milvus（RAG）
            threadPoolUtil.execute(() -> {
                try {
                    processFileForRag(savedFile.getId(), originalFilename, fileContent, contentType);
                } catch (Exception e) {
                    log.error("[异步任务] 文件向量化失败: fileId={}, filename={}", savedFile.getId(), originalFilename, e);
                }
            });

            return new FileUploadResult(
                    savedFile.getId(),
                    originalFilename,
                    fileSize,
                    contentType
            );

        } catch (Exception e) {
            log.error("文件上传失败: uploaderId={}", uploaderId, e);
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        } finally {
            if (!logMap.isEmpty()) {
                log.info("文件上传完成: {}", logMap);
            }
        }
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
                    .orElseThrow(() -> new RuntimeException("文件不存在: " + fileId));

            // 从数据库删除
            fileInfoRepository.delete(fileInfo);

            // 收集日志信息
            logMap.put("fileId", fileId);
            logMap.put("filename", fileInfo.getFileName());

        } finally {
            if (!logMap.isEmpty()) {
                log.info("文件删除完成: {}", logMap);
            }
        }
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
            // 按上传时间降序排序
            Pageable pageable = PageRequest.of(page, size);

            Page<FileInfo> fileInfoPage;

            if (all) {
                // 查询所有文件（分页）
                fileInfoPage = fileInfoRepository.findAllByOrderByUploadTimeDesc(pageable);
            } else {
                // 查询当前用户上传的文件（分页）
                fileInfoPage = fileInfoRepository.findByUploaderIdOrderByUploadTimeDesc(uploaderId, pageable);
            }

            // 转换为 DTO（不包含文件内容）
            List<FileInfoVO> fileList = fileInfoPage.getContent().stream()
                    .map(fileInfo -> new FileInfoVO(
                            fileInfo.getId(),
                            fileInfo.getFileName(),
                            fileInfo.getFileSize(),
                            fileInfo.getUploadTime()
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
     * 下载文件（解码 Base64）
     *
     * @param fileId 文件ID
     * @return 文件字节数组
     */
    public byte[] downloadFile(Long fileId) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            FileInfo fileInfo = fileInfoRepository.findById(fileId)
                    .orElseThrow(() -> new RuntimeException("文件不存在: " + fileId));

            // 解码 Base64
            String base64String = new String(fileInfo.getEncodedData());
            byte[] decodedData = Base64.getDecoder().decode(base64String);

            logMap.put("fileId", fileId);
            logMap.put("filename", fileInfo.getFileName());
            logMap.put("decodedSize", decodedData.length);

            return decodedData;
        } finally {
            if (!logMap.isEmpty()) {
                log.info("文件下载完成: {}", logMap);
            }
        }
    }

    /**
     * 处理文件并添加到 RAG 知识库
     */
    private void processFileForRag(Long fileId, String filename, byte[] content, String contentType) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 只处理文本类文件
            if (!isTextFile(contentType)) {
                logMap.put("reason", "非文本文件，跳过向量化");
                return;
            }

            // 提取文本内容
            String textContent = extractTextContent(content, contentType);

            if (textContent == null || textContent.trim().isEmpty()) {
                logMap.put("reason", "文本内容为空");
                return;
            }

            // 构建元数据
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("source", "database_storage");
            metadata.put("filename", filename);
            metadata.put("fileId", fileId);
            metadata.put("contentType", contentType);
            metadata.put("uploadTime", System.currentTimeMillis());

            // 添加到向量数据库
            String documentId = "file_" + fileId;
            ragKnowledgeService.addKnowledge(documentId, textContent, metadata);

            // 收集日志信息
            logMap.put("filename", filename);
            logMap.put("fileId", fileId);
            logMap.put("documentId", documentId);
            logMap.put("contentType", contentType);
            logMap.put("contentLength", textContent.length());

        } catch (Exception e) {
            log.error("文件向量化失败: fileId={}, filename={}", fileId, filename, e);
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
                contentType.equals("application/pdf") ||
                contentType.equals("application/msword") ||  // .doc
                contentType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document");  // .docx
    }

    /**
     * 提取文本内容
     */
    private String extractTextContent(byte[] content, String contentType) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            String result;
            
            // Word 文档 (.docx)
            if (contentType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) {
                result = extractTextFromDocx(content);
            }
            // Word 文档 (.doc)
            else if (contentType.equals("application/msword")) {
                result = extractTextFromDoc(content);
            }
            // PDF 文档（暂时不支持，需要额外库）
            else if (contentType.equals("application/pdf")) {
                log.warn("PDF 文档暂不支持文本提取: contentType={}", contentType);
                return null;
            }
            // 简单文本文件直接转换
            else if (contentType.startsWith("text/") ||
                    contentType.equals("application/json") ||
                    contentType.equals("application/xml")) {
                result = new String(content, java.nio.charset.StandardCharsets.UTF_8);
            }
            // 其他类型尝试 UTF-8 解码
            else {
                result = new String(content, java.nio.charset.StandardCharsets.UTF_8);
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
     * 从 .docx 文件中提取文本
     */
    private String extractTextFromDocx(byte[] content) {
        try (java.io.ByteArrayInputStream bis = new java.io.ByteArrayInputStream(content);
             org.apache.poi.xwpf.usermodel.XWPFDocument document = new org.apache.poi.xwpf.usermodel.XWPFDocument(bis)) {
            
            StringBuilder text = new StringBuilder();
            document.getParagraphs().forEach(paragraph -> {
                String paraText = paragraph.getText();
                if (paraText != null && !paraText.isEmpty()) {
                    text.append(paraText).append("\n");
                }
            });
            
            return text.toString();
        } catch (Exception e) {
            log.error("提取 DOCX 文本失败", e);
            return null;
        }
    }

    /**
     * 从 .doc 文件中提取文本
     */
    private String extractTextFromDoc(byte[] content) {
        try (java.io.ByteArrayInputStream bis = new java.io.ByteArrayInputStream(content);
             org.apache.poi.hwpf.HWPFDocument document = new org.apache.poi.hwpf.HWPFDocument(bis)) {

            org.apache.poi.hwpf.extractor.WordExtractor extractor = new org.apache.poi.hwpf.extractor.WordExtractor(document);
            return extractor.getText();
        } catch (Exception e) {
            log.error("提取 DOC 文本失败", e);
            return null;
        }
    }

    /**
     * 文件上传结果
     */
    public record FileUploadResult(
            Long fileId,
            String fileName,
            Long fileSize,
            String contentType
    ) {}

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
}
