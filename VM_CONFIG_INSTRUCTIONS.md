# 虚拟机服务配置说明

## 需要替换的 IP 地址

在 `application.properties` 文件中，你需要将以下占位符替换为你的虚拟机实际 IP 地址：

1. **Milvus 向量数据库**
   ```properties
   spring.ai.vectorstore.milvus.client.host=YOUR_VM_IP_ADDRESS
   ```

2. **Redis 缓存**
   ```properties
   spring.data.redis.host=YOUR_VM_IP_ADDRESS
   ```

3. **RocketMQ NameServer**
   ```properties
   rocketmq.name-server=YOUR_VM_IP_ADDRESS:9876
   ```

## 配置步骤

1. 获取虚拟机的 IP 地址（例如：192.168.1.100）
2. 打开 `zhengwuyun/src/main/resources/application.properties` 文件
3. 将所有 `YOUR_VM_IP_ADDRESS` 替换为实际的虚拟机 IP 地址
4. 保存文件并重启应用

## 服务端口说明

- **Milvus**: 19530 (gRPC), 9091 (HTTP)
- **Redis**: 6379
- **RocketMQ NameServer**: 9876
- **RocketMQ Broker**: 10911 (默认)

## 防火墙设置

确保虚拟机上的防火墙允许以下端口访问：
```bash
# Milvus
sudo firewall-cmd --add-port=19530/tcp --permanent
sudo firewall-cmd --add-port=9091/tcp --permanent

# Redis
sudo firewall-cmd --add-port=6379/tcp --permanent

# RocketMQ
sudo firewall-cmd --add-port=9876/tcp --permanent
sudo firewall-cmd --add-port=10911/tcp --permanent
sudo firewall-cmd --reload
```

## 测试连接

启动应用后，可以通过以下方式测试连接：

1. **Redis 测试**：使用 `CacheAndMessageService` 进行缓存操作
2. **RocketMQ 测试**：发送和接收消息
3. **Milvus 测试**：通过 RAG 功能进行向量检索
