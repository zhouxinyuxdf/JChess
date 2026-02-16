---
name: Library Management Upgrade
overview: Upgrade the library to support folders for organizing games, a Public Library virtual folder, grid notation list, save-as-copy when editing public games, and Admin role so only admins can CRUD public library games.
todos: []
isProject: false
---

# Library Management Upgrade Plan

Upgrade the library per [docs/1.initial-idea.md](docs/1.initial-idea.md) (lines 146–151): folder CRUD, library = "My Games" + Public Library folder, grid notation list, Public Library read-only with save-as-copy, and Admin role for Public Library CRUD.

---

## Current state

- **Library**: [frontend/src/views/LibraryPage.vue](frontend/src/views/LibraryPage.vue) lists only the current user's games via [frontend/src/stores/library.ts](frontend/src/stores/library.ts) and [frontend/src/api/game.ts](frontend/src/api/game.ts). Layout is already a CSS grid of cards (`.games-grid` with `.game-card`).
- **Backend**: [backend/src/main/java/com/jc/xiangqi/service/GameService.java](backend/src/main/java/com/jc/xiangqi/service/GameService.java) and [GameMapper](backend/src/main/java/com/jc/xiangqi/mapper/GameMapper.java) support `user_id`, `is_public`, and already have `findPublicGames` / `countPublicGames` in [GameMapper.xml](backend/src/main/resources/mapper/GameMapper.xml), but **no controller endpoint** exposes public games.
- **Auth**: [backend/src/main/java/com/jc/xiangqi/entity/User.java](backend/src/main/java/com/jc/xiangqi/entity/User.java) and [schema](backend/src/main/resources/db/schema.sql) have **no role**. [JwtUserDetails](backend/src/main/java/com/jc/xiangqi/security/JwtUserDetails.java) and [JwtTokenProvider](backend/src/main/java/com/jc/xiangqi/security/JwtTokenProvider.java) do not include role.
- **Save**: [NotationPage.vue](frontend/src/views/NotationPage.vue) `saveGame()` uses `updateGame` when `currentGameId` is set, else `createGame`. There is no "save as copy" for public games; ownership is not considered on save.

---

## 1. Admin role (backend)

- **DB**: Add `role` to `users` (e.g. `VARCHAR(20) NOT NULL DEFAULT 'USER'`). Add migration under `backend/src/main/resources/db/migration/` and update [schema.sql](backend/src/main/resources/db/schema.sql).
- **Entity / DTO**: Add `role` to [User.java](backend/src/main/java/com/jc/xiangqi/entity/User.java) and [UserDto](backend/src/main/java/com/jc/xiangqi/dto/UserDto.java). Update [UserMapper](backend/src/main/java/com/jc/xiangqi/mapper/UserMapper.java) and mapper XML to read/write `role`.
- **JWT**: Add `role` claim in [JwtTokenProvider](backend/src/main/java/com/jc/xiangqi/security/JwtTokenProvider.java) (`generateToken` and a getter). In `getAuthentication`, parse `role` and pass to `JwtUserDetails`.
- **JwtUserDetails**: Add `String role` (e.g. `"USER"` / `"ADMIN"`). Use it in `getAuthorities()` (e.g. `ROLE_USER` / `ROLE_ADMIN`) so `@PreAuthorize("hasRole('ADMIN')")` works if needed.
- **AuthService**: When creating or returning user after login/register, set and return `role`; pass `user.getRole()` into token generation.
- **Seeding**: Document or add a one-off way to set an existing user to ADMIN (e.g. SQL or a small migration script).

No new API for "admin panel"; role is used only for authorization (e.g. Public Library CRUD below).

---

## 2. Folders (backend + frontend)

- **DB**: New table `folders`: `id`, `user_id`, `name`, `parent_id` (nullable), `created_at`, `updated_at`. Add `folder_id` (nullable, FK to `folders`) to `games`. Migrations + update [schema.sql](backend/src/main/resources/db/schema.sql).
- **Backend**: New entity `Folder`, `FolderMapper` (+ XML), `FolderService` (CRUD by `userId`; list trees or flat list with `parent_id`), `FolderController` under e.g. `/api/folders`. `Game` entity and [GameMapper](backend/src/main/java/com/jc/xiangqi/mapper/GameMapper.java): add `folderId`; in `findByUserId` support optional `folderId` filter (or new method `findByUserIdAndFolderId`). Game create/update DTO and service: accept optional `folderId`, validate that folder belongs to current user.
- **Frontend**: New types `Folder`, `CreateFolderRequest`; new `api/folder.ts` and optional `stores/folder.ts`. Library page: add folder tree or dropdown for "My Games" and allow creating/editing/deleting folders; when a folder is selected, list games in that folder (and optionally "Uncategorized" for `folder_id IS NULL`).

---

## 3. Public Library as a folder in the library

- **Backend**: Expose existing public-game queries via a dedicated endpoint, e.g. `GET /api/games/public?page=1&limit=20`. In [GameController](backend/src/main/java/com/jc/xiangqi/controller/GameController.java), add this method; in [GameService](backend/src/main/java/com/jc/xiangqi/service/GameService.java), add `getPublicGames(page, limit)` using existing `findPublicGames` / `countPublicGames`. Return same `PageResponse<GameDto>` shape as list.
- **Authorization for Public Library CRUD**:
  - **Create**: Only allow setting `is_public = true` if the current user has role ADMIN (in [GameService.createGame](backend/src/main/java/com/jc/xiangqi/service/GameService.java)); otherwise ignore or reject.
  - **Update / Delete**: If the game is public (`existingGame.getIsPublic() == true`), only ADMIN may update or delete (in [GameService.updateGame](backend/src/main/java/com/jc/xiangqi/service/GameService.java) and [deleteGame](backend/src/main/java/com/jc/xiangqi/service/GameService.java)); ownership alone is not enough.
- **Frontend**: In [LibraryPage.vue](frontend/src/views/LibraryPage.vue), treat the library as two main sections:
  - **My Games**: existing list (and folder filter when folders exist); data from existing `listGames` / search, optionally scoped by `folderId`.
  - **Public Library**: one virtual "folder"; when selected, call new `GET /api/games/public` and show that list. Hide create/update/delete for public games for non-admin users; show "Open" / "Study" and, for admins, edit/delete.

---

## 4. Grid notation list (replace card layout)

- **Frontend**: In [LibraryPage.vue](frontend/src/views/LibraryPage.vue), replace the current card grid with a **compact grid or table**: rows with columns such as Title, Red Player, Black Player, Result, Date, Actions (Open, Study, Delete; for Public Library, only Open/Study for non-admin). Keep the same data and APIs; only change the template and styles (e.g. `el-table` or a dense CSS grid with row-based layout). Preserve search, pagination, and (later) folder filter.

---

## 5. Save-as-copy when editing a Public Library game

- **Ownership in context**: When opening a game from the library, the frontend already receives [Game](frontend/src/types/index.ts) (with `userId`, `isPublic`). Pass ownership into the game store when loading: e.g. extend `loadGame(data, gameId?, ownerId?)` in [game store](frontend/src/stores/game.ts) to set an internal `loadedGameOwnerId` (and optionally `loadedGameIsPublic`).
  - In [LibraryPage.vue](frontend/src/views/LibraryPage.vue), when calling `gameStore.loadGame(gameData, game.id)` after `getGame`, pass the game's `userId` (e.g. `loadGame(gameData, game.id, game.userId)`).
- **Save logic**: In [NotationPage.vue](frontend/src/views/NotationPage.vue) `saveGame()`: if there is a `currentGameId` and the loaded game is from another user (e.g. `loadedGameOwnerId !== currentUser.id` from auth store), call **createGame** with the current game data (and do not set `isPublic` or set it to false) instead of **updateGame**; then set `currentGameId` to the new game's id and clear `loadedGameOwnerId` (or set to current user) so subsequent saves update the new copy. Optionally show a message like "已另存为您的棋谱" when saving as copy.
- **Backend**: No change required for save-as-copy; create is already "current user owns the new game." Ensure non-admin users cannot set `is_public` on create (handled in step 3).

---

## 6. Frontend: User role and Public Library visibility

- **User type**: Add optional `role?: string` to [User](frontend/src/types/index.ts) and ensure auth API / [auth store](frontend/src/stores/auth.ts) and [getProfile](frontend/src/api/auth.ts) expose it so the UI can show/hide admin actions (e.g. "Edit/Delete" in Public Library, or a future admin entry).

---

## Implementation order (recommended)

1. **Admin role (backend)** – DB, entity, JWT, AuthService, then enforce in GameService for public create/update/delete.
2. **Public Library endpoint and UI** – `GET /api/games/public`, then Library page: add "Public Library" as a selectable source and grid list for it; restrict Public Library CRUD to admin.
3. **Save-as-copy** – Game store `loadedGameOwnerId`, Library pass `userId` into `loadGame`, NotationPage save logic.
4. **Folders** – Backend folder CRUD and `games.folder_id`, then frontend folder tree/dropdown and filter "My Games" by folder.
5. **Grid notation list** – Replace card layout with table/dense grid for both "My Games" and "Public Library" in one consistent list component.

---

## Data flow (high level)

```mermaid
flowchart LR
  subgraph lib [Library Page]
    MyGames[My Games]
    PubLib[Public Library]
    Grid[Grid List]
    MyGames --> Grid
    PubLib --> Grid
  end
  subgraph api [Backend]
    GET_user[GET /api/games]
    GET_public[GET /api/games/public]
    GET_folders[GET /api/folders]
  end
  MyGames --> GET_user
  MyGames --> GET_folders
  PubLib --> GET_public
```

- **Open from Public Library**: load game (read-only in terms of persistence); if user edits and saves → create new game (copy) owned by user.
- **Public Library CRUD**: only ADMIN; others can only open/study and save-as-copy.

---

## Files to add or touch (summary)

- **Role**: Backend – schema + migration, User, UserDto, UserMapper, JwtTokenProvider, JwtUserDetails, AuthService. Frontend – User type, auth store/profile, optional role in UI.
- **Folders**: Backend – Folder entity/mapper/service/controller, Game.folderId, migrations. Frontend – api/folder.ts, types, LibraryPage folder UI + filter.
- **Public Library**: Backend – GameController.getPublicGames, GameService.getPublicGames; GameService create/update/delete checks for is_public + ADMIN. Frontend – gameApi.listPublicGames, LibraryPage "Public Library" source + grid.
- **Save-as-copy**: Frontend only – game store loadedGameOwnerId, NotationPage saveGame branch, LibraryPage loadGame(gameId, userId).
- **Grid list**: Frontend only – LibraryPage: table or dense grid replacing cards.

No new skills or MCPs required; all changes are in existing stack (Spring Boot, Vue 3, Pinia, Element Plus).
