# 直播辩论系统 - Java 后端服务

> **版本**: 1.0.0  
> **技术栈**: Spring Boot 3.2.0 + Java 17 + WebSocket  
> **数据存储**: Mock 数据（内存存储）

---

## 📋 项目概述

这是直播辩论系统的 Java 后端实现，使用 Spring Boot 框架，完全兼容前端项目和网关项目的接口规范。

### 架构说明

```
前端 (uni-app 小程序/H5)
    ↓ HTTP + WebSocket
网关 (Node.js Express, 端口 8080)
    ↓ 代理转发
后端 (Java Spring Boot, 端口 8000) ← 本项目
    ├── REST API (投票、直播流、评委、流程等)
    ├── WebSocket (实时推送)
    └── Mock 数据存储 (内存)
```

---

## 🚀 快速开始

### 前置要求

- **Java 17** 或更高版本
- **Maven 3.6+**
- **端口 8000** 可用

### 1. 编译项目

```bash
mvn clean compile
```

### 2. 启动服务

```bash
mvn spring-boot:run
```

或者打包后运行：

```bash
mvn clean package
java -jar target/live-backend-1.0.0.jar
```

### 3. 验证服务

访问以下地址验证服务是否正常：

- **API 测试**: `http://localhost:8000/api/v1/streams`
- **Dashboard**: `http://localhost:8000/api/admin/dashboard?stream_id=stream-001`
- **WebSocket**: `ws://localhost:8000/ws`

---

## 📡 API 接口

### 核心接口列表

#### 直播流管理
- `GET /api/v1/streams` - 获取直播流列表
- `POST /api/v1/admin/streams` - 创建直播流
- `PUT /api/admin/streams/{streamId}` - 更新直播流
- `DELETE /api/admin/streams/{streamId}` - 删除直播流
- `POST /api/admin/streams/{streamId}/toggle` - 启用/禁用直播流

#### 投票系统
- `GET /api/v1/votes?stream_id=xxx` - 获取票数统计
- `POST /api/v1/user-vote` - 用户投票 ⭐
- `POST /api/v1/admin/live/update-votes` - 后台更新票数
- `POST /api/v1/admin/live/reset-votes` - 重置票数

#### 评委管理
- `GET /api/admin/judges?stream_id=xxx` - 获取评委配置
- `POST /api/admin/judges` - 保存评委配置 ⭐

#### 辩论流程
- `GET /api/admin/debate-flow?stream_id=xxx` - 获取流程配置
- `POST /api/admin/debate-flow` - 保存流程配置 ⭐
- `POST /api/admin/debate-flow/control` - 流程控制 ⭐

#### 直播控制
- `POST /api/v1/admin/live/start` - 开始直播
- `POST /api/v1/admin/live/stop` - 停止直播
- `GET /api/admin/live/status?stream_id=xxx` - 获取直播状态

#### 辩论主题
- `GET /api/v1/debate-topic?stream_id=xxx` - 获取辩论主题

#### AI 内容
- `GET /api/v1/ai-content?stream_id=xxx` - 获取 AI 内容列表
- `POST /api/v1/ai-content/{contentId}/like` - 点赞
- `POST /api/v1/ai-content/{contentId}/comment` - 评论

完整 API 文档请参考前端项目中的 `BACKEND_API_SPEC.md`。

---

## 🔄 WebSocket 实时推送

### 连接地址
```
ws://localhost:8000/ws
```

### 推送事件类型

1. **votes-updated** - 票数更新
2. **judges-updated** - 评委信息更新
3. **debate-flow-updated** - 辩论流程更新（每秒推送）
4. **live-status-updated** - 直播状态更新
5. **ai-content-new** - 新 AI 内容

### 事件格式示例

```json
{
  "type": "votes-updated",
  "data": {
    "streamId": "stream-001",
    "leftVotes": 600,
    "rightVotes": 400,
    "totalVotes": 1000,
    "leftPercentage": 60,
    "rightPercentage": 40,
    "timestamp": "2025-05-06T10:00:00.000Z"
  },
  "timestamp": 1714992000000
}
```

---

## 🛢️ Mock 数据

### 初始数据

项目启动时会自动初始化以下 Mock 数据：

#### 直播流
- `stream-001`: 直播间1 (已启用)
- `stream-002`: 直播间2 (未启用)

#### 投票数据
- `stream-001`: 正方 600 票，反方 400 票

#### 评委
- 张教授 (主评委): 60% vs 40%
- 李老师 (嘉宾评委): 50% vs 50%
- 王专家 (嘉宾评委): 40% vs 60%

#### 辩论主题
- "如果有一个能一键消除痛苦的按钮，你会按吗？"

#### 辩论流程
1. 正方发言 (180秒)
2. 反方质问 (120秒)
3. 正方回应 (120秒)
4. 反方陈述 (180秒)
5. 自由质辩 (240秒)
6. 总结陈词 (120秒)

### 数据特点

- ✅ 所有数据存储在内存中
- ✅ 服务器重启后数据重置为初始值
- ✅ 实时更新，无需数据库
- ✅ 支持多直播流独立数据

---

## 🔧 配置说明

### 端口配置

在 `application.yml` 中修改：

```yaml
server:
  port: 8000  # 修改为你需要的端口
```

### CORS 配置

默认允许所有来源的跨域请求，与网关配置保持一致。如需修改，编辑 `CorsConfig.java`。

### WebSocket 配置

WebSocket 路径为 `/ws`，支持所有来源连接。如需修改，编辑 `WebSocketConfig.java`。

---

## 📂 项目结构

```
live-backend-java/
├── src/main/java/com/debate/
│   ├── LiveBackendApplication.java    # 主启动类
│   ├── common/
│   │   └── ApiResponse.java           # 统一响应格式
│   ├── config/
│   │   ├── CorsConfig.java            # CORS 配置
│   │   └── WebSocketConfig.java       # WebSocket 配置
│   ├── controller/                    # 控制器层
│   │   ├── StreamController.java      # 直播流管理
│   │   ├── VoteController.java        # 投票系统
│   │   ├── JudgeController.java       # 评委管理
│   │   ├── DebateFlowController.java  # 辩论流程
│   │   ├── LiveController.java        # 直播控制
│   │   ├── DebateTopicController.java # 辩论主题
│   │   ├── AiContentController.java   # AI 内容
│   │   └── UserController.java        # 用户管理
│   ├── model/                         # 数据模型
│   │   ├── Stream.java
│   │   ├── VoteData.java
│   │   ├── Judge.java
│   │   ├── DebateFlow.java
│   │   ├── DebateTopic.java
│   │   └── AiContent.java
│   ├── service/
│   │   └── DebateTimerService.java    # 辩论计时服务
│   ├── store/
│   │   └── MockDataStore.java         # Mock 数据存储
│   └── websocket/
│       └── DebateWebSocketHandler.java # WebSocket 处理器
├── src/main/resources/
│   └── application.yml                # 应用配置
├── pom.xml                            # Maven 配置
└── README.md                          # 本文档
```

---

## 🔑 关键特性

### 1. 完全兼容前端接口

所有接口路径、请求/响应格式、数据结构都与前端项目完全一致。

### 2. 实时 WebSocket 推送

支持票数、评委、流程、直播状态等实时推送，确保前端数据同步。

### 3. 辩论流程计时器

自动管理辩论流程计时，每秒推送剩余时间，时间到达自动切换环节。

### 4. 投票约束验证

- `leftVotes + rightVotes === 100`
- 自动计算百分比
- 记录投票历史

### 5. CORS 跨域支持

完全兼容网关的 CORS 配置，支持所有来源的跨域请求。

---

## 🧪 测试命令

### 获取直播流列表
```bash
curl http://localhost:8000/api/v1/streams
```

### 用户投票
```bash
curl -X POST http://localhost:8000/api/v1/user-vote \
  -H "Content-Type: application/json" \
  -d '{
    "request": {
      "leftVotes": 60,
      "rightVotes": 40,
      "streamId": "stream-001"
    }
  }'
```

### 获取票数
```bash
curl "http://localhost:8000/api/v1/votes?stream_id=stream-001"
```

### 获取评委
```bash
curl "http://localhost:8000/api/admin/judges?stream_id=stream-001"
```

### 保存评委
```bash
curl -X POST http://localhost:8000/api/admin/judges \
  -H "Content-Type: application/json" \
  -d '{
    "streamId": "stream-001",
    "judges": [
      {
        "id": "judge-1",
        "name": "张教授",
        "role": "主评委",
        "avatar": "https://via.placeholder.com/100",
        "leftVotes": 60,
        "rightVotes": 40
      }
    ]
  }'
```

---

## 🔄 与网关集成

### 网关配置

确保网关 (`live-gateway-main/gateway.js`) 配置正确：

```javascript
// 网关会将 /api/* 请求代理到后端
const BACKEND_URL = 'http://localhost:8000';
```

### 完整架构

```
前端 (http://localhost:8080)
    ↓
网关 (http://localhost:8080)
    ├── /api/* → 后端 (http://localhost:8000)
    ├── /admin → 静态文件
    └── /ws → WebSocket (后端)
```

---

## 📝 开发说明

### 添加新接口

1. 在 `controller` 包中创建新的控制器
2. 使用 `@RestController` 注解
3. 返回 `ApiResponse<T>` 统一格式
4. 需要 WebSocket 推送时注入 `DebateWebSocketHandler`

### 修改 Mock 数据

编辑 `MockDataStore.java` 中的 `initializeData()` 方法。

### 添加新的 WebSocket 事件

在控制器中调用：
```java
wsHandler.broadcast("event-type", Map.of("key", "value"));
```

---

## ⚠️ 注意事项

1. **端口冲突**: 确保端口 8000 未被占用
2. **Java 版本**: 必须使用 Java 17 或更高版本
3. **内存数据**: 服务器重启后所有数据重置
4. **CORS**: 默认允许所有来源，生产环境需要限制
5. **WebSocket**: 确保网关正确转发 WebSocket 连接

---

## 🐛 常见问题

### 1. 编译失败

**错误**: `java: 无效的源发行版: 17`

**解决**: 确保安装了 Java 17 或更高版本
```bash
java -version
```

### 2. 端口被占用

**错误**: `Port 8000 is already in use`

**解决**: 修改 `application.yml` 中的端口号，或停止占用端口的进程

### 3. WebSocket 连接失败

**原因**: 网关未正确转发 WebSocket

**解决**: 检查网关配置，确保 `/ws` 路径正确代理到后端

### 4. 投票失败

**错误**: `leftVotes + rightVotes must equal 100`

**解决**: 确保前端发送的 `leftVotes + rightVotes === 100`

---

## 📄 许可证

MIT License

---

## 👤 作者

直播辩论系统开发团队

---

## 📞 联系方式

如有疑问，请参考前端项目中的 API 文档或查看源代码注释。
