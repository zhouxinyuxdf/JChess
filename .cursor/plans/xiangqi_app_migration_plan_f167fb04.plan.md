---
name: Xiangqi App Migration Plan
overview: Migrate the existing Chinese Chess (Xiangqi) notation application from React + Node.js/Express/Prisma to Vue 3 + Spring Boot, with new Pikafish engine integration for AI analysis.
todos:
  - id: backend-setup
    content: Create Spring Boot project with MySQL, MyBatis, Druid, JWT auth
    status: completed
  - id: database-schema
    content: Design and create MySQL schema (users, games, tags, favorites, analysis_cache)
    status: completed
  - id: backend-apis
    content: "Implement REST APIs: auth, games CRUD, tags, favorites"
    status: completed
  - id: frontend-setup
    content: Create Vue 3 project with Element Plus, Pinia, Vue Router
    status: completed
  - id: port-utilities
    content: Port MoveTree, boardSetup, notation utilities to TypeScript
    status: completed
  - id: port-chessboard
    content: Port ChessBoard canvas component to Vue 3
    status: completed
  - id: port-components
    content: Port MoveList, CommentArea, BranchList, ControlBar components
    status: completed
  - id: implement-pages
    content: Create NotationPage, LibraryPage, LoginPage, RegisterPage views
    status: completed
  - id: apply-styling
    content: Apply dark theme and polished green styling from design mockups
    status: completed
  - id: pikafish-integration
    content: Integrate Pikafish engine with UCI protocol in backend
    status: completed
  - id: analysis-ui
    content: Create engine analysis panel in frontend
    status: completed
  - id: redis-caching
    content: Implement Redis caching for sessions and analysis results
    status: completed
isProject: false
---

# Xiangqi Application Migration Plan

## Current State Analysis

### Existing Architecture

- **Frontend**: React 18 + TypeScript + Vite (deployed on Vercel)
- **Backend**: Node.js + Express + Prisma ORM
- **Database**: MySQL 8.0 with 2 tables (users, games)
- **Auth**: JWT-based authentication

### Target Architecture

- **Frontend**: Vue 3.4.x + Element Plus 2.5.x + Vite 5.x
- **Backend**: Spring Boot 2.7.18 + MyBatis 3.5.x + Druid 1.2.20
- **Database**: MySQL 9.5.0, Redis 7 (caching), Elasticsearch 9.2.4 (search)
- **Runtime**: Java 21 LTS, Node.js 18+
- **New Feature**: Pikafish engine integration for AI analysis

---

## Project Structure

```
jc/
├── frontend/                    # Vue 3 frontend
│   ├── src/
│   │   ├── components/          # Vue components
│   │   ├── views/               # Page views
│   │   ├── stores/              # Pinia stores
│   │   ├── utils/               # Utility functions
│   │   ├── types/               # TypeScript types
│   │   └── api/                 # API service layer
│   ├── package.json
│   └── vite.config.ts
├── backend/                     # Spring Boot backend
│   ├── src/main/java/
│   │   └── com/jc/xiangqi
│   │       ├── controller/      # REST controllers
│   │       ├── service/         # Business logic
│   │       ├── mapper/          # MyBatis mappers
│   │       ├── entity/          # JPA entities
│   │       ├── dto/             # Data transfer objects
│   │       ├── config/          # Configuration classes
│   │       └── engine/          # Pikafish integration
│   └── pom.xml
├── docs/                        # Documentation
└── assets/                      # Reference assets (existing)
```

---

## Migration Phases

### Phase 1: Backend Foundation

**Database Schema** - Migrate and extend from existing schema:

```sql
-- Core tables (migrated)
users (id, username, email, password, created_at, updated_at)
games (id, user_id, title, red_player, black_player, event, 
       game_date, result, comment, game_data, is_public, created_at, updated_at)

-- New tables
tags (id, user_id, name, color, created_at)
game_tags (game_id, tag_id)
favorites (id, user_id, game_id, created_at)
analysis_cache (id, game_id, position_fen, analysis_data, depth, created_at)
```

**Spring Boot Setup**:

- Configure MySQL 9.5.0 with Druid connection pool
- Set up MyBatis with XML mappers
- Implement JWT authentication (reuse existing logic)
- Add Redis for session/cache management

**API Endpoints** (migrate from existing):

- `POST /api/auth/register` - User registration
- `POST /api/auth/login` - User login
- `GET /api/auth/profile` - Get user profile
- `GET /api/games` - List games (paginated)
- `GET /api/games/{id}` - Get single game
- `POST /api/games` - Create game
- `PUT /api/games/{id}` - Update game
- `DELETE /api/games/{id}` - Delete game

---

### Phase 2: Frontend Migration (Vue 3)

**Component Mapping** (React to Vue):


| React Component   | Vue Component     | Notes                            |
| ----------------- | ----------------- | -------------------------------- |
| `ChessBoard.tsx`  | `ChessBoard.vue`  | Canvas-based, port drawing logic |
| `MoveList.tsx`    | `MoveList.vue`    | Move tree display                |
| `CommentArea.tsx` | `CommentArea.vue` | Comments editor                  |
| `BranchList.tsx`  | `BranchList.vue`  | Variation branches               |
| `ControlBar.tsx`  | `ControlBar.vue`  | Navigation controls              |
| `Navigation.tsx`  | `AppHeader.vue`   | Top navigation                   |
| `Drawer.tsx`      | `AppDrawer.vue`   | Side drawer                      |


**Core Utilities** (direct port):

- [moveTree.ts](assets/xiangqi-notation/src/utils/moveTree.ts) - MoveTree class (port as-is)
- [boardSetup.ts](assets/xiangqi-notation/src/utils/boardSetup.ts) - Initial board setup
- [notation.ts](assets/xiangqi-notation/src/utils/notation.ts) - Chinese notation converter
- [types/index.ts](assets/xiangqi-notation/src/types/index.ts) - Type definitions

**State Management**: Use Pinia stores for:

- `useAuthStore` - Authentication state
- `useGameStore` - Current game state + MoveTree
- `useLibraryStore` - Game library

---

### Phase 3: UI Styling

Based on the GUI design assets:

**Color Palette** (from [style.png](assets/GUI/Style.png)):

- Primary background: Deep black/dark grey
- Accent: Polished green
- Secondary: Polished grey
- Chess board: Wood-like tan (#D4A574)

**Layout** (from [layout-large.png](assets/GUI/Layout-large.png)):

- Three-column layout: Board | Move List | Comment/Branch
- Top navigation bar with hamburger menu
- Responsive breakpoints for middle/small screens

**Element Plus Customization**:

- Dark theme with custom CSS variables
- Custom component styling to match design mockups

---

### Phase 4: Pikafish Engine Integration

**Backend Integration**:

- Spawn Pikafish process via ProcessBuilder
- Communicate via UCI protocol (stdin/stdout)
- Parse engine output (bestmove, info lines)
- Cache analysis results in Redis/MySQL

**Engine Service API**:

```java
// Key endpoints
POST /api/engine/analyze    - Request position analysis
GET  /api/engine/status     - Check engine status
POST /api/engine/stop       - Stop current analysis
```

**Frontend Integration**:

- Analysis panel showing engine evaluation
- Best move suggestions
- Evaluation bar visualization
- Multi-PV support for alternative lines

---

### Phase 5: Search and Advanced Features (Pending, Decide Later)

**Elasticsearch Integration**:

- Index game metadata for full-text search
- Search by player names, events, dates
- Position-based search (FEN indexing)

**Redis Caching**:

- Session management
- Engine analysis cache
- Frequently accessed games

---

## Architecture Diagram

```mermaid
graph TB
    subgraph frontend [Frontend - Vue 3]
        VueApp[Vue App]
        Pinia[Pinia Stores]
        Components[UI Components]
    end
    
    subgraph backend [Backend - Spring Boot]
        Controllers[REST Controllers]
        Services[Business Services]
        EngineService[Pikafish Service]
        MyBatis[MyBatis Mappers]
    end
    
    subgraph data [Data Layer]
        MySQL[(MySQL 9.5.0)]
        Redis[(Redis 7)]
        ES[(Elasticsearch)]
    end
    
    subgraph engine [Chess Engine]
        Pikafish[Pikafish UCI]
    end
    
    VueApp --> Controllers
    Controllers --> Services
    Services --> MyBatis
    Services --> EngineService
    MyBatis --> MySQL
    Services --> Redis
    Services --> ES
    EngineService --> Pikafish
```



---

## Key Files to Reference

**Existing Frontend Logic** (port to Vue):

- [ChessBoard.tsx](assets/xiangqi-notation/src/components/ChessBoard.tsx) - Canvas drawing (362 lines)
- [moveTree.ts](assets/xiangqi-notation/src/utils/moveTree.ts) - Move tree data structure (232 lines)
- [types/index.ts](assets/xiangqi-notation/src/types/index.ts) - Core type definitions

**Existing Backend Logic** (port to Spring Boot):

- [authController.ts](assets/xiangqi-notation/backend/src/controllers/authController.ts) - Auth logic
- [gameController.ts](assets/xiangqi-notation/backend/src/controllers/gameController.ts) - CRUD operations

**Engine Reference**:

- [pikafish-engine/README.md](assets/pikafish-engine/README.md) - Engine setup instructions

---

## Development Order

1. **Backend first**: Set up Spring Boot project, database, and basic CRUD APIs
2. **Frontend scaffold**: Create Vue 3 project with Element Plus
3. **Port core components**: ChessBoard, MoveTree utilities
4. **Implement pages**: Notation page, Library page, Auth pages
5. **Style application**: Apply dark theme from design mockups
6. **Engine integration**: Add Pikafish analysis feature
7. **Search**: Add Elasticsearch for game search (Pending, decide later)

