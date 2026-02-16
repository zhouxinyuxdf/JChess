# 象棋打谱

象棋中国象棋打谱与学习 Web 应用，支持规则校验与多种学习模式。

## 功能概览

### 核心模式
- **打谱** – 录入与编辑棋谱：在棋盘上走子、管理变着与注释、云端保存/读取。支持居中标题「打谱：{棋谱名}」、布局开关（侧边栏、招法列表、信息面板）及「显示可走位置」提示。
- **记谱** – 只读学习模式：浏览已保存棋谱，使用「猜下一手」自测，支持从记谱自动播放。可从棋谱库打开，或打谱页点击「背谱」进入。
- **棋谱库** – 棋谱列表，支持搜索与分页，可打开为打谱或记谱并删除棋谱。响应式网格布局、可垂直滚动；从记谱空状态「前往棋谱库」后，默认以记谱模式打开所选棋谱。

### 规则与棋局
- **规则校验** – 仅允许合法着法；将军/将杀/困毙检测，棋盘提示与状态条（将军 / 红方·黑方获胜 / 和局）。显示可走位置时，吃子目标以圆圈标出。
- **变着与评论** – 多路变着、每步评论。
- **招法导航** – 快捷键（←/→、Home/End）、招法列表与评论/变着面板。

### AI 分析
- **Pikafish 引擎** – UCI 象棋引擎，用于局面分析。
- **多线 & 深度** – 多候选着法、可配置深度。
- **引擎面板** – 打谱页实时评估与推荐着法，可通过布局开关显示/隐藏。
- **分析缓存** – 可选按局面（如 FEN/深度）缓存引擎结果，加快重复局面分析。
- **人机对弈** – `POST /engine/play` 支持人机对弈（限时搜索）。

### 界面与体验
- **布局** – 三栏（棋盘、招法列表、评论/变着）；可折叠侧边栏、招法面板、信息面板。
- **主题与皮肤** – 深色/浅色/跟随系统；侧边栏可选棋盘与棋子皮肤。
- **音效** – 选子/落子、将军、将死、获胜等音效，可开关。状态条在进入将军/将死/和局时播放对应音效，并在对局结束后自动收起。
- **响应式** – 桌面、平板、手机；底部栏与抽屉、需要处可滚动。
- **快捷键** – 方向键、Home/End；应用内可查看说明。

### 后端与数据
- **认证** – 注册、登录、JWT；路由保护与个人资料。
- **棋谱 API** – 列表（分页）、搜索（关键词）、获取/创建/更新/删除、校验（不落库）。
- **标签与收藏** – 提供标签与收藏 API（棋谱库界面当前仅用关键词搜索）。
- **数据库** – MySQL，`users`（username/email 唯一索引）、`games`（如 user_id+updated_at、is_public+created_at）等索引；可选迁移脚本供已有库使用。

## 技术栈

### 前端
- Vue 3.4.x、Element Plus 2.5.x、Pinia、Vite 5.x、TypeScript

### 后端
- Java 21 LTS、Spring Boot 2.7.18、MyBatis 3.5.x、Druid 1.2.20、JWT

### 数据库与缓存
- MySQL 9.5.0（含用户与棋谱表索引）
- Redis 7
- Elasticsearch 9.x（可选，用于高级搜索）

### 象棋引擎
- Pikafish（象棋 UCI 引擎）

## 项目结构

```
jc/
├── frontend/
│   ├── src/
│   │   ├── components/       # ChessBoard、MoveList、EnginePanel、布局（AppDrawer、MobileBottomBar）等
│   │   ├── views/            # NotationPage、StudyPage、LibraryPage、Login、Register
│   │   ├── stores/           # Pinia（auth、game、library、layout、settings、theme、skin）
│   │   ├── router/           # 路由：/、/study、/library、/login、/register
│   │   ├── utils/            # moveTree、xiangqiRules、sounds 等
│   │   ├── types/            # TypeScript 类型
│   │   └── api/              # API 客户端
│   ├── package.json
│   └── vite.config.ts
├── backend/
│   ├── src/main/java/com/jc/xiangqi/
│   │   ├── controller/       # Auth、Game、Engine、Tag、Favorite、Health
│   │   ├── service/          # 业务逻辑
│   │   ├── mapper/           # MyBatis Mapper
│   │   ├── entity/           # User、Game、Tag 等实体
│   │   ├── dto/              # DTO 与校验
│   │   ├── config/           # 安全、CORS 等配置
│   │   └── engine/           # Pikafish UCI 集成、分析缓存
│   ├── src/main/resources/
│   │   ├── schema.sql        # 数据库结构（users、games、tags、game_tags、favorites、analysis_cache）
│   │   ├── db/migration/     # 如 add_indexes.sql、fix_json_depth_limit.sql
│   │   └── mapper/           # MyBatis XML
│   └── pom.xml
├── docs/                     # 设计与实现说明
└── assets/                   # 如 Pikafish 引擎资源
```

## 快速开始

### 环境要求
- Java 21 LTS、Node.js 18+、MySQL 9.5.0、Redis 7、Maven 3.6+

### 后端

1. 创建数据库并执行 schema：
```bash
mysql -u root -p xiangqi < backend/src/main/resources/schema.sql
```

2. （可选）若为已有数据库，可执行索引迁移以提升性能：
```bash
mysql -u root -p xiangqi < backend/src/main/resources/db/migration/add_indexes.sql
```

3. 配置 `application.properties`（数据源、JWT、Redis、引擎路径）。

4. 启动后端：
```bash
cd backend && mvn spring-boot:run
```

### 前端

1. 安装并启动：
```bash
cd frontend && npm install && npm run dev
```

2. 浏览器打开 http://localhost:5173（登录/注册后可使用打谱 / 记谱 / 棋谱库）。

### Pikafish 引擎

1. 部署引擎（如 `assets/pikafish-engine`，执行 `setup.sh`）。
2. 在 `application.properties` 中设置 `engine.pikafish.path`。

## API 概览

| 分类 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 认证 | POST | `/api/auth/register` | 注册 |
| 认证 | POST | `/api/auth/login` | 登录 |
| 认证 | GET | `/api/auth/profile` | 当前用户 |
| 棋谱 | GET | `/api/games` | 列表（分页） |
| 棋谱 | GET | `/api/games/search` | 按关键词（及可选 tagId）搜索 |
| 棋谱 | GET | `/api/games/{id}` | 获取单条 |
| 棋谱 | POST | `/api/games` | 创建 |
| 棋谱 | PUT | `/api/games/{id}` | 更新 |
| 棋谱 | DELETE | `/api/games/{id}` | 删除 |
| 棋谱 | POST | `/api/games/validate` | 校验棋谱数据（不保存） |
| 引擎 | GET | `/api/engine/status` | 引擎是否可用 |
| 引擎 | POST | `/api/engine/analyze` | 分析局面（FEN、depth、multiPv 等） |
| 引擎 | POST | `/api/engine/stop` | 停止分析 |
| 引擎 | POST | `/api/engine/play` | 获取引擎着法（人机对弈） |
| 标签 | GET/POST/PUT/DELETE | `/api/tags` | 用户标签 |
| 收藏 | GET | `/api/favorites` | 收藏列表 |
| 收藏 | POST/DELETE | `/api/favorites/{gameId}` | 添加/取消收藏 |

## 快捷键（打谱 / 记谱）

| 按键 | 功能 |
|------|------|
| ← | 上一步 |
| → | 下一步 |
| Home | 回到初始局面 |
| End | 到最终局面 |

## 文档

- 更多设计与实现说明见 `docs/` 目录（如规则校验、集成说明、快速参考）。

## 许可证

MIT License
