package org.example.zkf.agent.zhengwuyun.config;

import io.milvus.client.MilvusServiceClient;
import io.milvus.param.ConnectParam;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.milvus.MilvusVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RAG 向量数据库配置
 */
@Configuration
public class RagConfig {

    @Value("${spring.ai.vectorstore.milvus.client.host:localhost}")
    private String milvusHost;

    @Value("${spring.ai.vectorstore.milvus.client.port:19530}")
    private Integer milvusPort;

    @Value("${spring.ai.vectorstore.milvus.collection-name:zhengwu_knowledge}")
    private String collectionName;

    /**
     * 创建 Milvus 客户端
     */
    @Bean
    public MilvusServiceClient milvusServiceClient() {
        ConnectParam connectParam = ConnectParam.newBuilder()
                .withHost(milvusHost)
                .withPort(milvusPort)
                .build();
        return new MilvusServiceClient(connectParam);
    }

    /**
     * 配置 Milvus 向量存储
     * 用于存储和检索政务知识文档的向量表示
     */
    @Bean
    public VectorStore getVectorStore(MilvusServiceClient milvusServiceClient, EmbeddingModel embeddingModel) {
        return MilvusVectorStore.builder(milvusServiceClient, embeddingModel)
                .collectionName(collectionName)
                .initializeSchema(true)  // 自动初始化集合结构
                .build();
    }
}
