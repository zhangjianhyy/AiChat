# 基于开源大模型的AI客服系统技术报告

## 一、项目简介

本项目为基于Spring Boot与Vue.js的AI智能客服系统，支持上下文对话、流式输出、缓存管理、历史记录、知识库、网络本地双模型、管理员权限等功能。系统采用前后端分离架构，后端集成DeepSeek API实现AI对话，使用数据库连接池，MySQL做缓存，对话缓存采用三级（缓存->知识库->AI），缓存清除策略采用LFU+会话缓存，线程池处理批量操作，前端以单页应用（SPA）形式提供用户交互。适用于企业客服自动化、知识问答等场景。

## 二、系统架构设计

### 1. 技术选型
- **后端框架**：Spring Boot 2.7.17
- **安全框架**：Spring Security
- **数据库**：MySQL 8.0 + JPA/Hibernate
- **AI服务**：DeepSeek API
- **前端**：Vue.js 2.6（CDN引入）+ Axios
- **构建工具**：Maven
- **缓存架构** MySQL模拟
- **缓存策略**：LFU + 会话缓存

### 2. 架构图
```mermaid
graph TD
  A[用户浏览器] -- HTTP/HTTPS --> B[Vue前端SPA]
  B -- RESTful API --> C[Spring Boot后端]
  C -- JPA --> D[MySQL数据库]
  C -- HTTP --> E[DeepSeek API]
  C -- 缓存/定时任务 --> F[本地缓存]
```

### 3. 目录结构
```
zhouzhaoran-thefinal/
├── backend/           # Spring Boot后端
│   └── src/main/java/studio/jiangnan/
├── frontend/          # 前端静态页面
│   ├── chat.html
│   └── auth.html
├── ollama/            # 本地AI模型（需自行下载模型）
├── build-and-run.bat  # 后端启动脚本
├── start-frontend-fixed.bat # 前端启动脚本
└── README.md
```

## 三、主要功能模块

### 1. AI对话服务
- 多级查询：优先缓存、再查知识库、最后调用AI
- DeepSeek API集成，支持上下文对话
- 会话管理与上下文构建

### 2. 缓存管理
- 会话级缓存，提升响应速度
- LFU淘汰策略，自动定时清理
- 支持重复缓存清理与空会话清理

### 3. 知识库管理
- 支持知识库导入、增删改查
- 问题自动匹配知识库答案

### 4. 会话与历史记录
- 多会话切换与新建
- 历史记录查询与展示
- 自动生成会话ID与标题

## 四、关键技术实现与创新点

1. **多级缓存与查询策略**：
   - 优先查会话缓存，未命中则查知识库，最后调用AI。
2. **LFU缓存淘汰**：
   - 结合访问频率与定时任务，自动清理低频缓存。
3. **会话上下文构建**：
   - 通过历史消息拼接上下文，提升AI回答准确性。
4. **接口安全**：
   - Spring Security保护API，支持跨域配置。
5. **Java 8新特性**：
   - 广泛使用Optional、Lambda、Stream、LocalDateTime等。

## 五、核心API接口示例

### 1. 发送消息
- **POST** `/api/chat/send`
- **请求体**：
```json
{
  "userId": 1,
  "message": "用户问题",
  "sessionId": "optional-session-id"
}
```
- **返回示例**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "answer": "AI回复内容",
    "sessionId": "xxx"
  }
}
```

### 2. 获取会话列表
- **GET** `/api/chat/sessions?userId=1`

### 3. 获取会话历史
- **GET** `/api/chat/session?userId=1&sessionId=xxx`

### 4. 创建新会话
- **POST** `/api/chat/new-session?userId=1`

### 5. 查询缓存状态
- **GET** `/api/chat/cache-status?sessionId=xxx`

## 六、数据库设计

### 1. `qa_cache`（问答缓存表）
| 字段名           | 类型         | 说明         |
|------------------|--------------|--------------|
| id               | BIGINT       | 主键         |
| question         | VARCHAR      | 问题内容     |
| answer           | TEXT         | 答案内容     |
| session_id       | VARCHAR      | 会话ID       |
| access_count     | INT          | 访问次数     |
| create_time      | DATETIME     | 创建时间     |
| update_time      | DATETIME     | 更新时间     |
| last_access_time | DATETIME     | 最后访问时间 |

### 2. `qa_history`（问答历史表）
| 字段名     | 类型     | 说明     |
|------------|----------|----------|
| id         | BIGINT   | 主键     |
| user_id    | BIGINT   | 用户ID   |
| session_id | VARCHAR  | 会话ID   |
| question   | VARCHAR  | 问题内容 |
| answer     | TEXT     | 答案内容 |
| ask_time   | DATETIME | 提问时间 |

### 3. `knowledge`（知识库表）
| 字段名     | 类型     | 说明     |
|------------|----------|----------|
| id         | BIGINT   | 主键     |
| question   | VARCHAR  | 问题内容 |
| answer     | TEXT     | 答案内容 |
| is_active  | BOOLEAN  | 是否激活 |
| create_time| DATETIME | 创建时间 |
| update_time| DATETIME | 更新时间 |

## 七、性能优化与安全性设计

- 多级缓存（会话缓存+知识库+AI）
- LFU与定时清理任务（30分钟/2小时/4小时等）
- 数据库连接池（HikariCP）、索引优化、分页查询
- Spring Security接口保护、CORS跨域配置

## 八、部署与运行说明

### 1. 环境依赖
- JDK 8+
- Maven
- MySQL 8.0
- Python（用于前端脚本）

### 2. 配置数据库
- 修改 `backend/src/main/resources/application.properties` 中MySQL相关配置

### 3. 启动后端
- 运行 `运行后端.bat`

### 4. 启动前端
- 运行 `运行前端.bat`
- 访问 [http://localhost:8888/chat.html]

### 5. 常见问题
- 环境依赖缺失
- 数据库连接失败：检查MySQL配置和服务状态
- 端口冲突：修改配置文件端口
- AI服务不可用：检查DeepSeek API配置

## 九、未来规划
- 替换为Redis缓存
- 更换为微服务架构
- 前端UI优化与移动端适配

## 十、作者与致谢

- 作者：1191220431/周兆然

- 指导与致谢：感谢小米公司及小米的所有导师，感谢跟小米牵线搭桥的学校方，还有所有开源组件与API服务提供方 

## 注：本地模型需下载运行ollama，在cmd使用使用ollama pull deepseek-r1下载模型后即可在对话框旁边切换为本地模型