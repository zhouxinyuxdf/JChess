package com.jc.xiangqi.util;

/**
 * Xiangqi (Chinese Chess) rule validation utilities.
 * Ported from public-Xiangqi-release-V1.7 reference implementation.
 * 
 * Board representation:
 * - char[10][9] array (10 rows, 9 columns)
 * - Uppercase letters = Red pieces (R,N,B,A,K,C,P)
 * - Lowercase letters = Black pieces (r,n,b,a,k,c,p)
 * - ' ' (space) = empty square
 * 
 * Coordinate system:
 * - x = row index (0-9, top to bottom)
 * - y = column index (0-8, left to right)
 * - Black palace: rows 0-2, columns 3-5
 * - Red palace: rows 7-9, columns 3-5
 * - River: between rows 4 and 5
 */
public class XiangqiUtils {

    /**
     * Validate if a move is legal according to Chinese Chess rules.
     * 
     * @param board The chess board state
     * @param x1 Source row (0-9)
     * @param y1 Source column (0-8)
     * @param x2 Destination row (0-9)
     * @param y2 Destination column (0-8)
     * @return true if the move is legal, false otherwise
     */
    public static boolean canGo(char[][] board, int x1, int y1, int x2, int y2) {
        // Basic validation: source must have piece, cannot capture own piece
        if (board[x1][y1] == ' ' || (board[x2][y2] != ' ' && isRed(board[x1][y1]) == isRed(board[x2][y2]))) {
            return false;
        }
        
        switch (board[x1][y1]) {
            case 'r':
            case 'R': // Rook (車)
                return validateRookMove(board, x1, y1, x2, y2);
                
            case 'n':
            case 'N': // Knight (馬)
                return validateKnightMove(board, x1, y1, x2, y2);
                
            case 'b':
            case 'B': // Bishop/Elephant (象)
                return validateBishopMove(board, x1, y1, x2, y2);
                
            case 'a':
            case 'A': // Advisor (士)
                return validateAdvisorMove(board, x1, y1, x2, y2);
                
            case 'k':
            case 'K': // King/General (将/帅)
                return validateKingMove(board, x1, y1, x2, y2);
                
            case 'c':
            case 'C': // Cannon (炮)
                return validateCannonMove(board, x1, y1, x2, y2);
                
            case 'p': // Black Pawn (卒)
                return validateBlackPawnMove(x1, y1, x2, y2);
                
            case 'P': // Red Pawn (兵)
                return validateRedPawnMove(x1, y1, x2, y2);
                
            default:
                return false;
        }
    }

    /**
     * Validate Rook movement: straight lines only, path must be clear.
     */
    private static boolean validateRookMove(char[][] board, int x1, int y1, int x2, int y2) {
        if (x1 != x2 && y1 != y2) {
            return false; // Must move in straight line
        }
        
        if (x1 == x2) {
            // Horizontal move
            int start = Math.min(y1, y2);
            int end = Math.max(y1, y2);
            for (int i = start + 1; i < end; i++) {
                if (board[x1][i] != ' ') {
                    return false; // Path is blocked
                }
            }
            return true;
        } else {
            // Vertical move
            int start = Math.min(x1, x2);
            int end = Math.max(x1, x2);
            for (int i = start + 1; i < end; i++) {
                if (board[i][y1] != ' ') {
                    return false; // Path is blocked
                }
            }
            return true;
        }
    }

    /**
     * Validate Knight movement: L-shaped, can be blocked ("hobbling the horse").
     */
    private static boolean validateKnightMove(char[][] board, int x1, int y1, int x2, int y2) {
        int absX = Math.abs(x1 - x2);
        int absY = Math.abs(y1 - y2);
        
        if (!((absX == 1 && absY == 2) || (absX == 2 && absY == 1))) {
            return false; // Not L-shaped
        }
        
        // Check for blocking piece
        char blockingSquare;
        if (absX == 2) {
            // Moving primarily vertical
            blockingSquare = board[x1 + (x2 > x1 ? 1 : -1)][y1];
        } else {
            // Moving primarily horizontal
            blockingSquare = board[x1][y1 + (y2 > y1 ? 1 : -1)];
        }
        
        return blockingSquare == ' '; // Path must not be blocked
    }

    /**
     * Validate Bishop movement: 2 squares diagonally, cannot cross river, eye must be clear.
     */
    private static boolean validateBishopMove(char[][] board, int x1, int y1, int x2, int y2) {
        boolean isRed = isRed(board[x1][y1]);
        
        // Cannot cross river
        if ((isRed && x2 < 5) || (!isRed && x2 > 4)) {
            return false;
        }
        
        int absX = Math.abs(x1 - x2);
        int absY = Math.abs(y1 - y2);
        
        if (absX != 2 || absY != 2) {
            return false; // Must move exactly 2 squares diagonally
        }
        
        // Check if "eye" (center square) is blocked
        return board[(x1 + x2) / 2][(y1 + y2) / 2] == ' ';
    }

    /**
     * Validate Advisor movement: 1 square diagonally, must stay in palace.
     */
    private static boolean validateAdvisorMove(char[][] board, int x1, int y1, int x2, int y2) {
        // Must stay in palace columns
        if (y2 < 3 || y2 > 5) {
            return false;
        }
        
        boolean isRed = isRed(board[x1][y1]);
        // Must stay in palace rows
        if ((isRed && x2 < 7) || (!isRed && x2 > 2)) {
            return false;
        }
        
        int absX = Math.abs(x1 - x2);
        int absY = Math.abs(y1 - y2);
        
        return absX == 1 && absY == 1; // Must move exactly 1 square diagonally
    }

    /**
     * Validate King movement: 1 square orthogonally, must stay in palace.
     */
    private static boolean validateKingMove(char[][] board, int x1, int y1, int x2, int y2) {
        // Must stay in palace columns
        if (y2 < 3 || y2 > 5) {
            return false;
        }
        
        boolean isRed = isRed(board[x1][y1]);
        // Must stay in palace rows
        if ((isRed && x2 < 7) || (!isRed && x2 > 2)) {
            return false;
        }
        
        int absX = Math.abs(x1 - x2);
        int absY = Math.abs(y1 - y2);
        
        return (absX == 1 && absY == 0) || (absX == 0 && absY == 1); // Must move exactly 1 square orthogonally
    }

    /**
     * Validate Cannon movement: moves like Rook, must jump exactly one piece to capture.
     */
    private static boolean validateCannonMove(char[][] board, int x1, int y1, int x2, int y2) {
        if (x1 != x2 && y1 != y2) {
            return false; // Must move in straight line
        }
        
        int pieceCount = 0;
        
        if (x1 == x2) {
            // Horizontal move
            int start = Math.min(y1, y2);
            int end = Math.max(y1, y2);
            for (int i = start + 1; i < end; i++) {
                if (board[x1][i] != ' ') {
                    pieceCount++;
                }
            }
        } else {
            // Vertical move
            int start = Math.min(x1, x2);
            int end = Math.max(x1, x2);
            for (int i = start + 1; i < end; i++) {
                if (board[i][y1] != ' ') {
                    pieceCount++;
                }
            }
        }
        
        // Must jump exactly one piece to capture, or have clear path to move
        return (pieceCount == 1 && board[x2][y2] != ' ') || (pieceCount == 0 && board[x2][y2] == ' ');
    }

    /**
     * Validate Black Pawn movement: forward only before river, forward+sideways after.
     */
    private static boolean validateBlackPawnMove(int x1, int y1, int x2, int y2) {
        if (x1 < 5) {
            // Before crossing river: only forward
            return (y1 == y2) && (x2 - x1) == 1;
        } else {
            // After crossing river: forward or sideways
            return ((y1 == y2) && (x2 - x1) == 1) || ((x1 == x2) && Math.abs(y1 - y2) == 1);
        }
    }

    /**
     * Validate Red Pawn movement: forward only before river, forward+sideways after.
     */
    private static boolean validateRedPawnMove(int x1, int y1, int x2, int y2) {
        if (x1 >= 5) {
            // Before crossing river: only forward (upward)
            return (y1 == y2) && (x2 - x1) == -1;
        } else {
            // After crossing river: forward or sideways
            return ((y1 == y2) && (x2 - x1) == -1) || ((x1 == x2) && Math.abs(y1 - y2) == 1);
        }
    }

    /**
     * Check if a side's king is in check.
     * 
     * @param board The chess board state
     * @param isRed true for Red, false for Black
     * @return true if the king is in check
     */
    public static boolean isInCheck(char[][] board, boolean isRed) {
        // Find both kings
        int bx = 0, by = 0; // Black king position
        int rx = 0, ry = 0; // Red king position
        
        for (int i = 0; i < 3; i++) {
            for (int j = 3; j < 6; j++) {
                if (board[i][j] == 'k') {
                    by = i;
                    bx = j;
                }
            }
        }
        
        for (int i = 7; i < 10; i++) {
            for (int j = 3; j < 6; j++) {
                if (board[i][j] == 'K') {
                    ry = i;
                    rx = j;
                }
            }
        }
        
        int x = isRed ? rx : bx;
        int y = isRed ? ry : by;
        
        if (x == 0 && y == 0) {
            return false; // King not found
        }
        
        // Check for attacks from left
        if (!checkDirectionForThreats(board, x, y, 0, -1, isRed)) {
            return true;
        }
        
        // Check for attacks from right
        if (!checkDirectionForThreats(board, x, y, 0, 1, isRed)) {
            return true;
        }
        
        // Check for attacks from above
        if (!checkDirectionForThreats(board, x, y, -1, 0, isRed)) {
            return true;
        }
        
        // Check for attacks from below
        if (!checkDirectionForThreats(board, x, y, 1, 0, isRed)) {
            return true;
        }
        
        // Check for knight attacks
        if (isThreatenedByKnight(board, x, y, isRed)) {
            return true;
        }
        
        // Check flying general rule (kings facing each other)
        if (rx == bx) {
            boolean hasObstacle = false;
            for (int j = by + 1; j < ry; j++) {
                if (board[j][rx] != ' ') {
                    hasObstacle = true;
                    break;
                }
            }
            if (!hasObstacle) {
                return true; // Flying general
            }
        }
        
        return false;
    }

    /**
     * Helper method to check threats in a single direction (for Rook/Cannon/Pawn).
     */
    private static boolean checkDirectionForThreats(char[][] board, int x, int y, int dx, int dy, boolean isRed) {
        boolean searchCannon = false;
        int i = x + dx;
        int j = y + dy;
        
        while (i >= 0 && i < 9 && j >= 0 && j < 10) {
            if (!searchCannon) {
                // First piece encountered - check for immediate pawn or rook threat
                if (i == x + dx && j == y + dy) {
                    // Adjacent square - check for pawn
                    if ((isRed && board[j][i] == 'p') || (!isRed && board[j][i] == 'P')) {
                        return false; // Threatened by pawn
                    }
                }
                
                // Check for rook threat
                if ((isRed && board[j][i] == 'r') || (!isRed && board[j][i] == 'R')) {
                    return false; // Threatened by rook
                }
                
                if (board[j][i] != ' ') {
                    searchCannon = true; // Found a piece, now look for cannon
                }
            } else {
                // Looking for cannon threat after finding one piece
                if ((isRed && board[j][i] == 'c') || (!isRed && board[j][i] == 'C')) {
                    return false; // Threatened by cannon
                }
                if (board[j][i] != ' ') {
                    break; // Another piece blocks the cannon
                }
            }
            
            i += dx;
            j += dy;
        }
        
        return true; // No threat in this direction
    }

    /**
     * Check if position is threatened by enemy knight.
     */
    private static boolean isThreatenedByKnight(char[][] board, int x, int y, boolean isRed) {
        // All 8 possible knight positions
        int[][] knightMoves = {
            {-2, -1}, {-2, 1}, {-1, -2}, {-1, 2},
            {1, -2}, {1, 2}, {2, -1}, {2, 1}
        };
        
        for (int[] move : knightMoves) {
            int ny = y + move[0];
            int nx = x + move[1];
            
            if (ny >= 0 && ny < 10 && nx >= 0 && nx < 9) {
                char piece = board[ny][nx];
                if ((isRed && piece == 'n') || (!isRed && piece == 'N')) {
                    // Check if knight is not blocked
                    int blockY = y + (move[0] / 2);
                    int blockX = x + (move[1] / 2);
                    if (Math.abs(move[0]) == 2) {
                        blockX = x;
                    } else {
                        blockY = y;
                    }
                    
                    if (board[blockY][blockX] == ' ') {
                        return true; // Threatened by knight
                    }
                }
            }
        }
        
        return false;
    }

    /**
     * Check if a side is checkmated.
     * 
     * @param board The chess board state
     * @param isRed true for Red, false for Black
     * @return true if the side is checkmated
     */
    public static boolean isCheckmate(char[][] board, boolean isRed) {
        if (!isInCheck(board, isRed)) {
            return false; // Not in check, so not checkmate
        }
        
        // Try all possible moves to see if any can resolve the check
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 9; j++) {
                char piece = board[i][j];
                if (piece == ' ') continue;
                
                // Check if piece belongs to the side being checked
                if ((isRed && !isRed(piece)) || (!isRed && isRed(piece))) {
                    continue;
                }
                
                // Try all possible destination squares
                if (canEscapeCheck(board, isRed, j, i)) {
                    return false; // Found a move that resolves check
                }
            }
        }
        
        return true; // No move can resolve check - checkmate
    }

    /**
     * Check if a piece at position can make any move to resolve check.
     */
    private static boolean canEscapeCheck(char[][] board, boolean isRed, int x, int y) {
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 9; j++) {
                if (canGo(board, y, x, i, j)) {
                    // Try the move temporarily
                    char tmp = board[i][j];
                    board[i][j] = board[y][x];
                    board[y][x] = ' ';
                    
                    boolean stillInCheck = isInCheck(board, isRed);
                    
                    // Undo the move
                    board[y][x] = board[i][j];
                    board[i][j] = tmp;
                    
                    if (!stillInCheck) {
                        return true; // This move resolves check
                    }
                }
            }
        }
        return false;
    }

    /**
     * Check if a side is stalemated (no legal moves available, but not in check).
     * 
     * @param board The chess board state
     * @param isRed true for Red, false for Black
     * @return true if the side is stalemated
     */
    public static boolean isStalemate(char[][] board, boolean isRed) {
        if (isInCheck(board, isRed)) {
            return false; // In check, so not stalemate
        }
        
        // Check if any legal move exists
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 9; j++) {
                char piece = board[i][j];
                if (piece == ' ') continue;
                
                // Check if piece belongs to current side
                if ((isRed && !isRed(piece)) || (!isRed && isRed(piece))) {
                    continue;
                }
                
                // Try all possible destination squares
                for (int di = 0; di < 10; di++) {
                    for (int dj = 0; dj < 9; dj++) {
                        if (canGo(board, i, j, di, dj)) {
                            // Try the move temporarily
                            char tmp = board[di][dj];
                            board[di][dj] = board[i][j];
                            board[i][j] = ' ';
                            
                            boolean wouldBeInCheck = isInCheck(board, isRed);
                            
                            // Undo the move
                            board[i][j] = board[di][dj];
                            board[di][dj] = tmp;
                            
                            if (!wouldBeInCheck) {
                                return false; // Found a legal move
                            }
                        }
                    }
                }
            }
        }
        
        return true; // No legal moves available - stalemate
    }

    /**
     * Check if a piece is Red (uppercase) or Black (lowercase).
     * 
     * @param c The piece character
     * @return true if Red, false if Black
     */
    public static boolean isRed(char c) {
        return c >= 'A' && c <= 'Z';
    }
}
