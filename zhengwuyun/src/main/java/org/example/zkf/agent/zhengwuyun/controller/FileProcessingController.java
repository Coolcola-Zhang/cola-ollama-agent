package org.example.zkf.agent.zhengwuyun.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.zhengwuyun.dto.ApiDataResponse;
import org.example.zkf.agent.zhengwuyun.dto.ApiResponse;
import org.example.zkf.agent.zhengwuyun.service.FileUploadService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 文件处理控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
public class FileProcessingController {

    private final FileUploadService fileUploadService;

    /**
     * 上传文件（Base64 编码存储到数据库）
     *
     * @param file       文件
     * @param uploaderId 上传者ID（可以从 Token 中获取）
     * @return 文件信息
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file,
                                        @RequestParam(value = "uploaderId", required = false) Long uploaderId) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 如果未传 uploaderId，使用默认值 0
            if (uploaderId == null) {
                uploaderId = 0L;
            }

            // 上传文件（Base64 编码存储）
            FileUploadService.FileUploadResult uploadResult = fileUploadService.uploadFile(file, uploaderId);

            // 构建响应数据
            Map<String, Object> data = new HashMap<>();
            data.put("fileId", uploadResult.fileId());
            data.put("fileName", uploadResult.fileName());
            data.put("fileSize", uploadResult.fileSize());
            data.put("contentType", uploadResult.contentType());
            data.put("storageType", "database_base64"); // 标记为数据库 Base64 存储

            logMap.put("filename", uploadResult.fileName());
            logMap.put("fileId", uploadResult.fileId());
            logMap.put("fileSize", uploadResult.fileSize());
            logMap.put("uploaderId", uploaderId);

            return ResponseEntity.ok(ApiDataResponse.of("文件上传成功", data));
        } catch (Exception e) {
            log.error("文件上传失败: filename={}", file.getOriginalFilename(), e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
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
     * @return 删除结果
     */
    @PostMapping("/delete/{fileId}")
    public ResponseEntity<?> deleteFile(@PathVariable Long fileId) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            fileUploadService.deleteFile(fileId);
            
            logMap.put("fileId", fileId);

            return ResponseEntity.ok(ApiResponse.success("文件删除成功"));
        } catch (Exception e) {
            log.error("文件删除失败: fileId={}", fileId, e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("文件删除完成: {}", logMap);
            }
        }
    }

    /**
     * 下载文件
     *
     * @param fileId 文件ID
     * @return 文件字节流
     */
    @GetMapping("/download/{fileId}")
    public ResponseEntity<byte[]> downloadFile(@PathVariable Long fileId) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            byte[] fileContent = fileUploadService.downloadFile(fileId);
            
            logMap.put("fileId", fileId);
            logMap.put("fileSize", fileContent.length);

            return ResponseEntity.ok()
                    .header("Content-Disposition", "attachment; filename=file_" + fileId)
                    .header("Content-Type", "application/octet-stream")
                    .body(fileContent);
        } catch (Exception e) {
            log.error("文件下载失败: fileId={}", fileId, e);
            return ResponseEntity.badRequest().build();
        } finally {
            if (!logMap.isEmpty()) {
                log.info("文件下载完成: {}", logMap);
            }
        }
    }

    /**
     * 查询文件列表
     * 默认查询当前用户上传的文件，all=true 时查询所有文件（分页）
     *
     * @param uploaderId 上传者ID
     * @param all        是否查询全部（true: 所有文件, false/null: 仅当前用户）
     * @param page       页码（从0开始）
     * @param size       每页大小
     * @return 文件列表
     */
    @PostMapping("/list")
    public ResponseEntity<?> listFiles(@RequestParam(value = "uploaderId", required = false) Long uploaderId,
                                       @RequestParam(value = "all", defaultValue = "false") Boolean all,
                                       @RequestParam(value = "page", defaultValue = "0") Integer page,
                                       @RequestParam(value = "size", defaultValue = "10") Integer size) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 如果未传 uploaderId，默认使用 0
            if (uploaderId == null) {
                uploaderId = 0L;
            }

            // 调用 Service 层查询文件列表
            FileUploadService.FilePageResult pageResult = fileUploadService.listFiles(uploaderId, all, page, size);

            // 构建分页响应
            Map<String, Object> data = new HashMap<>();
            data.put("list", pageResult.list());
            data.put("total", pageResult.total());
            data.put("page", pageResult.page());
            data.put("size", pageResult.size());
            data.put("totalPages", pageResult.totalPages());
            
            logMap.put("uploaderId", uploaderId);
            logMap.put("all", all);
            logMap.put("page", page);
            logMap.put("size", size);
            logMap.put("total", pageResult.total());

            return ResponseEntity.ok(ApiDataResponse.of("查询成功", data));
        } catch (Exception e) {
            log.error("查询文件列表失败: uploaderId={}, all={}", uploaderId, all, e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("查询文件列表完成: {}", logMap);
            }
        }
    }
}
