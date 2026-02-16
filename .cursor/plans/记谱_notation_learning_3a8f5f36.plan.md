---
name: 记谱 Notation Learning
overview: Add a "记谱" (notation learning) feature that lets users study a saved 棋谱 in a dedicated, read-only flow with optional "guess the next move" to reinforce memorization of moves, branches, and comments.
todos: []
isProject: false
---

# 记谱 (Notation Learning) Feature Plan

## Goal

Help users **learn** a recorded 棋谱: step through moves, branches, and comments in a focused way, with optional self-test by guessing the next move before revealing it.

## Current State

- **打谱** ([NotationPage.vue](frontend/src/views/NotationPage.vue)): full edit mode — record moves, manage branches, add comments, engine analysis, save/load.
- **棋谱库** ([LibraryPage.vue](frontend/src/views/LibraryPage.vue)): list games; "打开" loads a game into [game store](frontend/src/stores/game.ts) and navigates to `/`.
- Data model is already sufficient: [MoveTree](frontend/src/utils/moveTree.ts) (nodes with `move`, `comment`, `position`, `children`), [GameData](frontend/src/types/index.ts). No backend changes required for 记谱 content.

## Proposed Design

### 1. Entry point

- **From Library**: Add a second action **"记谱"** (study) next to **"打开"** (open) on each game card. Choosing "记谱" loads the game and enters study mode instead of edit mode.
- **Navigation**: Either:
  - **Option A (recommended)**: New route `/study` that renders the same board + move list + comments layout but in study mode (read-only, optional guess flow). Game is loaded by `gameId` (query or state). Sidebar gets a new item "记谱" that goes to `/study` (and could show "pick a game" if no game in context), or "记谱" only appears as the Library action so user always picks a game first.
  - **Option B**: Keep single route `/` and pass a `studyMode: true` flag via router state when navigating from Library "记谱"; NotationPage toggles behavior based on this flag.

Recommendation: **Option A** — dedicated `/study` route and a study view that reuses [ChessBoard](frontend/src/components/ChessBoard.vue), [MoveList](frontend/src/components/MoveList.vue), [CommentArea](frontend/src/components/CommentArea.vue), [BranchList](frontend/src/components/BranchList.vue), and [ControlBar](frontend/src/components/ControlBar.vue) for consistency and clearer separation.

### 2. Study mode behavior


| Aspect                        | Behavior                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| ----------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Editing**                   | Read-only: no adding/deleting moves or branches, no save button                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| **Engine**                    | Hide or disable engine panel in study mode to keep focus on the notation. Engine panel will change to an auto move mode. For example, if Red side is taken by robot, and a human takes the Black side, that means, a user is trying to learn the moves of Black Side, so the red side will move automatically according to the moves recorded. At this mode, the engine icon is not a CPU any more, we can use Platform icon for the robot. And if both side are taken by robots, then the move list will play automatically step by step at a low speed like 1 move for 2 seconds. |
| **Navigation**                | Same as now: first/prev/next/last and click on move list to jump. Keyboard shortcuts (e.g. arrow keys) still work.                                                                                                                                                                                                                                                                                                                                                                                                                                                                  |
| **Branches**                  | User can switch branches via BranchList (select variation) to learn different lines.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| **Comments**                  | Always visible so comments are part of the learning material. And comments can be edited while learning.                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| **Optional: Guess next move** | See below.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |


### 3. Optional: "Guess the next move"

- **Toggle**: A study-only control (e.g. "猜下一手" or "Hide next move") toggles guess mode.
- **When on**:  
  - Board shows current position; the **next** move in the current line is not yet applied.  
  - Move list can show moves only up to the current node (or grey out / hide future moves).  
  - User must **play the correct next move** on the board (same from/to as the next node in the tree).  
  - Validation: on piece drop, compare user move with `currentNode.children[0]` (or main-line child). If match → advance (`goForward()`), show comment if any, optionally brief "Correct" feedback. If wrong → show "不对" / "Incorrect" and optionally highlight the correct move (from notation) or allow "Reveal" to advance anyway.
- **Implementation**: Reuse existing [ChessBoard](frontend/src/components/ChessBoard.vue) `@move` and [xiangqiRules](frontend/src/utils/xiangqiRules.ts) (`getLegalMoves` / `canGo`). In study view, when guess mode is on and there is a next node, do not call `gameStore.makeMove(move)`; instead compare `move` with the next node’s move and then call `gameStore.goForward()` on success or show feedback on failure.

### 4. UI / UX details

- **Study page title / header**: e.g. "记谱：{game title}" so it’s clear the user is in study mode.
- **Exit study**: Button or link "返回打谱" / "Exit to edit" that loads the same game in edit mode (navigate to `/` with game already in store) or "返回棋谱库" to go back to library.
- **Mobile**: Reuse existing responsive layout and tabs; in study mode only the relevant tabs (e.g. moves + comments) need to be shown; engine tab can be hidden.

### 5. Data and routing

- **No new backend APIs**: Load game via existing [gameApi.getGame](frontend/src/api/game.ts); same [GameData](frontend/src/types/index.ts) and [gameStore.loadGame](frontend/src/stores/game.ts).
- **Router**: Add route `{ path: '/study', name: 'study', component: StudyPage, meta: { requiresAuth: true } }`. Optional query `?gameId=123` to open a specific game from library (load in `onMounted` when `gameId` is present).
- **Library**: In [LibraryPage.vue](frontend/src/views/LibraryPage.vue), extend the card dropdown or add a second button: "打开" (current) and "记谱" (navigate to `/study` with game loaded and optionally `query: { gameId: game.id }` for deep link / refresh).

### 6. File and component reuse

- **New**: [StudyPage.vue](frontend/src/views/StudyPage.vue) (or `NotationStudyPage.vue`) — layout similar to NotationPage but study-only: board, control bar, move list, comment area, branch list; no toolbar "新建/保存", no engine panel; optional "猜下一手" toggle and guess-validation logic.
- **Reuse**: ChessBoard, MoveList, CommentArea, BranchList, ControlBar (possibly a slim variant without engine toggles), same game store and move tree. No changes to MoveTree or game store API for 记谱; only usage differs (no `makeMove` in study mode except when implementing "reveal" by advancing).

### 7. Scope summary

- **Phase 1 (MVP)**: Study mode only — read-only step-through of a loaded 棋谱 (moves, branches, comments) via new route and study page; entry from Library "记谱".
- **Phase 2 (Enhancement)**: Add "Guess the next move" toggle and validation on the board for the main line (and optionally for branches when user has chosen a branch).

---

## Mermaid: User flow

```mermaid
flowchart LR
  subgraph entry [Entry]
    Library[Library 棋谱库]
    Library --> Open[打开]
    Library --> Study[记谱]
  end
  subgraph modes [Modes]
    Notation[打谱 NotationPage]
    StudyPage[记谱 StudyPage]
  end
  Open --> Notation
  Study --> StudyPage
  StudyPage --> Board[Board]
  StudyPage --> MoveList[MoveList]
  StudyPage --> Comments[Comments]
  StudyPage --> Branches[Branches]
  StudyPage --> Optional[Optional Guess Next Move]
```



---

## Implementation order (high level)

1. Add route `/study` and `StudyPage.vue` with read-only layout (board, control bar, move list, comments, branches; no save, no engine).
2. In Library, add "记谱" action: load game, then navigate to `/study` (with optional `gameId` in query).
3. Add sidebar nav item for "记谱" (e.g. links to `/study`; if no game loaded, show empty state or redirect to library to choose a game).
4. (Phase 2) Add "猜下一手" toggle and guess-next-move validation logic on StudyPage.
5. (Optional) "Save study progress" (e.g. last node id per game in localStorage) so user can resume later.

This keeps the 记谱 feature focused on learning the existing notation (moves, branches, comments) with minimal backend work and clear separation from the existing 打谱 edit flow.