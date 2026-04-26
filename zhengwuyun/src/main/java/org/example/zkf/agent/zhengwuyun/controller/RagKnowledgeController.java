package org.example.zkf.agent.zhengwuyun.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.zhengwuyun.dto.ApiDataResponse;
import org.example.zkf.agent.zhengwuyun.dto.ApiResponse;
import org.example.zkf.agent.zhengwuyun.service.RagKnowledgeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * RAG 知识管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/rag")
@RequiredArgsConstructor
public class RagKnowledgeController {

    private final RagKnowledgeService ragKnowledgeService;

    /**
     * 检索相关知识（测试用）
     */
    @GetMapping("/search")
    public ResponseEntity<?> searchKnowledge(
            @RequestParam String query,
            @RequestParam(defaultValue = "3") int topK) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            List<String> results = ragKnowledgeService.retrieveKnowledge(query, topK);
            
            Map<String, Object> data = new HashMap<>();
            data.put("query", query);
            data.put("results", results);
            data.put("count", results.size());
            
            logMap.put("query", query);
            logMap.put("topK", topK);
            logMap.put("resultCount", results.size());
            
            return ResponseEntity.ok(ApiDataResponse.of("检索成功", data));
        } catch (Exception e) {
            log.error("知识检索失败: query={}", query, e);
            return ResponseEntity.badRequest().body(ApiResponse.error("检索失败: " + e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("知识检索完成: {}", logMap);
            }
        }
    }

    /**
     * 添加单条知识文档
     */
    @PostMapping("/knowledge")
    public ResponseEntity<?> addKnowledge(@RequestBody KnowledgeRequest request) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            ragKnowledgeService.addKnowledge(
                    request.documentId,
                    request.content,
                    request.metadata
            );
            
            logMap.put("documentId", request.documentId);
            logMap.put("contentLength", request.content != null ? request.content.length() : 0);
            
            return ResponseEntity.ok(ApiDataResponse.of("知识添加成功", null));
        } catch (Exception e) {
            log.error("添加知识失败: documentId={}", request.documentId, e);
            return ResponseEntity.badRequest().body(ApiResponse.error("添加失败: " + e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("知识添加完成: {}", logMap);
            }
        }
    }

    /**
     * 批量添加知识文档
     */
    @PostMapping("/knowledge/batch")
    public ResponseEntity<?> batchAddKnowledge(@RequestBody List<KnowledgeRequest> requests) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            List<RagKnowledgeService.KnowledgeDocument> documents = requests.stream()
                    .map(req -> new RagKnowledgeService.KnowledgeDocument(
                            req.documentId,
                            req.content,
                            req.metadata
                    ))
                    .toList();
            
            ragKnowledgeService.batchAddKnowledge(documents);
            
            Map<String, Object> data = new HashMap<>();
            data.put("count", requests.size());
            
            logMap.put("count", requests.size());
            
            return ResponseEntity.ok(ApiDataResponse.of("批量添加成功", data));
        } catch (Exception e) {
            log.error("批量添加知识失败: count={}", requests.size(), e);
            return ResponseEntity.badRequest().body(ApiResponse.error("批量添加失败: " + e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("批量添加知识完成: {}", logMap);
            }
        }
    }

    /**
     * 知识请求 DTO
     */
    public static class KnowledgeRequest {
        private String documentId;
        private String content;
        private Map<String, Object> metadata;

        // Getters & Setters
        public String getDocumentId() { return documentId; }
        public void setDocumentId(String documentId) { this.documentId = documentId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Map<String, Object> getMetadata() { return metadata; }
        public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
    }
}
