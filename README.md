# Chinese Chess Notation Assistant

A modern web application for recording and studying Chinese Chess (Xiangqi) games, with AI analysis powered by the Pikafish engine, rule validation, and study modes.

## Features

### Core Modes
- **打谱 (Notation)** – Record and edit games: make moves on the board, manage branches and comments, save/load from the cloud. Centered title “打谱：{game title}”, layout toggles (sidebar, move list, info panel), and “显示可走位置” (show legal move hints).
- **记谱 (Study)** – Read-only study mode: browse a saved game, use “猜下一手” (guess next move) to test yourself, auto-play from notation. Open from the library or via the “背谱” button on the notation page.
- **棋谱库 (Library)** – List your games with search and pagination, open in 打谱 or 记谱, delete games. Responsive grid with vertical scroll; from the study empty state, “前往棋谱库” opens games in 记谱 by default.

### Game & Rules
- **Rule validation** – Legal moves only; check/checkmate/stalemate detection with on-board indicators and status banners (将军 / 红方·黑方获胜 / 和局). Legal move hints show capture targets with a circle border.
- **Branches & comments** – Multiple variation branches and per-move comments.
- **Move navigation** – Keyboard shortcuts (←/→, Home/End), move list, and comment/branch panels.

### AI Analysis
- **Pikafish engine** – UCI Xiangqi engine for position analysis.
- **Multi-PV & depth** – Multiple lines and configurable depth.
- **Engine panel** – Live evaluation and suggested moves on the notation page; layout toggles to show/hide.
- **Analysis cache** – Optional caching of engine results (e.g. by FEN/depth) to speed up repeated positions.
- **Engine play** – `POST /engine/play` for human-vs-engine (time-based search).

### Interface & UX
- **Layout** – Three-column layout (board, move list, comment/branch); collapsible sidebar, move list, and info panel.
- **Themes & skins** – Dark/light/system theme; selectable board and piece skins in the sidebar.
- **Sound effects** – Click (selection), move, check, checkmate, and win; optional enable/disable. Game status banner plays check/checkmate/win on transition and auto-hides after game over.
- **Responsive** – Desktop, tablet, and mobile with bottom bar and overlay drawer; scrollable content where needed.
- **Keyboard shortcuts** – Arrow keys, Home/End; shortcuts documented in-app where applicable.

### Backend & Data
- **Auth** – Register, login, JWT; protected routes and profile.
- **Games API** – List (paginated), search (keyword), get/create/update/delete, validate (no save).
- **Tags & favorites** – Tags and favorites APIs available (library UI currently uses keyword search only).
- **Database** – MySQL with indexes on `users` (UNIQUE on username/email) and `games` (e.g. `user_id`+`updated_at`, `is_public`+`created_at`); optional migration script for existing DBs.

## Tech Stack

### Frontend
- Vue 3.4.x, Element Plus 2.5.x, Pinia, Vite 5.x, TypeScript

### Backend
- Java 21 LTS, Spring Boot 2.7.18, MyBatis 3.5.x, Druid 1.2.20, JWT

### Database & Cache
- MySQL 9.5.0 (with indexes for users and games)
- Redis 7
- Elasticsearch 9.x (optional, for advanced search)

### Chess Engine
- Pikafish (Xiangqi UCI engine)

## Project Structure

```
jc/
├── frontend/
│   ├── src/
│   │   ├── components/       # ChessBoard, MoveList, EnginePanel, layout (AppDrawer, MobileBottomBar), etc.
│   │   ├── views/           # NotationPage, StudyPage, LibraryPage, Login, Register
│   │   ├── stores/           # Pinia (auth, game, library, layout, settings, theme, skin)
│   │   ├── router/          # Routes: /, /study, /library, /login, /register
│   │   ├── utils/            # moveTree, xiangqiRules, sounds, etc.
│   │   ├── types/            # TypeScript types
│   │   └── api/              # API client
│   ├── package.json
│   └── vite.config.ts
├── backend/
│   ├── src/main/java/com/jc/xiangqi/
│   │   ├── controller/      # Auth, Game, Engine, Tag, Favorite, Health
│   │   ├── service/         # Business logic
│   │   ├── mapper/          # MyBatis mappers
│   │   ├── entity/          # User, Game, Tag, etc.
│   │   ├── dto/             # DTOs and validation
│   │   ├── config/          # Security, CORS, etc.
│   │   └── engine/          # Pikafish UCI integration, analysis cache
│   ├── src/main/resources/
│   │   ├── schema.sql       # DB schema (users, games, tags, game_tags, favorites, analysis_cache)
│   │   ├── db/migration/    # e.g. add_indexes.sql, fix_json_depth_limit.sql
│   │   └── mapper/          # MyBatis XML
│   └── pom.xml
├── docs/                    # Design and implementation notes
└── assets/                  # e.g. Pikafish engine assets
```

## Getting Started

### Prerequisites
- Java 21 LTS, Node.js 18+, MySQL 9.5.0, Redis 7, Maven 3.6+

### Backend

1. Create the database and run the schema:
```bash
mysql -u root -p xiangqi < backend/src/main/resources/schema.sql
```

2. (Optional) On an existing database, add indexes for better performance:
```bash
mysql -u root -p xiangqi < backend/src/main/resources/db/migration/add_indexes.sql
```

3. Configure `application.properties` (datasource, JWT, Redis, engine path).

4. Start the backend:
```bash
cd backend && mvn spring-boot:run
```

### Frontend

1. Install and run:
```bash
cd frontend && npm install && npm run dev
```

2. Open http://localhost:5173 (login/register, then 打谱 / 记谱 / 棋谱库).

### Pikafish Engine

1. Set up the engine (e.g. `assets/pikafish-engine`, run `setup.sh`).
2. Set `engine.pikafish.path` in `application.properties`.

### Packaging and deployment (Mac & Linux)

To build a single JAR (frontend embedded) and create distribution archives:

```bash
./scripts/build.sh
./scripts/package.sh [VERSION]
```

This produces `dist/jc-xiangqi-macos-1.0.0.tar.gz` and `dist/jc-xiangqi-linux-1.0.0.tar.gz`. Extract on the target machine, configure DB/Redis (and optionally the Pikafish engine), then run `./deploy/start.sh`. See **docs/11.deployment.md** for full deployment steps.

## API Overview

| Area | Method | Path | Description |
|------|--------|------|-------------|
| Auth | POST | `/api/auth/register` | Register |
| Auth | POST | `/api/auth/login` | Login |
| Auth | GET | `/api/auth/profile` | Current user |
| Games | GET | `/api/games` | List (paginated) |
| Games | GET | `/api/games/search` | Search by keyword (and optional tagId) |
| Games | GET | `/api/games/{id}` | Get one |
| Games | POST | `/api/games` | Create |
| Games | PUT | `/api/games/{id}` | Update |
| Games | DELETE | `/api/games/{id}` | Delete |
| Games | POST | `/api/games/validate` | Validate game data (no save) |
| Engine | GET | `/api/engine/status` | Engine availability |
| Engine | POST | `/api/engine/analyze` | Analyze position (FEN, depth, multiPv, …) |
| Engine | POST | `/api/engine/stop` | Stop analysis |
| Engine | POST | `/api/engine/play` | Get engine move (human vs engine) |
| Tags | GET/POST/PUT/DELETE | `/api/tags` | User tags |
| Favorites | GET | `/api/favorites` | List favorites |
| Favorites | POST/DELETE | `/api/favorites/{gameId}` | Add/remove favorite |

## Keyboard Shortcuts (Notation / Study)

| Key | Action |
|-----|--------|
| ← | Previous move |
| → | Next move |
| Home | Start position |
| End | End position |

## Documentation

- More design and implementation details: see the `docs/` folder (e.g. rule validation, integration, quick reference).

## License

MIT License
