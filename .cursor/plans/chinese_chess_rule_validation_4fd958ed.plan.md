---
name: Chinese Chess Rule Validation
overview: Implement comprehensive move validation rules for Chinese Chess in both frontend and backend to enforce legal moves, prevent illegal captures, ensure data integrity, and provide secure game validation.
todos:
  - id: create-backend-validation
    content: Create backend XiangqiUtils.java by porting reference implementation
    status: completed
  - id: integrate-backend-validation
    content: Add validation to GameService and GameController
    status: completed
  - id: create-validation-utility
    content: Create frontend xiangqiRules.ts with canGo() and helper functions
    status: completed
  - id: implement-piece-rules
    content: Implement movement rules for all 7 piece types (Rook, Knight, Bishop, Advisor, King, Cannon, Pawn)
    status: completed
  - id: implement-check-detection
    content: Implement isInCheck(), isCheckmate(), isStalemate() and getGameStatus() functions
    status: completed
  - id: integrate-chessboard
    content: Add validation logic to ChessBoard.vue click handler and game status detection
    status: completed
  - id: add-user-feedback
    content: Ensure illegal moves are silently ignored (clear selection only)
    status: completed
  - id: display-game-status
    content: Add visual indicators for check and game ending messages showing winner (Red/Black wins or Draw)
    status: completed
  - id: implement-legal-move-highlights
    content: Add getLegalMoves() function and showLegalMoves setting with toggle switch
    status: completed
  - id: draw-legal-move-indicators
    content: Update ChessBoard.vue canvas drawing to show legal move highlights
    status: completed
  - id: test-rules
    content: Test all piece movement rules, game ending detection, and edge cases in both frontend and backend
    status: completed
isProject: false
---

# Add Game Rule Constraints for Chinese Chess

## Overview

This plan implements move validation logic in both frontend and backend to enforce all Chinese Chess (Xiangqi) rules. Frontend validation provides instant UX feedback, while backend validation ensures data integrity and security.

## Reference Implementation

The plan is based on `[public-Xiangqi-release-V1.7/src/main/java/com/sojourners/chess/util/XiangqiUtils.java](assets/public-Xiangqi-release-V1.7/src/main/java/com/sojourners/chess/util/XiangqiUtils.java)`, which provides a centralized utility approach for rule validation.

## Architecture Decision

**Dual-layer validation approach** - Rules enforced in both frontend and backend:

- **Frontend validation** - Immediate UX feedback, instant move rejection
- **Backend validation** - Security and data integrity, validates before saving to database
- **Benefits**: Prevents cheating, validates imported games, ready for multiplayer/API features
- **Trade-off**: More implementation work, but provides security and consistency

## Implementation Approach

### Phase 1: Backend Validation (Java)

Create backend validation utilities by adapting the reference implementation.

**Create `backend/src/main/java/com/jc/xiangqi/util/XiangqiUtils.java`:**

- Port the reference `XiangqiUtils.canGo()` method
- Adapt to work with your board representation
- Add helper methods for board conversion if needed

**Board Representation:**

- Current: JSON string in database with nested `MoveNode` tree
- For validation: Convert to `char[][]` array (10x9) like reference implementation
- Piece notation: Same as reference (uppercase=Red, lowercase=Black, space=empty)

**Key Methods:**

```java
public class XiangqiUtils {
    // Main validation
    public static boolean canGo(char[][] board, int x1, int y1, int x2, int y2)
    
    // Game status
    public static boolean isInCheck(char[][] board, boolean isRed)
    public static boolean isCheckmate(char[][] board, boolean isRed)
    public static boolean isStalemate(char[][] board, boolean isRed)
    
    // Helper methods
    private static boolean isRed(char piece)
    // ... piece-specific validation methods
}
```

**Integrate with Game Service:**

- Add validation to `GameService` when creating/updating games
- Validate game tree: ensure all moves in tree are legal
- Return validation errors if illegal moves detected

**Add Validation Endpoint (Optional):**

```java
POST /games/validate
Request: { gameData: string }
Response: { valid: boolean, errors: string[] }
```

### Phase 2: Frontend Validation (TypeScript)

Create TypeScript port of the validation logic for immediate UX feedback.

**Create `frontend/src/utils/xiangqiRules.ts`:**

**Board Representation Mapping:**

- Reference uses `char[][]` with uppercase (Red) and lowercase (Black) letters
- Our frontend uses `PieceType[][]` with strings like `'r-rook'`, `'b-pawn'`
- Need helper functions to convert between representations

**Key Functions:**

```typescript
// Main validation function
function canGo(
  board: PieceType[][], 
  from: Position, 
  to: Position
): boolean

// Get all legal moves for a piece (for highlighting)
function getLegalMoves(
  board: PieceType[][], 
  from: Position
): Position[]

// Game status detection
function getGameStatus(
  board: PieceType[][],
  currentSide: Side
): 'playing' | 'check' | 'checkmate' | 'stalemate'

function isInCheck(board: PieceType[][], side: Side): boolean
function isCheckmate(board: PieceType[][], side: Side): boolean
function isStalemate(board: PieceType[][], side: Side): boolean

// Get winner from game status
function getWinner(
  status: GameStatus,
  currentSide: Side
): 'red' | 'black' | 'draw' | null

// Helper to check piece color
function isRed(piece: PieceType): boolean

// Helper to get piece at position (with null safety)
function getPiece(board: PieceType[][], pos: Position): PieceType
```

### 2. Implement Piece-Specific Rules (Both Frontend & Backend)

Each piece type requires specific movement validation:

**Rook (車 R/r):**

- Must move in straight lines (same row OR same column)
- Path must be clear between start and end
- No distance limit

**Knight (馬 N/n):**

- L-shaped movement: 2 squares + 1 perpendicular square
- "Hobbling" check: blocking piece adjacent to start position
- Cannot jump over pieces

**Bishop/Elephant (象 B/b):**

- Exactly 2 squares diagonally
- Cannot cross river (Red: rows 5-9, Black: rows 0-4)
- Center square ("eye") must be empty

**Advisor (士 A/a):**

- Exactly 1 square diagonally
- Palace restriction: columns 3-5, rows 0-2 (Black) or 7-9 (Red)

**King/General (帅/将 K/k):**

- Exactly 1 square orthogonally (not diagonal)
- Palace restriction: same as Advisor
- Flying General rule: Cannot face opposing king with clear path

**Cannon (炮 C/c):**

- Moves like Rook when not capturing
- Must jump exactly ONE piece to capture
- Path must be clear when moving to empty square

**Pawn (兵/卒 P/p):**

- Before crossing river: forward only, 1 square
- After crossing river: forward or sideways, 1 square
- Red pawns move up (decreasing row), Black pawns move down (increasing row)
- River is between rows 4 and 5

### 3. Implement Check/Checkmate Detection

**Check Detection (`isInCheck()`):**

- Find king position for current side
- Check all opponent pieces to see if they can attack king
- Consider all piece movement rules including special cases

**Checkmate Detection (`isCheckmate()`):**

- First verify king is in check
- Try all possible moves for all friendly pieces
- If any move removes check, not checkmate
- Use temporary board state to test moves

**Stalemate Detection (`isStalemate()`):**

- Verify king is NOT in check
- Try all possible legal moves for all friendly pieces
- If no legal moves available, it's stalemate
- Use temporary board state to test moves

**Game Ending Detection (`getGameStatus()`):**

- Returns one of: `'playing'`, `'check'`, `'checkmate'`, `'stalemate'`
- Called after each move to update game state
- Used to display game ending messages and prevent further moves

**Flying General Rule:**

- Kings cannot face each other in same column with no pieces between
- Check both when validating king moves and in general position validation

### 4. Integration Points

**A. Backend Integration:**

**GameService.java:**

- Add validation when creating/updating games
- Validate entire game tree for consistency
- Example:

```java
public GameDto createGame(Long userId, GameRequest request) {
    // Parse gameData JSON
    GameData gameData = parseGameData(request.getGameData());
    
    // Validate all moves in tree
    ValidationResult validation = validateGameTree(gameData.getRootNode());
    if (!validation.isValid()) {
        throw new IllegalArgumentException("Invalid moves: " + validation.getErrors());
    }
    
    // Save to database
    // ...
}
```

**GameController.java:**

- Add `/games/validate` endpoint (optional, for client-side pre-check)
- Return detailed validation errors

**B. Frontend Integration:**

**ChessBoard.vue Component:**

Current move handling (lines ~385-400):

```typescript
function handleCanvasClick(event: MouseEvent) {
  const pos = getClickPosition(event)
  if (!pos) return
  
  if (!selectedPos.value) {
    // Select piece
    if (getPieceAt(pos)) {
      selectedPos.value = pos
      // ⚠️ ADD LEGAL MOVES CALCULATION HERE
      if (showLegalMoves.value) {
        legalMoves.value = getLegalMoves(props.boardState.pieces, pos)
      }
    }
  } else {
    // Try to move
    // ⚠️ ADD VALIDATION HERE
    emit('move', selectedPos.value, pos)
    selectedPos.value = null
    legalMoves.value = [] // Clear highlights
  }
}
```

Add validation before emitting move:

```typescript
import { canGo, wouldLeaveInCheck } from '@/utils/xiangqiRules'

// In handleCanvasClick:
// Silently ignore if move violates basic rules
if (!canGo(props.boardState.pieces, selectedPos.value, pos)) {
  selectedPos.value = null
  return
}

// Silently ignore if move would leave king in check
if (wouldLeaveInCheck(props.boardState.pieces, selectedPos.value, pos, props.boardState.currentSide)) {
  selectedPos.value = null
  return
}

// Move is legal - proceed
emit('move', selectedPos.value, pos)
selectedPos.value = null
```

**MoveTree.ts Utility:**

Add validation when creating new moves from user input to prevent invalid branches in the move tree.

### 5. User Feedback

**Silent Rejection Approach:**

- Illegal moves are silently ignored - no warnings or error messages
- User can click again to make a correct move
- Assumption: Users know the rules, validation is just enforcement

**Optional Enhancements (future):**

- Different highlight colors for capture vs move-only squares

**Legal Move Highlights (Configurable Feature):**

- Add a switch in settings/UI to enable "Show Legal Moves"
- When enabled and piece is selected, highlight all legal destination squares
- Visual indicator: semi-transparent circles or borders on valid squares
- Helps beginners learn piece movement patterns
- Default: OFF (to keep clean UI for experienced players)

**Implementation:**

- Add `showLegalMoves` boolean to user settings/preferences
- Create `getLegalMoves(board, position)` function that returns all valid destinations
- In ChessBoard.vue, when piece selected and setting enabled:
  - Call `getLegalMoves()` for selected piece
  - Store in reactive ref for rendering
  - Draw highlights on canvas (green circles/dots on valid squares)
  - Clear highlights when selection changes

**Game Ending Detection and Display:**

- After each move, call `getGameStatus()` to check for checkmate/stalemate
- Display game status:
  - Check: Visual indicator on king (red border or glow)
  - Checkmate: Show winner message with side name (e.g., "Red Wins!" or "Black Wins!"), disable further moves
  - Stalemate: Show draw message (e.g., "Draw - Stalemate"), disable further moves
- Winner determination:
  - If Red is checkmated → "Black Wins!"
  - If Black is checkmated → "Red Wins!"
  - If stalemate → "Draw - Stalemate"
- Store game status in move tree node for accurate replay
- When navigating through game history, show historical status (if position was in check)
- Display game result prominently (modal dialog or banner at top of board)

## Data Flow

```
User clicks piece (Frontend)
    ↓
ChessBoard.vue selects position
    ↓
If showLegalMoves enabled: calculate and display legal moves (Frontend)
    ↓
User clicks destination (Frontend)
    ↓
canGo() validates basic movement rules (Frontend - instant feedback)
    ↓
wouldLeaveInCheck() verifies king safety (Frontend - instant feedback)
    ↓
If valid (Frontend): 
  - emit move → MoveTreeStore → update game state
  - getGameStatus() checks for check/checkmate/stalemate
  - Determine winner if game ended
  - Update UI with game status and winner
If invalid (Frontend): 
  - silently clear selection, allow re-click
    ↓
When saving game to database (Backend):
  - Server validates entire game tree
  - XiangqiUtils.canGo() checks all moves (Backend - security)
  - Returns error if any illegal moves found
  - Only saves if all moves are valid
```

## Files to Modify/Create

### New Files:

**Backend:**

- `backend/src/main/java/com/jc/xiangqi/util/XiangqiUtils.java` - Game rule validation (port from reference)
- `backend/src/main/java/com/jc/xiangqi/util/BoardConverter.java` - Convert JSON gameData to char[][] (if needed)
- `backend/src/main/java/com/jc/xiangqi/dto/ValidationResult.java` - Validation result DTO

**Frontend:**

- `frontend/src/utils/xiangqiRules.ts` - Main rule validation logic (TypeScript port)

### Modified Files:

**Backend:**

- `backend/src/main/java/com/jc/xiangqi/service/GameService.java` - Add validation on create/update
- `backend/src/main/java/com/jc/xiangqi/controller/GameController.java` - Handle validation errors, optional validate endpoint

**Frontend:**

- `frontend/src/components/ChessBoard.vue` - Add validation before emitting moves, add legal move highlights, display game status
- `frontend/src/utils/moveTree.ts` - Add validation in `addMove()` method (defensive), store game status in nodes
- `frontend/src/types/index.ts` - Add validation-related types and game status enum
- Settings/preferences component - Add "Show Legal Moves" toggle switch
- `frontend/src/stores/settingsStore.ts` (or create if doesn't exist) - Store showLegalMoves preference
- Move tree component/view - Display game ending messages (checkmate/stalemate)

## Testing Considerations

**Manual Test Cases:**

**Frontend Validation:**

1. Rook cannot move diagonally
2. Knight blocked by adjacent piece ("hobbling horse")
3. Bishop cannot cross river
4. Pawn cannot move backward
5. Cannon must jump to capture
6. Cannot capture own pieces
7. Cannot leave king in check
8. Cannot ignore check (must resolve it)
9. Flying General rule (kings facing)
10. Checkmate detection works correctly
11. Stalemate detection works correctly
12. Winner display shows correct side (Red/Black wins or Draw)
13. Game ending prevents further moves
14. Check indicator displays correctly
15. Game result message displays prominently

**Backend Validation:**
16. Backend rejects game with illegal moves
17. Backend validates entire game tree
18. Backend validation matches frontend rules
19. Invalid game returns proper error message
20. Valid game saves successfully

**Edge Cases:**

- Moves at board boundaries
- Empty squares
- Null piece handling
- Initial board position

## Implementation Notes

1. **Board coordinate system**: Frontend uses (x, y) where x is column (0-8), y is row (0-9); Backend uses same coordinate system
2. **Piece naming**: Frontend uses `'r-rook'` format; Backend uses single-char format ('R', 'r', etc.) - need conversion utilities
3. **River position**: Between rows 4 and 5
4. **Palace coordinates**: columns 3-5, Red rows 7-9, Black rows 0-2
5. **Red vs Black direction**: Red moves up (row decreases), Black moves down (row increases)
6. **Keep rules synchronized**: Frontend and backend validation MUST implement identical logic
7. **Testing**: Test both layers to ensure consistency

## Future Enhancements

- Different highlight colors for capture vs move-only squares
- Move suggestion for beginners
- Rule explanation tooltips
- Animated check indicator
- Sound effects for check/checkmate/stalemate
- Opening book integration with rule validation

