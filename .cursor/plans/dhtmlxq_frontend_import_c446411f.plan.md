---
name: DhtmlXQ Frontend Import
overview: "Add a frontend-only DhtmlXQ import: a parser utility that converts DhtmlXQ notation into GameData, an \"Import\" entry point on the Library page (dialog with file/paste), and a flow that creates a new game via the existing API so users can open or study it."
todos: []
isProject: false
---

# DhtmlXQ Frontend Import Plan

## Goal

Allow users to import a DhtmlXQ notation file (or pasted text) from the Library page. The imported game is created via the existing `createGame` API and appears in the library; the user can then **打开** (open) or **记谱** (study) it as usual.

## Data flow

```mermaid
sequenceDiagram
  participant User
  participant LibraryPage
  participant Parser
  participant GameStore
  participant GameAPI

  User->>LibraryPage: Click "导入" / select file or paste
  LibraryPage->>Parser: parseDhtmlXQ(rawText)
  Parser->>Parser: Parse tags, decode movelist, build move tree
  Parser-->>LibraryPage: GameData
  LibraryPage->>GameAPI: createGame({ ...info, gameData: JSON.stringify(data) })
  GameAPI-->>LibraryPage: created Game
  LibraryPage->>LibraryPage: refresh list, optional: open/study new game
```



## 1. DhtmlXQ parser utility

**New file:** [frontend/src/utils/dhtmlxqParser.ts](frontend/src/utils/dhtmlxqParser.ts)

- **Tag parsing:** Extract values for tags `[DhtmlXQ_xxx]value[/DhtmlXQ_xxx]` via regex (e.g. `\[DhtmlXQ_(\w+)\]([\s\S]*?)\[/DhtmlXQ_\1\]`). Build a `Record<string, string>` of tag name -> value.
- **Initial board:** Use the app’s standard starting position only. Ignore `DhtmlXQ_binit` for v1 (or optionally check that binit equals the known standard string and reject otherwise). Use `getInitialBoard()` from [frontend/src/utils/boardSetup.ts](frontend/src/utils/boardSetup.ts).
- **Movelist decoding:**  
  - Read `DhtmlXQ_movelist`; split into 4-digit chunks (fromCol, fromRow, toCol, toRow).  
  - For each chunk: `from = { x: d0, y: d1 }`, `to = { x: d2, y: d2 }` (0-based; validate 0–8 for x, 0–9 for y).  
  - Get `piece` from current board at `from`; if missing or wrong side, skip or return parse error.  
  - Compute `notation` with `generateChineseNotation(piece, from, to, board)` from [frontend/src/utils/notation.ts](frontend/src/utils/notation.ts).  
  - Apply move to a cloned board (same logic as [frontend/src/utils/moveTree.ts](frontend/src/utils/moveTree.ts) `applyMove`: copy board, move piece, flip `currentSide`), then advance to next move.
- **Build move tree:**  
  - Root node: `id: 'root'`, `move: null`, `position: getInitialBoard()`, `side: 'red'`, `comment: ''`, `parent: null`, `children: []`.  
  - For each decoded move, create a new node (generate IDs like `node-${index}-${random}` so they are unique), set `position` and `side` from the updated board, append to current node’s `children`, then set current node to the new node.  
  - Result is a single main line (no branches in v1).
- **GameInfo mapping:**  
  - `title` <- `DhtmlXQ_title` or fallback "导入的棋谱".  
  - `redPlayer` <- `DhtmlXQ_red` or `DhtmlXQ_redname`.  
  - `blackPlayer` <- `DhtmlXQ_black` or `DhtmlXQ_blackname`.  
  - `event` <- `DhtmlXQ_event`.  
  - `date` <- first date part of `DhtmlXQ_date` (e.g. "2023-09-29 14:00-19:00" -> "2023-09-29"); if unparseable, use today’s date or leave empty.  
  - `result` <- map 红胜 -> `red_win`, 黑胜 -> `black_win`, 和棋 -> `draw`; otherwise `undefined`.
- **Return type:** `{ success: true, data: GameData } | { success: false, error: string }` so the UI can show errors (invalid format, no movelist, invalid move, etc.).

Dependencies: only existing modules — `@/types`, `boardSetup`, `notation`, and no change to `moveTree` (we build a plain `GameData` structure that `MoveTree.fromJSON` already supports).

## 2. Library page: Import entry and dialog

**File to change:** [frontend/src/views/LibraryPage.vue](frontend/src/views/LibraryPage.vue)

- **Import entry:** In the page header (e.g. next to the search bar or in the title row), add an **"导入"** (Import) button. On click, open a dialog.
- **Dialog content:**  
  - **Option A (recommended):** Tab or toggle: "Upload file" (input type file, accept `.txt` or no filter) and "Paste content" (textarea). Single "Import" button that: reads file content or uses textarea text, calls the parser, then proceeds.  
  - **Option B:** Only file picker, or only paste; either is acceptable if you want to keep the first version minimal.  
  - Show validation/parse errors in the dialog (e.g. under the textarea or as `ElMessage.error` / inline text). On success, close dialog and continue.
- **After successful parse:**  
  - Call `gameApi.createGame({ title: data.info.title, redPlayer: data.info.redPlayer, blackPlayer: data.info.blackPlayer, event: data.info.event, gameDate: data.info.date, result: data.info.result, gameData: JSON.stringify(gameData) })`.  
  - Use the same auth as existing create (user must be logged in; API will return 401 otherwise).  
  - On success: refresh library list (`libraryStore.loadGames()`), show a success message (e.g. "棋谱已导入"), and optionally offer to open the new game (打开) or go to 记谱 with the new `gameId` (same pattern as [LibraryPage.vue](frontend/src/views/LibraryPage.vue) `handleOpenGame` / `handleStudyGame`).
- **Loading state:** Disable Import button or show loading while the API request is in progress.

No new routes; all logic stays on the Library page and in the new parser.

## 3. Types and API

- **GameData:** Use existing [frontend/src/types/index.ts](frontend/src/types/index.ts) `GameData` / `MoveNode` / `Move` / `GameInfo`; parser builds objects that match these interfaces.  
- **createGame:** Use existing [frontend/src/api/game.ts](frontend/src/api/game.ts) `gameApi.createGame` with `CreateGameRequest`; ensure `gameDate` is a string in `YYYY-MM-DD` form for the backend (already used elsewhere in the app).

## 4. Edge cases and v1 scope

- **Empty or invalid file:** Parser returns `{ success: false, error: '...' }`; show error in dialog, do not call API.  
- **Missing movelist:** Return error "未找到招法序列".  
- **Invalid move (e.g. no piece at from, or wrong side):** Return error with step index or abort and report.  
- **Non-standard binit:** V1 does not decode custom positions; use standard initial board only. If binit is present and differs from standard, you may either ignore it or reject with "仅支持标准开局" — recommend ignore for maximum compatibility.  
- **Variations / comments:** Do not parse `DhtmlXQ_move_*` or `DhtmlXQ_comment*` in v1; only the main line in `DhtmlXQ_movelist` is imported.

## 5. Files to add/change


| Action | File                                                                                                                                                                              |
| ------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Add    | [frontend/src/utils/dhtmlxqParser.ts](frontend/src/utils/dhtmlxqParser.ts) — tag parsing, movelist decode, build GameData                                                         |
| Edit   | [frontend/src/views/LibraryPage.vue](frontend/src/views/LibraryPage.vue) — Import button, dialog (file + paste), call parser and createGame, refresh list and optional open/study |


No backend changes; no new routes; no changes to game store or move tree beyond consuming the parser output via existing `loadGame` if we open/study the new game.