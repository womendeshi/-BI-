# BI 智能数据分析平台 - 后端

## 📝 项目简介

BI 智能数据分析平台是一个基于 Spring Boot 的智能数据可视化系统，集成 AI 能力，支持用户上传数据文件并通过 AI 自动生成图表和分析结论。同时提供社区功能，用户可以发布帖子、收藏、点赞等社交互动。

### 核心功能

- 🤖 **AI 智能分析**：上传 Excel 数据，AI 自动生成可视化图表和分析结论
- 📊 **图表管理**：支持图表的创建、编辑、删除、查询
- 📝 **社区功能**：帖子发布、编辑、删除、搜索（支持 ES 全文检索）
- 👍 **社交互动**：点赞、收藏帖子
- 👤 **用户系统**：注册、登录（JWT）、个人信息管理、头像上传
- 🔐 **权限控制**：基于角色的权限管理（用户/管理员）
- ⚡ **异步处理**：支持图表异步生成（线程池 + RabbitMQ）
- 🔍 **智能搜索**：Elasticsearch 全文检索

---

## 🏗️ 技术架构

### 后端技术栈

| 技术 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 3.5.8 | 基础框架 |
| JDK | 17 | Java 版本 |
| MySQL | 8.x | 关系型数据库 |
| MyBatis-Plus | 3.5.5 | ORM 框架 |
| Redis | - | 缓存、Session 存储 |
| Elasticsearch | - | 全文检索引擎 |
| RabbitMQ | - | 消息队列 |
| Redisson | 3.23.4 | 分布式锁、限流 |
| Knife4j | 4.5.0 | API 文档 |
| JWT | 0.12.3 | 用户认证 |
| 讯飞星火 | 1.3.0 | AI 大模型 |
| 阿里云 OSS | 3.17.4 | 文件存储 |
| EasyExcel | 3.3.2 | Excel 处理 |

### 项目结构

```
bi-backend
├── src/main/java/com/backend
│   ├── annotation          # 自定义注解（权限校验等）
│   ├── aop                 # AOP 切面（权限、日志）
│   ├── common              # 公共类（统一响应、错误码等）
│   ├── config              # 配置类（Redis、RabbitMQ、Knife4j 等）
│   ├── constant            # 常量定义
│   ├── context             # 上下文（用户信息）
│   ├── controller          # 控制器层
│   │   ├── ChartController     # 图表管理
│   │   ├── PostController      # 帖子管理
│   │   ├── PostFavourController # 帖子收藏
│   │   ├── PostThumbController  # 帖子点赞
│   │   ├── UserController      # 用户管理
│   │   └── FileController      # 文件上传
│   ├── exceptions          # 异常处理
│   ├── interceptor         # 拦截器（JWT 认证）
│   ├── manager             # 管理器（AI、限流等）
│   ├── mapper              # MyBatis Mapper
│   ├── model               # 数据模型
│   │   ├── dto            # 数据传输对象
│   │   ├── pojo           # 实体类
│   │   ├── vo             # 视图对象
│   │   └── enums          # 枚举类
│   ├── mq                  # RabbitMQ 消息队列
│   ├── service             # 业务逻辑层
│   │   └── impl           # 实现类
│   └── utils               # 工具类
├── src/main/resources
│   ├── mapper              # MyBatis XML 映射文件
│   ├── static              # 静态资源
│   └── application.yml     # 配置文件
└── Sql                     # 数据库脚本
```

---

## 🚀 快速开始

### 环境要求

- JDK 17+
- Maven 3.6+
- MySQL 8.0+
- Redis 5.0+
- RabbitMQ 3.x+
- Elasticsearch 8.x+

### 安装步骤

#### 1. 克隆项目

```bash
git clone <repository-url>
cd bi-backend
```

#### 2. 创建数据库

```bash
# 登录 MySQL
mysql -u root -p

# 创建数据库
CREATE DATABASE bi_backend CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

# 导入数据表
use bi_backend;
source Sql/create_table.sql;
```

#### 3. 配置文件

修改 `src/main/resources/application.yml`：

```yaml
# 数据库配置
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/bi_backend
    username: root
    password: your_password

# Redis 配置
  data:
    redis:
      host: 127.0.0.1
      port: 6379

# RabbitMQ 配置
  rabbitmq:
    host: 127.0.0.1
    port: 5672
    username: admin
    password: admin123

# 讯飞星火 AI 配置
xunfei:
  client:
    app-id: your_app_id
    api-key: your_api_key
    api-secret: your_api_secret

# 阿里云 OSS 配置
aliyun:
  oss:
    endpoint: oss-cn-hangzhou.aliyuncs.com
    access-key-id: your_access_key_id
    access-key-secret: your_access_key_secret
    bucket-name: your_bucket_name
```

#### 4. 启动服务

```bash
# 启动 Redis
redis-server

# 启动 RabbitMQ
rabbitmq-server

# 启动 Elasticsearch
./bin/elasticsearch

# 启动 Spring Boot 应用
mvn spring-boot:run
```

#### 5. 访问应用

- 应用地址：http://localhost:8080
- API 文档：http://localhost:8080/doc.html

---

## 📚 核心功能详解

### 1. AI 智能图表生成

#### 功能说明
用户上传 Excel 数据文件，系统调用讯飞星火 AI 大模型，自动生成 ECharts 可视化图表配置和分析结论。

#### 三种生成模式

**同步生成**
```http
POST /api/chart/gen
Content-Type: multipart/form-data

- file: Excel 文件
- goal: 分析目标
- name: 图表名称
- chartType: 图表类型
```
立即返回生成结果，适合小数据量。

**异步生成（线程池）**
```http
POST /api/chart/gen/async
```
提交任务后立即返回，后台线程池处理，适合中等数据量。

**异步生成（消息队列）**
```http
POST /api/chart/gen/asyncMessage
```
通过 RabbitMQ 消息队列处理，支持高并发和大数据量。

#### 技术亮点
- 使用 Redisson 实现分布式限流，防止 AI 接口被滥用
- RabbitMQ 削峰填谷，保证系统稳定性
- 异步任务状态管理（wait、running、succeed、failed）

---

### 2. 帖子社区系统

#### 核心功能

**帖子管理**
- 发布帖子（支持标题、内容、标签）
- 编辑、删除帖子
- 分页查询帖子列表
- **ES 全文检索**：快速搜索帖子

**社交互动**
- 点赞帖子（支持取消）
- 收藏帖子（支持取消）
- 查看我的收藏列表
- 查看其他用户的收藏列表

**智能搜索**
```http
POST /api/post/search/page/vo
{
  "searchText": "关键词",  // 全文搜索
  "tags": ["标签1"],      // 标签过滤
  "userId": 123,          // 按用户筛选
  "sortField": "thumbNum", // 排序字段
  "sortOrder": "desc"     // 排序方式
}
```

#### 技术实现
- **三表设计**：post、post_thumb、post_favour 实现点赞收藏
- **批量查询优化**：避免 N+1 查询问题
- **Elasticsearch**：支持中文分词和相关性排序
- **Map 优化**：使用 HashMap 缓存点赞收藏状态，O(1) 查询

---

### 3. 用户系统

#### 认证与授权
- **JWT Token**：无状态认证
- **拦截器**：统一处理 Token 验证
- **Token 黑名单**：退出登录时将 Token 加入黑名单（Redis）

#### 用户功能
```http
# 注册
POST /api/user/register

# 登录
POST /api/user/login

# 退出
POST /api/user/logout

# 获取当前用户信息
GET /api/user/get/login

# 更新个人信息
POST /api/user/update/my

# 上传头像
POST /api/file/upload
```

#### 权限控制
使用 `@AuthCheck` 注解进行权限校验：
```java
@AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
public BaseResponse<Boolean> deleteUser(@RequestBody DeleteRequest deleteRequest)
```

---

### 4. 文件上传

**阿里云 OSS 存储**
- 支持图片上传（头像、图表附件等）
- 自动生成唯一文件名
- 返回 OSS 访问链接

**更新头像时自动删除旧文件**
```java
// 先删除旧头像
if (oldAvatar != null) {
    aliyunOSSOperator.delete(oldAvatar);
}
// 上传新头像
String newAvatarUrl = aliyunOSSOperator.upload(file);
```

---

## 🔧 核心设计模式

### 1. 统一响应格式

```java
public class BaseResponse<T> {
    private int code;      // 状态码
    private T data;        // 数据
    private String message; // 消息
}
```

**成功响应**
```json
{
  "code": 0,
  "data": {...},
  "message": "ok"
}
```

**错误响应**
```json
{
  "code": 40000,
  "data": null,
  "message": "请求参数错误"
}
```

### 2. 全局异常处理

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public BaseResponse<?> businessExceptionHandler(BusinessException e) {
        return ResultUtils.error(e.getCode(), e.getMessage());
    }
}
```

### 3. AOP 权限校验

```java
@Aspect
public class AuthCheckAspect {
    @Around("@annotation(authCheck)")
    public Object doInterceptor(ProceedingJoinPoint joinPoint, AuthCheck authCheck) {
        // 权限校验逻辑
    }
}
```

---

## 📊 数据库设计

### 核心表结构

**用户表（user）**
```sql
CREATE TABLE user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    userAccount VARCHAR(256) NOT NULL COMMENT '账号',
    userPassword VARCHAR(512) NOT NULL COMMENT '密码',
    userName VARCHAR(256) COMMENT '用户昵称',
    userAvatar VARCHAR(1024) COMMENT '用户头像',
    userRole VARCHAR(256) DEFAULT 'user' COMMENT '用户角色',
    createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
    updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    isDelete TINYINT DEFAULT 0
);
```

**图表表（chart）**
```sql
CREATE TABLE chart (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    goal TEXT COMMENT '分析目标',
    name VARCHAR(128) COMMENT '图表名称',
    chartData TEXT COMMENT '图表数据',
    chartType VARCHAR(128) COMMENT '图表类型',
    genChart TEXT COMMENT '生成的图表配置',
    genResult TEXT COMMENT '生成的分析结论',
    status VARCHAR(128) DEFAULT 'wait' COMMENT '任务状态',
    execMessage TEXT COMMENT '执行信息',
    userId BIGINT COMMENT '创建用户ID',
    createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
    updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    isDelete TINYINT DEFAULT 0
);
```

**帖子表（post）**
```sql
CREATE TABLE post (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(512) COMMENT '标题',
    content TEXT COMMENT '内容',
    tags VARCHAR(1024) COMMENT '标签列表（JSON）',
    thumbNum INT DEFAULT 0 COMMENT '点赞数',
    favourNum INT DEFAULT 0 COMMENT '收藏数',
    userId BIGINT COMMENT '创建用户ID',
    createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
    updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    isDelete TINYINT DEFAULT 0
);
```

**帖子点赞表（post_thumb）**
```sql
CREATE TABLE post_thumb (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    postId BIGINT NOT NULL COMMENT '帖子ID',
    userId BIGINT NOT NULL COMMENT '用户ID',
    createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
    updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_post_user (postId, userId)
);
```

**帖子收藏表（post_favour）**
```sql
CREATE TABLE post_favour (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    postId BIGINT NOT NULL COMMENT '帖子ID',
    userId BIGINT NOT NULL COMMENT '用户ID',
    createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
    updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_post_user (postId, userId)
);
```

---

## 🌐 API 接口文档

### 访问 Knife4j 文档

启动项目后访问：http://localhost:8080/doc.html

### 主要接口列表

#### 用户相关
| 接口 | 方法 | 说明 |
|------|------|------|
| /api/user/register | POST | 用户注册 |
| /api/user/login | POST | 用户登录 |
| /api/user/logout | POST | 用户登出 |
| /api/user/get/login | GET | 获取当前登录用户 |
| /api/user/update/my | POST | 更新个人信息 |

#### 图表相关
| 接口 | 方法 | 说明 |
|------|------|------|
| /api/chart/add | POST | 创建图表 |
| /api/chart/gen | POST | AI 同步生成图表 |
| /api/chart/gen/async | POST | AI 异步生成（线程池） |
| /api/chart/gen/asyncMessage | POST | AI 异步生成（MQ） |
| /api/chart/my/list/page | POST | 我的图表列表 |
| /api/chart/delete | POST | 删除图表 |

#### 帖子相关
| 接口 | 方法 | 说明 |
|------|------|------|
| /api/post/add | POST | 发布帖子 |
| /api/post/list/page/vo | POST | 帖子列表（MySQL） |
| /api/post/search/page/vo | POST | 搜索帖子（ES） |
| /api/post/edit | POST | 编辑帖子 |
| /api/post/delete | POST | 删除帖子 |

#### 帖子互动
| 接口 | 方法 | 说明 |
|------|------|------|
| /postThumb/ | POST | 点赞/取消点赞 |
| /postFavour/ | POST | 收藏/取消收藏 |
| /postFavour/list/page | POST | 我的收藏列表 |
| /postFavour/list/page/user | POST | 用户收藏列表 |

#### 文件上传
| 接口 | 方法 | 说明 |
|------|------|------|
| /api/file/upload | POST | 上传文件到 OSS |

---

## ⚙️ 配置说明

### 必须配置项

1. **数据库配置**
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/bi_backend
    username: root
    password: your_password
```

2. **讯飞星火 AI**（必须申请）
```yaml
xunfei:
  client:
    app-id: your_app_id
    api-key: your_api_key
    api-secret: your_api_secret
```

3. **阿里云 OSS**（用于文件上传）
```yaml
aliyun:
  oss:
    endpoint: oss-cn-hangzhou.aliyuncs.com
    access-key-id: your_access_key_id
    access-key-secret: your_access_key_secret
    bucket-name: your_bucket_name
```

### 可选配置项

- Redis、RabbitMQ、Elasticsearch 默认本地连接
- 可根据实际部署环境修改

---

## 🎯 性能优化

### 1. 数据库优化
- MyBatis-Plus 批量查询
- 索引优化（userId、postId 等）
- 逻辑删除（软删除）

### 2. 缓存优化
- Redis 缓存用户信息
- Token 黑名单（Redis）

### 3. 查询优化
- **批量查询用户信息**：避免 N+1 问题
- **Map 缓存状态**：点赞/收藏状态 O(1) 查询

```java
// ❌ 低效：每个帖子都要遍历点赞列表
for (Post post : postList) {
    for (PostThumb thumb : thumbList) {
        if (thumb.getPostId().equals(post.getId())) {
            // ...
        }
    }
}

// ✅ 高效：使用 Map 缓存
Map<Long, Boolean> thumbMap = new HashMap<>();
thumbList.forEach(thumb -> thumbMap.put(thumb.getPostId(), true));
for (Post post : postList) {
    boolean hasThumb = thumbMap.getOrDefault(post.getId(), false);
}
```

### 4. 异步处理
- 线程池异步生成图表
- RabbitMQ 消息队列削峰填谷

---

## 🔒 安全设计

### 1. 认证与授权
- JWT Token 认证
- Token 黑名单机制
- 基于注解的权限控制

### 2. 参数校验
- 使用 `@Valid` 进行参数校验
- 自定义业务异常处理

### 3. 限流保护
- Redisson 分布式限流
- 防止 AI 接口被滥用

---

## 🐛 常见问题

### 1. 编译错误

**问题**：`cannot be referenced from a static context`

**解决**：MyBatis-Plus 的 `page()` 方法必须通过实例调用
```java
// ❌ 错误
PostService.page(...)  

// ✅ 正确
postService.page(...)  
```

### 2. 文件上传失败

**问题**：OSS 上传失败

**解决**：检查阿里云 OSS 配置是否正确，Bucket 权限是否开放

### 3. RabbitMQ 连接失败

**问题**：无法连接 RabbitMQ

**解决**：
1. 确保 RabbitMQ 已启动
2. 检查用户名密码是否正确
3. 确认虚拟主机是否存在

### 4. ES 搜索无结果

**问题**：Elasticsearch 搜索返回空

**解决**：
1. 确保 ES 索引已创建
2. 检查数据是否已同步到 ES
3. 验证搜索字段是否正确

---

## 📝 开发规范

### 代码风格
- 使用 Lombok 简化代码
- 遵循阿里巴巴 Java 开发规范
- 统一使用 RESTful API 设计

### 命名规范
- Controller：`xxxController`
- Service：`xxxService` / `xxxServiceImpl`
- DTO：`xxxRequest` / `xxxResponse` / `xxxVO`

### 注释规范
- 所有 public 方法必须添加注释
- 复杂逻辑必须添加说明
- 使用 Knife4j 注解生成 API 文档

---

## 🚧 TODO

- [ ] 增加数据导出功能
- [ ] 支持更多图表类型
- [ ] 优化 ES 中文分词
- [ ] 增加单元测试覆盖率
- [ ] Docker 容器化部署
- [ ] 前后端分离部署方案

---

## 📄 License

MIT License

---

## 👨‍💻 作者

如有问题，欢迎提 Issue 或 PR！