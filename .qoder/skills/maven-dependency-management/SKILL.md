---
name: maven-dependency-management
description: 管理 Maven 多模块项目的依赖配置，确保父 POM 统一管理依赖版本，子模块遵循最少引用原则从父 POM 继承依赖。domain 模块作为能力层存放所有公用工具类，其他模块通过依赖 domain 使用工具类。适用于 Maven 多模块项目、依赖管理、架构设计、DDD 分层架构等场景。
---

# Maven 依赖管理与架构设计规范

## 核心原则

### 1. 父 POM 统一管理依赖版本

**职责**：
- 在 `<dependencyManagement>` 中定义所有依赖的版本号
- 使用 BOM (Bill of Materials) 管理相关依赖族
- 子模块只需声明 groupId 和 artifactId，无需指定 version

**示例**：
```xml
<!-- 父 pom.xml -->
<dependencyManagement>
    <dependencies>
        <!-- Spring Boot BOM -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-dependencies</artifactId>
            <version>3.2.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
        
        <!-- 自定义依赖版本管理 -->
        <dependency>
            <groupId>org.apache.rocketmq</groupId>
            <artifactId>rocketmq-spring-boot-starter</artifactId>
            <version>2.2.3</version>
        </dependency>
        
        <dependency>
            <groupId>com.aliyun.oss</groupId>
            <artifactId>aliyun-sdk-oss</artifactId>
            <version>3.17.4</version>
        </dependency>
    </dependencies>
</dependencyManagement>
```

### 2. 子模块遵循最少引用原则

**规则**：
- 子模块只声明自己实际需要的依赖
- 不指定版本号（从父 POM 继承）
- 避免引入不必要的依赖
- 优先使用 scope 控制依赖范围

**示例**：
```xml
<!-- 子模块 pom.xml -->
<dependencies>
    <!-- 只引用自己需要的依赖，不指定 version -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    
    <!-- 使用 scope 控制范围 -->
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
        <scope>runtime</scope>
    </dependency>
    
    <!-- 测试依赖 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

### 3. Domain 模块作为能力层

**定位**：
- 存放所有项目共用的工具类、领域模型、枚举等
- 不包含业务逻辑，只提供通用能力
- 其他模块通过依赖 domain 使用工具类

**目录结构**：
```
domain/
├── src/main/java/org/example/domain/
│   ├── middleware/          # 中间件工具类
│   │   ├── RedisUtil.java
│   │   └── RocketMQUtil.java
│   ├── util/               # 通用工具类
│   │   ├── PasswordCryptoUtil.java
│   │   ├── SnowflakeIdGenerator.java
│   │   └── ThreadPoolUtil.java
│   ├── model/              # 领域模型
│   ├── enums/              # 枚举定义
│   └── exception/          # 异常定义
└── pom.xml
```

**Domain 模块特点**：
- 轻量级，只包含纯 Java 代码和少量依赖
- 被所有业务模块依赖
- 不包含 Spring Boot Starter 等重量级依赖
- 可以包含 Lombok 等编译期依赖

**示例**：
```xml
<!-- domain/pom.xml -->
<dependencies>
    <!-- 基础依赖 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter</artifactId>
    </dependency>
    
    <!-- 中间件依赖（供其他模块使用） -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-redis</artifactId>
    </dependency>
    
    <dependency>
        <groupId>org.apache.rocketmq</groupId>
        <artifactId>rocketmq-spring-boot-starter</artifactId>
    </dependency>
    
    <!-- Lombok -->
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>
</dependencies>
```

### 4. 业务模块依赖 Domain

**规则**：
- 所有业务模块必须依赖 domain 模块
- 通过 domain 模块使用工具类，避免重复实现
- 保持依赖关系清晰：业务模块 → domain

**示例**：
```xml
<!-- zhengwuyun/pom.xml -->
<dependencies>
    <!-- 依赖 domain 模块 -->
    <dependency>
        <groupId>org.example.zkf.agent</groupId>
        <artifactId>domain</artifactId>
        <version>0.0.1-SNAPSHOT</version>
    </dependency>
    
    <!-- 业务特定依赖 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
</dependencies>
```

## 使用方式

### 在代码中使用 Domain 工具类

```java
package org.example.zhengwuyun.service;

import org.example.domain.middleware.RedisUtil;
import org.example.domain.middleware.RocketMQUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    
    @Autowired
    private RedisUtil redisUtil;
    
    @Autowired
    private RocketMQUtil rocketMQUtil;
    
    public void createUser(User user) {
        // 使用 domain 提供的工具类
        redisUtil.set("user:" + user.getId(), user, 3600);
        rocketMQUtil.sendSync("user-topic", user);
    }
}
```

## 最佳实践

### 1. 依赖版本管理策略

```xml
<!-- 推荐：使用 properties 定义版本号 -->
<properties>
    <rocketmq.version>2.2.3</rocketmq.version>
    <aliyun-oss.version>3.17.4</aliyun-oss.version>
</properties>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.apache.rocketmq</groupId>
            <artifactId>rocketmq-spring-boot-starter</artifactId>
            <version>${rocketmq.version}</version>
        </dependency>
    </dependencies>
</dependencyManagement>
```

### 2. 依赖范围控制

| Scope | 说明 | 使用场景 |
|-------|------|----------|
| compile | 默认，所有阶段可用 | 大部分依赖 |
| runtime | 仅运行时可用 | 数据库驱动、日志实现 |
| provided | 编译时可用，运行时由容器提供 | Servlet API |
| test | 仅测试阶段可用 | 测试框架 |

### 3. 避免依赖冲突

```bash
# 查看依赖树
mvn dependency:tree

# 查找冲突
mvn dependency:analyze

# 排除冲突依赖
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
    <exclusions>
        <exclusion>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-tomcat</artifactId>
        </exclusion>
    </exclusions>
</dependency>
```

### 4. Domain 模块设计原则

**应该放入 domain 的内容**：
- ✅ 通用工具类（RedisUtil、RocketMQUtil 等）
- ✅ 领域模型和 DTO
- ✅ 枚举和常量定义
- ✅ 自定义异常类
- ✅ 加密解密工具
- ✅ ID 生成器
- ✅ 线程池工具

**不应该放入 domain 的内容**：
- ❌ 业务逻辑服务
- ❌ Controller 控制器
- ❌ Repository 数据访问层
- ❌ 特定业务的配置类
- ❌ 重量级框架依赖

## 常见问题

### Q1: 为什么子模块不能直接指定版本号？

**A**: 统一在父 POM 管理版本号可以：
- 确保所有模块使用相同版本的依赖
- 升级版本时只需修改一处
- 避免版本冲突和不一致

### Q2: Domain 模块可以依赖 Spring Boot 吗？

**A**: 可以，但应该是最小化的依赖：
- 使用 `spring-boot-starter` 而非 `spring-boot-starter-web`
- 避免引入 Web、JPA 等业务相关依赖
- 保持 domain 的轻量级和通用性

### Q3: 如何处理循环依赖？

**A**: 
- domain 不能依赖任何业务模块
- 业务模块只能单向依赖 domain
- 如果出现循环依赖，需要重新设计模块划分

### Q4: 如何添加新的工具类到 domain？

**A**:
1. 在 domain 模块创建工具类
2. 确保工具类是通用的、无状态或线程安全的
3. 添加必要的依赖到 domain/pom.xml
4. 其他模块通过依赖 domain 即可使用

### Q5: 不要在包里写描述的info.java文件

### Q6: DDD 分层架构开发原则

**核心原则**：严格遵循 DDD（领域驱动设计）分层架构，确保各层职责清晰、依赖关系单向。

#### 分层职责定义

**1. Controller 层（表现层）**
- **职责**：仅负责接收 HTTP 请求和返回响应
- **允许的操作**：
  - ✅ 简单的参数校验（非空、格式验证等）
  - ✅ 参数转换为 DTO/VO
  - ✅ 调用 Service 层方法
  - ✅ 封装响应结果
- **禁止的操作**：
  - ❌ 业务逻辑处理
  - ❌ 数据库操作
  - ❌ 直接调用 Repository/Mapper
  - ❌ 直接调用能力层工具类

**示例**：
```java
@RestController
@RequestMapping("/api/users")
public class UserController {
    
    @Autowired
    private UserService userService;
    
    @PostMapping("/register")
    public ApiResponse<UserVO> register(@Valid @RequestBody RegisterRequest request) {
        // 仅做简单参数校验（通过 @Valid 注解）
        // 调用 Service 层处理业务逻辑
        UserVO userVO = userService.register(request);
        return ApiResponse.success(userVO);
    }
}
```

**2. Service 层（业务逻辑层）**
- **职责**：处理核心业务逻辑和事务管理
- **允许的操作**：
  - ✅ 复杂的业务逻辑处理
  - ✅ 事务控制（@Transactional）
  - ✅ 调用 Repository/Mapper 进行数据访问
  - ✅ 调用能力层工具类（domain 模块）
  - ✅ 协调多个领域对象
  - ✅ 业务规则验证
- **禁止的操作**：
  - ❌ HTTP 相关操作（request/response）
  - ❌ 视图模型转换（应在 Controller 或专门的 Mapper 中）

**示例**：
```java
@Service
public class UserServiceImpl implements UserService {
    
    @Autowired
    private AdminUserRepository userRepository;
    
    @Autowired
    private RedisUtil redisUtil;  // 来自 domain 能力层
    
    @Autowired
    private PasswordCryptoUtil passwordCryptoUtil;  // 来自 domain 能力层
    
    @Override
    @Transactional
    public UserVO register(RegisterRequest request) {
        // 业务逻辑处理
        // 1. 检查用户是否存在
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException("用户名已存在");
        }
        
        // 2. 加密密码（使用 domain 能力层）
        String encryptedPassword = passwordCryptoUtil.encrypt(request.getPassword());
        
        // 3. 创建用户实体
        AdminUser user = new AdminUser();
        user.setUsername(request.getUsername());
        user.setPassword(encryptedPassword);
        user.setStatus(UserStatus.ACTIVE);
        
        // 4. 保存到数据库
        AdminUser savedUser = userRepository.save(user);
        
        // 5. 缓存用户信息（使用 domain 能力层）
        redisUtil.set("user:" + savedUser.getId(), savedUser, 3600);
        
        // 6. 转换为 VO 返回
        return convertToVO(savedUser);
    }
}
```

**3. Repository/Mapper 层（数据访问层）**
- **职责**：负责数据的持久化操作
- **允许的操作**：
  - ✅ CRUD 操作
  - ✅ 自定义查询方法
  - ✅ 数据映射
- **禁止的操作**：
  - ❌ 业务逻辑
  - ❌ 事务控制
  - ❌ 直接暴露给 Controller

**示例**：
```java
@Repository
public interface AdminUserRepository extends JpaRepository<AdminUser, UUID> {
    
    // 数据访问方法
    Optional<AdminUser> findByUsername(String username);
    boolean existsByUsername(String username);
    List<AdminUser> findByStatus(UserStatus status);
}
```

**4. Domain 能力层（基础设施层）**
- **职责**：提供通用工具和能力支持
- **包含内容**：
  - ✅ 中间件工具类（RedisUtil、RocketMQUtil）
  - ✅ 通用工具类（加密、ID生成、线程池）
  - ✅ 领域模型和枚举
  - ✅ 自定义异常
- **使用方式**：Service 层调用，Controller 层不直接调用

#### 调用链路规范

**正确的调用链**：
```
Client Request 
    → Controller（参数校验）
        → Service（业务逻辑）
            → Repository（数据访问）
            → Domain 能力层（工具支持）
                → Database / Middleware
```

**错误的调用链**：
```java
// ❌ 错误：Controller 直接调用 Repository
@Controller
public class UserController {
    @Autowired
    private AdminUserRepository userRepository;  // 禁止！
}

// ❌ 错误：Controller 直接调用能力层
@Controller
public class UserController {
    @Autowired
    private RedisUtil redisUtil;  // 禁止！
}

// ❌ 错误：Service 层缺失，Controller 处理业务逻辑
@Controller
public class UserController {
    @PostMapping("/register")
    public void register(@RequestBody User user) {
        // 大量业务逻辑代码... 禁止！
        userRepository.save(user);
        redisUtil.set(...);
    }
}
```

#### DDD 分层优势

1. **职责清晰**：每层只关注自己的职责，便于理解和维护
2. **可测试性**：Service 层可以独立于 Web 容器进行单元测试
3. **可复用性**：Service 可以被多个 Controller 或其他 Service 复用
4. **可扩展性**：新增功能只需在对应层扩展，不影响其他层
5. **依赖解耦**：上层依赖下层，下层不依赖上层，便于替换实现

#### 实践建议

1. **Controller 要薄**：控制在 10-20 行以内，只做参数接收和响应封装
2. **Service 要厚**：包含完整的业务逻辑，是系统的核心
3. **单一职责**：每个类只做一件事，避免上帝类
4. **依赖注入**：使用构造函数注入或 @Autowired 字段注入
5. **事务边界**：在 Service 层定义事务边界，不在 Controller 或 Repository 层

### Q7: 设计模式应用规范

**核心原则**：合理运用设计模式提升代码的可扩展性、可维护性和可读性，避免过度设计。

#### 常用设计模式及应用场景

**1. 策略模式（Strategy Pattern）**

**适用场景**：同一接口有多个实现，需要根据条件动态选择实现

**示例 - 不同文件类型的处理策略**：
```java
// 策略接口
public interface FileProcessor {
    boolean supports(String fileType);
    ProcessResult process(FileInfo file);
}

// PDF 处理策略
@Component
public class PdfFileProcessor implements FileProcessor {
    @Override
    public boolean supports(String fileType) {
        return "pdf".equalsIgnoreCase(fileType);
    }
    
    @Override
    public ProcessResult process(FileInfo file) {
        // PDF 处理逻辑
        return new ProcessResult();
    }
}

// Word 处理策略
@Component
public class WordFileProcessor implements FileProcessor {
    @Override
    public boolean supports(String fileType) {
        return Arrays.asList("doc", "docx").contains(fileType.toLowerCase());
    }
    
    @Override
    public ProcessResult process(FileInfo file) {
        // Word 处理逻辑
        return new ProcessResult();
    }
}

// 策略上下文（Service 层使用）
@Service
public class FileProcessingService {
    
    @Autowired
    private List<FileProcessor> processors;  // Spring 自动注入所有实现
    
    public ProcessResult processFile(FileInfo file) {
        // 根据文件类型选择合适的处理器
        return processors.stream()
            .filter(p -> p.supports(file.getFileType()))
            .findFirst()
            .orElseThrow(() -> new BusinessException("不支持的文件类型"))
            .process(file);
    }
}
```

**优势**：
- ✅ 新增文件类型只需添加新策略类，无需修改现有代码（开闭原则）
- ✅ 各策略独立，便于单元测试
- ❌ 避免使用大量的 if-else 或 switch-case

---

**2. 工厂模式（Factory Pattern）**

**适用场景**：对象的创建逻辑复杂，需要根据条件创建不同类型的对象

**示例 - Agent 工厂**：
```java
@Component
public class AgentFactory {
    
    private final Map<String, Agent> agentMap;
    
    @Autowired
    public AgentFactory(List<Agent> agents) {
        // Spring 注入所有 Agent 实现，按名称映射
        this.agentMap = agents.stream()
            .collect(Collectors.toMap(Agent::getType, agent -> agent));
    }
    
    public Agent createAgent(String agentType) {
        Agent agent = agentMap.get(agentType);
        if (agent == null) {
            throw new BusinessException("不支持的 Agent 类型: " + agentType);
        }
        return agent;
    }
}

// Service 层使用
@Service
public class AgentService {
    
    @Autowired
    private AgentFactory agentFactory;
    
    public AgentResponse executeAgent(String type, AgentRequest request) {
        Agent agent = agentFactory.createAgent(type);
        return agent.execute(request);
    }
}
```

**优势**：
- ✅ 将对象创建逻辑集中管理
- ✅ 客户端无需知道具体实现类
- ❌ 避免在业务代码中直接使用 `new` 创建复杂对象

---

**3. 模板方法模式（Template Method Pattern）**

**适用场景**：多个子类有相同的执行流程，但某些步骤实现不同

**示例 - Pipeline 处理流程**：
```java
// 抽象模板类
public abstract class BasePipeline {
    
    // 模板方法 - 定义固定流程（final 防止子类修改）
    public final PipelineResult execute(PipelineContext context) {
        // 1. 前置处理
        preProcess(context);
        
        // 2. 核心处理（由子类实现）
        ProcessResult result = doProcess(context);
        
        // 3. 后置处理
        postProcess(context, result);
        
        // 4. 结果封装
        return buildResult(result);
    }
    
    // 钩子方法 - 可选实现
    protected void preProcess(PipelineContext context) {
        // 默认空实现
    }
    
    // 抽象方法 - 必须由子类实现
    protected abstract ProcessResult doProcess(PipelineContext context);
    
    protected void postProcess(PipelineContext context, ProcessResult result) {
        // 默认空实现
    }
    
    private PipelineResult buildResult(ProcessResult result) {
        // 统一的结果封装逻辑
        return new PipelineResult(result);
    }
}

// 具体实现
@Component
public class RagPipeline extends BasePipeline {
    
    @Autowired
    private VectorStore vectorStore;
    
    @Override
    protected ProcessResult doProcess(PipelineContext context) {
        // RAG 特定的处理逻辑
        List<Document> docs = vectorStore.similaritySearch(context.getQuery());
        return new ProcessResult(docs);
    }
    
    @Override
    protected void preProcess(PipelineContext context) {
        // RAG 的前置处理：查询重写
        context.setQuery(rewriteQuery(context.getQuery()));
    }
}
```

**优势**：
- ✅ 流程标准化，避免重复代码
- ✅ 子类只需关注差异化逻辑
- ❌ 避免在每个子类中重复编写相同的流程控制代码

---

**4. 观察者模式（Observer Pattern）**

**适用场景**：一个事件需要触发多个独立的后续操作

**示例 - 用户注册后的多操作**：
```java
// 事件定义
public class UserRegisteredEvent {
    private final AdminUser user;
    private final LocalDateTime registerTime;
    
    public UserRegisteredEvent(AdminUser user) {
        this.user = user;
        this.registerTime = LocalDateTime.now();
    }
    
    public AdminUser getUser() { return user; }
    public LocalDateTime getRegisterTime() { return registerTime; }
}

// 事件发布者（Service 层）
@Service
public class UserServiceImpl implements UserService {
    
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    
    @Override
    @Transactional
    public UserVO register(RegisterRequest request) {
        // 1. 创建用户
        AdminUser user = createUser(request);
        AdminUser savedUser = userRepository.save(user);
        
        // 2. 发布事件（触发后续操作）
        eventPublisher.publishEvent(new UserRegisteredEvent(savedUser));
        
        return convertToVO(savedUser);
    }
}

// 观察者 1：发送欢迎邮件
@Component
public class WelcomeEmailListener {
    
    @EventListener
    public void handleUserRegistered(UserRegisteredEvent event) {
        // 异步发送欢迎邮件
        sendWelcomeEmail(event.getUser());
    }
}

// 观察者 2：初始化用户缓存
@Component
public class UserCacheListener {
    
    @Autowired
    private RedisUtil redisUtil;
    
    @EventListener
    public void handleUserRegistered(UserRegisteredEvent event) {
        // 缓存用户信息
        redisUtil.set("user:" + event.getUser().getId(), event.getUser(), 3600);
    }
}

// 观察者 3：记录注册日志
@Component
public class RegisterLogListener {
    
    @EventListener
    public void handleUserRegistered(UserRegisteredEvent event) {
        // 记录注册日志到数据库或日志系统
        log.info("用户注册: {}, 时间: {}", 
            event.getUser().getUsername(), 
            event.getRegisterTime());
    }
}
```

**优势**：
- ✅ 解耦事件发布者和订阅者
- ✅ 新增后续操作只需添加新的 Listener，无需修改主流程
- ✅ Spring 事件机制天然支持异步处理
- ❌ 避免在 Service 中硬编码多个后续操作调用

---

**5. 建造者模式（Builder Pattern）**

**适用场景**：对象构造复杂，有多个可选参数

**示例 - 复杂查询条件构建**：
```java
// 查询条件对象
@Data
public class UserQueryCondition {
    private String username;
    private UserStatus status;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer pageNum;
    private Integer pageSize;
    
    // 静态内部 Builder
    public static class Builder {
        private String username;
        private UserStatus status;
        private LocalDate startDate;
        private LocalDate endDate;
        private Integer pageNum = 1;      // 默认值
        private Integer pageSize = 10;    // 默认值
        
        public Builder username(String username) {
            this.username = username;
            return this;
        }
        
        public Builder status(UserStatus status) {
            this.status = status;
            return this;
        }
        
        public Builder dateRange(LocalDate start, LocalDate end) {
            this.startDate = start;
            this.endDate = end;
            return this;
        }
        
        public Builder pagination(Integer pageNum, Integer pageSize) {
            this.pageNum = pageNum;
            this.pageSize = pageSize;
            return this;
        }
        
        public UserQueryCondition build() {
            UserQueryCondition condition = new UserQueryCondition();
            condition.setUsername(this.username);
            condition.setStatus(this.status);
            condition.setStartDate(this.startDate);
            condition.setEndDate(this.endDate);
            condition.setPageNum(this.pageNum);
            condition.setPageSize(this.pageSize);
            return condition;
        }
    }
}

// 使用示例
UserQueryCondition condition = new UserQueryCondition.Builder()
    .username("张三")
    .status(UserStatus.ACTIVE)
    .dateRange(LocalDate.now().minusMonths(1), LocalDate.now())
    .pagination(1, 20)
    .build();
```

**优势**：
- ✅ 构造过程清晰可读
- ✅ 支持默认值和可选参数
- ✅ 不可变对象（build 后不能修改）
- ❌ 避免 telescoping constructor（多个重载构造函数）

---

**6. 单例模式（Singleton Pattern）**

**适用场景**：全局只需要一个实例的工具类或服务

**Spring 中的单例**：
```java
// Spring Bean 默认就是单例，无需额外实现
@Component
public class SnowflakeIdGenerator {
    // Spring 保证整个应用中只有一个实例
    private final long workerId;
    private final long datacenterId;
    
    public SnowflakeIdGenerator() {
        this.workerId = 1L;
        this.datacenterId = 1L;
    }
    
    public synchronized long nextId() {
        // 生成唯一 ID
        return generateId();
    }
}
```

**注意**：
- ✅ Spring 管理的 Bean 默认是单例，直接使用 `@Component` 或 `@Service`
- ✅ 确保单例类的线程安全性
- ❌ 不要手动实现单例模式（双重检查锁等），让 Spring 管理

---

#### 设计模式应用原则

**SOLID 原则**：

1. **单一职责原则（SRP）**
   - 一个类只负责一项职责
   - 示例：FileProcessor 只负责文件处理，不负责文件存储

2. **开闭原则（OCP）**
   - 对扩展开放，对修改关闭
   - 示例：新增文件类型通过新增策略类实现，不修改现有代码

3. **里氏替换原则（LSP）**
   - 子类可以替换父类出现在父类能够出现的任何地方
   - 示例：所有 FileProcessor 实现都可以互换使用

4. **接口隔离原则（ISP）**
   - 客户端不应该依赖它不需要的接口
   - 示例：将大接口拆分为小接口，避免实现不必要的方法

5. **依赖倒置原则（DIP）**
   - 高层模块不应该依赖低层模块，两者都应该依赖抽象
   - 示例：Service 依赖 Repository 接口，而非具体实现

---

#### 设计模式使用建议

**应该使用的场景**：
- ✅ 代码中出现大量 if-else 或 switch-case → 考虑策略模式
- ✅ 对象创建逻辑复杂且分散 → 考虑工厂模式
- ✅ 多个类有相同的执行流程 → 考虑模板方法模式
- ✅ 一个事件需要触发多个独立操作 → 考虑观察者模式
- ✅ 对象构造参数多且可选 → 考虑建造者模式

**不应该使用的场景**：
- ❌ 为了使用设计模式而使用（过度设计）
- ❌ 简单的 CRUD 操作强行套用模式
- ❌ 团队成员不熟悉该模式，导致理解困难
- ❌ 引入模式后代码复杂度显著增加

---

#### 代码可读性提升技巧

**1. 命名规范**
```java
// ❌ 不好的命名
public void process(List<Data> list) { ... }

// ✅ 好的命名
public void processActiveUsers(List<User> activeUsers) { ... }
```

**2. 方法长度控制**
- 单个方法不超过 50 行
- 超过则提取为私有方法

**3. 注释规范**
```java
/**
 * 用户注册服务
 * 
 * @param request 注册请求
 * @return 用户视图对象
 * @throws BusinessException 当用户名已存在时抛出
 */
@Override
@Transactional
public UserVO register(RegisterRequest request) {
    // 1. 校验用户名唯一性
    validateUsernameUnique(request.getUsername());
    
    // 2. 加密密码
    String encryptedPassword = passwordCryptoUtil.encrypt(request.getPassword());
    
    // 3. 创建并保存用户
    AdminUser user = buildUser(request, encryptedPassword);
    AdminUser savedUser = userRepository.save(user);
    
    // 4. 发布注册事件
    publishRegistrationEvent(savedUser);
    
    // 5. 返回结果
    return convertToVO(savedUser);
}
```

**4. 异常处理**
```java
// ❌ 不好的做法
try {
    // 业务逻辑
} catch (Exception e) {
    e.printStackTrace();  // 禁止！
}

// ✅ 好的做法
try {
    // 业务逻辑
} catch (DataAccessException e) {
    log.error("数据库操作失败: userId={}", userId, e);
    throw new BusinessException("用户数据保存失败", e);
}
```



## 检查清单

在添加新依赖或修改架构时，检查：

- [ ] 依赖版本是否在父 POM 的 `<dependencyManagement>` 中定义？
- [ ] 子模块是否只声明了必需的依赖？
- [ ] 子模块是否没有指定版本号？
- [ ] 通用工具类是否放在了 domain 模块？
- [ ] 业务模块是否正确依赖了 domain？
- [ ] 是否存在不必要的依赖？
- [ ] 依赖范围（scope）是否正确设置？
- [ ] 是否有依赖冲突需要解决？

## 代码修改后的验证流程

**重要原则**：每次更新完代码后，必须自动进行编译检查和测试检查，确保代码质量。

### 1. 编译检查

**执行命令**：
```bash
# 清理并编译整个项目（跳过测试）
mvn clean compile -DskipTests

# 或者编译特定模块
mvn clean compile -pl zhengwuyun -am -DskipTests
```

**检查要点**：
- ✅ 编译成功，无错误
- ✅ 无警告信息（或警告可接受）
- ✅ 所有依赖正确解析
- ✅ 导入语句正确

**常见问题**：
- 缺少依赖：检查 pom.xml 是否正确配置
- 导入错误：确认类路径和包名正确
- 版本冲突：运行 `mvn dependency:tree` 检查

### 2. 测试检查

**执行命令**：
```bash
# 运行所有测试
mvn test

# 运行特定模块的测试
mvn test -pl zhengwuyun

# 运行特定测试类
mvn test -Dtest=AdminUserServiceTest

# 运行特定测试方法
mvn test -Dtest=AdminUserServiceTest#testRegister
```

**检查要点**：
- ✅ 所有测试用例通过
- ✅ 测试覆盖率符合要求
- ✅ 无测试失败或错误
- ✅ 测试日志清晰可读

**测试策略**：
- 单元测试：Service 层、Util 工具类
- 集成测试：Repository 层、Controller 层
- 端到端测试：完整业务流程

### 3. 自动化验证流程

**推荐的工作流程**：
```bash
# 1. 修改代码后，先编译检查
mvn clean compile -DskipTests

# 2. 编译通过后，运行测试
mvn test

# 3. 测试通过后，打包验证
mvn clean package -DskipTests

# 4. （可选）安装到本地仓库
mvn clean install -DskipTests
```

**IDE 中的快捷操作**：
- IntelliJ IDEA：使用 Maven 面板的 "Lifecycle" → "compile" 和 "test"
- VS Code：使用 Maven for Java 扩展的运行配置
- Eclipse：右键项目 → Run As → Maven build

### 4. CI/CD 集成建议

**GitHub Actions 示例**：
```yaml
name: Build and Test
on: [push, pull_request]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - name: Set up JDK 17
        uses: actions/setup-java@v3
        with:
          java-version: '17'
      - name: Build with Maven
        run: mvn clean compile -DskipTests
      - name: Run tests
        run: mvn test
      - name: Package
        run: mvn package -DskipTests
```

### 5. 验证失败处理

**编译失败**：
1. 查看错误信息，定位问题行
2. 检查依赖是否正确配置
3. 检查导入语句和类路径
4. 清理缓存：`mvn clean`
5. 重新编译

**测试失败**：
1. 查看测试报告：`target/surefire-reports/`
2. 分析失败原因（逻辑错误、环境问题、数据问题）
3. 修复代码或测试用例
4. 重新运行测试
5. 确保所有测试通过后再提交代码

### 6. 最佳实践

- ✅ **每次提交前必须通过编译和测试**
- ✅ **使用 `-DskipTests` 仅在快速验证编译时使用**
- ✅ **正式提交前必须运行完整测试套件**
- ✅ **新增功能必须编写对应的单元测试**
- ✅ **修复 Bug 后必须运行相关测试用例**
- ✅ **定期运行 `mvn dependency:analyze` 检查未使用的依赖**
- ❌ **禁止提交编译失败的代码**
- ❌ **禁止提交测试失败的代码**
- ❌ **禁止跳过测试直接部署到生产环境**

## 参考示例

当前项目的架构：
```
cola-ollama-agent/          # 父项目
├── pom.xml                 # 父 POM，管理所有依赖版本
├── domain/                 # 能力层模块
│   ├── pom.xml
│   └── src/main/java/org/example/zkf/agent/domain/
│       ├── middleware/     # 中间件工具类
│       │   ├── RedisUtil.java
│       │   └── RocketMQUtil.java
│       ├── PasswordCryptoUtil.java
│       ├── SnowflakeIdGenerator.java
│       └── ThreadPoolUtil.java
└── zhengwuyun/             # 业务模块
    ├── pom.xml             # 依赖 domain
    └── src/main/java/
        ├── controller/
        ├── service/
        ├── repository/
        └── config/
```
