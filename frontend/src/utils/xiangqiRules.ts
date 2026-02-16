import type { Position, PieceType, Side } from '@/types'

/**
 * Xiangqi (Chinese Chess) rule validation utilities for frontend.
 * TypeScript port of backend XiangqiUtils.java
 */

export type GameStatus = 'playing' | 'check' | 'checkmate' | 'stalemate'

/**
 * Validate if a move is legal according to Chinese Chess rules.
 */
export function canGo(board: PieceType[][], from: Position, to: Position): boolean {
  const piece = getPiece(board, from)
  const targetPiece = getPiece(board, to)
  
  // Source must have a piece
  if (!piece) {
    return false
  }
  
  // Cannot capture own piece
  if (targetPiece && isRed(piece) === isRed(targetPiece)) {
    return false
  }
  
  // Delegate to piece-specific validation
  const pieceChar = pieceTypeToChar(piece)
  const fromY = from.y
  const fromX = from.x
  const toY = to.y
  const toX = to.x
  
  switch (pieceChar) {
    case 'R':
    case 'r':
      return validateRookMove(board, fromY, fromX, toY, toX)
    case 'N':
    case 'n':
      return validateKnightMove(board, fromY, fromX, toY, toX)
    case 'B':
    case 'b':
      return validateBishopMove(board, fromY, fromX, toY, toX, pieceChar === 'B')
    case 'A':
    case 'a':
      return validateAdvisorMove(board, fromY, fromX, toY, toX, pieceChar === 'A')
    case 'K':
    case 'k':
      return validateKingMove(board, fromY, fromX, toY, toX, pieceChar === 'K')
    case 'C':
    case 'c':
      return validateCannonMove(board, fromY, fromX, toY, toX)
    case 'P':
      return validateRedPawnMove(fromY, fromX, toY, toX)
    case 'p':
      return validateBlackPawnMove(fromY, fromX, toY, toX)
    default:
      return false
  }
}

/**
 * Check if a move would leave the king in check.
 */
export function wouldLeaveInCheck(
  board: PieceType[][],
  from: Position,
  to: Position,
  side: Side
): boolean {
  // Make temporary move
  const tempBoard = copyBoard(board)
  const piece = tempBoard[from.y][from.x]
  tempBoard[to.y][to.x] = piece
  tempBoard[from.y][from.x] = null
  
  return isInCheck(tempBoard, side)
}

/**
 * Get all legal moves for a piece at a position.
 */
export function getLegalMoves(board: PieceType[][], from: Position): Position[] {
  const piece = getPiece(board, from)
  if (!piece) {
    return []
  }
  
  const legalMoves: Position[] = []
  const side = isRed(piece) ? 'red' : 'black'
  
  // Try all board squares
  for (let y = 0; y < 10; y++) {
    for (let x = 0; x < 9; x++) {
      const to: Position = { x, y }
      if (canGo(board, from, to) && !wouldLeaveInCheck(board, from, to, side)) {
        legalMoves.push(to)
      }
    }
  }
  
  return legalMoves
}

/**
 * Get current game status.
 */
export function getGameStatus(board: PieceType[][], currentSide: Side): GameStatus {
  if (isCheckmate(board, currentSide)) {
    return 'checkmate'
  }
  if (isInCheck(board, currentSide)) {
    return 'check'
  }
  if (isStalemate(board, currentSide)) {
    return 'stalemate'
  }
  return 'playing'
}

/**
 * Get winner from game status.
 */
export function getWinner(
  status: GameStatus,
  currentSide: Side
): 'red' | 'black' | 'draw' | null {
  if (status === 'checkmate') {
    // Current side is checkmated, opponent wins
    return currentSide === 'red' ? 'black' : 'red'
  }
  if (status === 'stalemate') {
    return 'draw'
  }
  return null
}

// ===== Piece-specific movement validation =====

function validateRookMove(
  board: PieceType[][],
  fromY: number,
  fromX: number,
  toY: number,
  toX: number
): boolean {
  // Must move in straight line
  if (fromY !== toY && fromX !== toX) {
    return false
  }
  
  if (fromY === toY) {
    // Horizontal move
    const start = Math.min(fromX, toX)
    const end = Math.max(fromX, toX)
    for (let x = start + 1; x < end; x++) {
      if (board[fromY][x]) {
        return false // Path blocked
      }
    }
    return true
  } else {
    // Vertical move
    const start = Math.min(fromY, toY)
    const end = Math.max(fromY, toY)
    for (let y = start + 1; y < end; y++) {
      if (board[y][fromX]) {
        return false // Path blocked
      }
    }
    return true
  }
}

function validateKnightMove(
  board: PieceType[][],
  fromY: number,
  fromX: number,
  toY: number,
  toX: number
): boolean {
  const absY = Math.abs(fromY - toY)
  const absX = Math.abs(fromX - toX)
  
  // Must be L-shaped
  if (!((absY === 1 && absX === 2) || (absY === 2 && absX === 1))) {
    return false
  }
  
  // Check for blocking piece ("hobbling the horse")
  let blockY: number, blockX: number
  if (absY === 2) {
    blockY = fromY + (toY > fromY ? 1 : -1)
    blockX = fromX
  } else {
    blockY = fromY
    blockX = fromX + (toX > fromX ? 1 : -1)
  }
  
  return !board[blockY][blockX] // Path must not be blocked
}

function validateBishopMove(
  board: PieceType[][],
  fromY: number,
  fromX: number,
  toY: number,
  toX: number,
  isRedPiece: boolean
): boolean {
  // Cannot cross river
  if ((isRedPiece && toY < 5) || (!isRedPiece && toY > 4)) {
    return false
  }
  
  const absY = Math.abs(fromY - toY)
  const absX = Math.abs(fromX - toX)
  
  // Must move exactly 2 squares diagonally
  if (absY !== 2 || absX !== 2) {
    return false
  }
  
  // Check if "eye" (center square) is blocked
  const eyeY = Math.floor((fromY + toY) / 2)
  const eyeX = Math.floor((fromX + toX) / 2)
  return !board[eyeY][eyeX]
}

function validateAdvisorMove(
  _board: PieceType[][],
  fromY: number,
  fromX: number,
  toY: number,
  toX: number,
  isRedPiece: boolean
): boolean {
  // Must stay in palace columns
  if (toX < 3 || toX > 5) {
    return false
  }
  
  // Must stay in palace rows
  if ((isRedPiece && toY < 7) || (!isRedPiece && toY > 2)) {
    return false
  }
  
  const absY = Math.abs(fromY - toY)
  const absX = Math.abs(fromX - toX)
  
  return absY === 1 && absX === 1 // Must move exactly 1 square diagonally
}

function validateKingMove(
  _board: PieceType[][],
  fromY: number,
  fromX: number,
  toY: number,
  toX: number,
  isRedPiece: boolean
): boolean {
  // Must stay in palace columns
  if (toX < 3 || toX > 5) {
    return false
  }
  
  // Must stay in palace rows
  if ((isRedPiece && toY < 7) || (!isRedPiece && toY > 2)) {
    return false
  }
  
  const absY = Math.abs(fromY - toY)
  const absX = Math.abs(fromX - toX)
  
  return (absY === 1 && absX === 0) || (absY === 0 && absX === 1) // Must move exactly 1 square orthogonally
}

function validateCannonMove(
  board: PieceType[][],
  fromY: number,
  fromX: number,
  toY: number,
  toX: number
): boolean {
  // Must move in straight line
  if (fromY !== toY && fromX !== toX) {
    return false
  }
  
  let pieceCount = 0
  
  if (fromY === toY) {
    // Horizontal move
    const start = Math.min(fromX, toX)
    const end = Math.max(fromX, toX)
    for (let x = start + 1; x < end; x++) {
      if (board[fromY][x]) {
        pieceCount++
      }
    }
  } else {
    // Vertical move
    const start = Math.min(fromY, toY)
    const end = Math.max(fromY, toY)
    for (let y = start + 1; y < end; y++) {
      if (board[y][fromX]) {
        pieceCount++
      }
    }
  }
  
  // Must jump exactly one piece to capture, or have clear path to move
  return (pieceCount === 1 && board[toY][toX] !== null) || (pieceCount === 0 && board[toY][toX] === null)
}

function validateBlackPawnMove(
  fromY: number,
  fromX: number,
  toY: number,
  toX: number
): boolean {
  if (fromY < 5) {
    // Before crossing river: only forward
    return fromX === toX && toY - fromY === 1
  } else {
    // After crossing river: forward or sideways
    return (fromX === toX && toY - fromY === 1) || (fromY === toY && Math.abs(toX - fromX) === 1)
  }
}

function validateRedPawnMove(
  fromY: number,
  fromX: number,
  toY: number,
  toX: number
): boolean {
  if (fromY >= 5) {
    // Before crossing river: only forward (upward)
    return fromX === toX && toY - fromY === -1
  } else {
    // After crossing river: forward or sideways
    return (fromX === toX && toY - fromY === -1) || (fromY === toY && Math.abs(toX - fromX) === 1)
  }
}

// ===== Check/Checkmate/Stalemate detection =====

/**
 * Check if a side's king is in check.
 */
export function isInCheck(board: PieceType[][], side: Side): boolean {
  // Find king position
  const kingPos = findKing(board, side)
  if (!kingPos) {
    return false // King not found
  }
  
  const isRedKing = side === 'red'
  
  // Check all opponent pieces to see if they can attack the king
  for (let y = 0; y < 10; y++) {
    for (let x = 0; x < 9; x++) {
      const piece = board[y][x]
      if (!piece) continue
      
      // Skip pieces of same color
      if (isRed(piece) === isRedKing) continue
      
      // Check if this piece can attack the king
      if (canGo(board, { x, y }, kingPos)) {
        return true
      }
    }
  }
  
  // Check flying general rule
  return checkFlyingGeneral(board)
}

/**
 * Check flying general rule (kings facing each other).
 */
function checkFlyingGeneral(board: PieceType[][]): boolean {
  const redKing = findKing(board, 'red')
  const blackKing = findKing(board, 'black')
  
  if (!redKing || !blackKing) {
    return false
  }
  
  // Kings must be in same column
  if (redKing.x !== blackKing.x) {
    return false
  }
  
  // Check if there are any pieces between them
  const startY = Math.min(redKing.y, blackKing.y)
  const endY = Math.max(redKing.y, blackKing.y)
  
  for (let y = startY + 1; y < endY; y++) {
    if (board[y][redKing.x]) {
      return false // Piece between kings
    }
  }
  
  return true // Flying general violation
}

/**
 * Check if a side is checkmated.
 */
export function isCheckmate(board: PieceType[][], side: Side): boolean {
  if (!isInCheck(board, side)) {
    return false // Not in check
  }
  
  // Try all possible moves to see if any can resolve the check
  return !hasLegalMove(board, side)
}

/**
 * Check if a side is stalemated.
 */
export function isStalemate(board: PieceType[][], side: Side): boolean {
  if (isInCheck(board, side)) {
    return false // In check, so not stalemate
  }
  
  // Check if any legal move exists
  return !hasLegalMove(board, side)
}

/**
 * Check if a side has any legal moves.
 */
function hasLegalMove(board: PieceType[][], side: Side): boolean {
  const isRedSide = side === 'red'
  
  for (let fromY = 0; fromY < 10; fromY++) {
    for (let fromX = 0; fromX < 9; fromX++) {
      const piece = board[fromY][fromX]
      if (!piece) continue
      
      // Skip pieces of other color
      if (isRed(piece) !== isRedSide) continue
      
      // Try all possible destination squares
      for (let toY = 0; toY < 10; toY++) {
        for (let toX = 0; toX < 9; toX++) {
          const from: Position = { x: fromX, y: fromY }
          const to: Position = { x: toX, y: toY }
          
          if (canGo(board, from, to) && !wouldLeaveInCheck(board, from, to, side)) {
            return true // Found a legal move
          }
        }
      }
    }
  }
  
  return false // No legal moves
}

// ===== Helper functions =====

/**
 * Find king position for a side.
 */
function findKing(board: PieceType[][], side: Side): Position | null {
  const kingType = side === 'red' ? 'r-king' : 'b-king'
  
  // Search in palace area
  const startY = side === 'red' ? 7 : 0
  const endY = side === 'red' ? 10 : 3
  
  for (let y = startY; y < endY; y++) {
    for (let x = 3; x < 6; x++) {
      if (board[y][x] === kingType) {
        return { x, y }
      }
    }
  }
  
  return null
}

/**
 * Get piece at position.
 */
export function getPiece(board: PieceType[][], pos: Position): PieceType {
  if (pos.y < 0 || pos.y >= 10 || pos.x < 0 || pos.x >= 9) {
    return null
  }
  return board[pos.y][pos.x]
}

/**
 * Check if piece is Red.
 */
export function isRed(piece: PieceType): boolean {
  if (!piece) return false
  return piece.startsWith('r-')
}

/**
 * Convert PieceType to single char (for compatibility with backend).
 */
function pieceTypeToChar(piece: PieceType): string {
  if (!piece) return ' '
  
  const mapping: Record<string, string> = {
    'r-king': 'K',
    'r-advisor': 'A',
    'r-elephant': 'B',
    'r-horse': 'N',
    'r-rook': 'R',
    'r-cannon': 'C',
    'r-pawn': 'P',
    'b-king': 'k',
    'b-advisor': 'a',
    'b-elephant': 'b',
    'b-horse': 'n',
    'b-rook': 'r',
    'b-cannon': 'c',
    'b-pawn': 'p'
  }
  
  return mapping[piece] || ' '
}

/**
 * Copy board state.
 */
function copyBoard(board: PieceType[][]): PieceType[][] {
  return board.map(row => [...row])
}
