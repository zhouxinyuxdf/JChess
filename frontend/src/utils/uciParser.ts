import type { Position, PieceType } from '@/types'

/**
 * Parse UCI move notation (e.g., "h2e2") to board positions
 * UCI format: [from_col][from_row][to_col][to_row]
 * Columns: a-i (0-8), Rows: 0-9 (UCI uses 0 at bottom, our board uses 0 at top)
 */
export function parseUciMove(uci: string): { from: Position; to: Position } | null {
  if (!uci || uci.length < 4) return null
  
  const fromCol = uci.charCodeAt(0) - 97 // 'a' = 0, 'i' = 8
  const fromRow = 9 - parseInt(uci[1])    // UCI row 0 = our row 9
  const toCol = uci.charCodeAt(2) - 97
  const toRow = 9 - parseInt(uci[3])
  
  // Validate positions
  if (fromCol < 0 || fromCol > 8 || fromRow < 0 || fromRow > 9) return null
  if (toCol < 0 || toCol > 8 || toRow < 0 || toRow > 9) return null
  
  return {
    from: { x: fromCol, y: fromRow },
    to: { x: toCol, y: toRow }
  }
}

/**
 * Convert board position to UCI notation
 */
export function toUciMove(from: Position, to: Position): string {
  const fromCol = String.fromCharCode(97 + from.x)
  const fromRow = 9 - from.y
  const toCol = String.fromCharCode(97 + to.x)
  const toRow = 9 - to.y
  return `${fromCol}${fromRow}${toCol}${toRow}`
}

/**
 * Parse multiple UCI moves from a PV line
 */
export function parsePvLine(pvMoves: string[]): Array<{ from: Position; to: Position }> {
  return pvMoves
    .map(parseUciMove)
    .filter((move): move is { from: Position; to: Position } => move !== null)
}

// Chinese numerals for positions
const CHINESE_NUMBERS = ['一', '二', '三', '四', '五', '六', '七', '八', '九']
const ARABIC_NUMBERS = ['１', '２', '３', '４', '５', '６', '７', '８', '９']

// Piece names mapping
const PIECE_NAMES: Record<string, [string, string]> = {
  'king': ['帅', '将'],
  'advisor': ['仕', '士'],
  'elephant': ['相', '象'],
  'horse': ['马', '馬'],
  'rook': ['车', '車'],
  'cannon': ['炮', '砲'],
  'pawn': ['兵', '卒']
}

/**
 * Get piece name in Chinese
 */
function getPieceName(piece: PieceType): string {
  if (!piece) return ''
  const isRed = piece.startsWith('r-')
  const type = piece.split('-')[1]
  return PIECE_NAMES[type]?.[isRed ? 0 : 1] || '?'
}

/**
 * Get position string for a piece (column number)
 */
function getPositionString(x: number, isRed: boolean): string {
  if (isRed) {
    // Red: column 0 = 九, column 8 = 一 (right to left from red's perspective)
    return CHINESE_NUMBERS[8 - x]
  } else {
    // Black: column 0 = 1, column 8 = 9 (left to right from black's perspective)
    return ARABIC_NUMBERS[x]
  }
}

/**
 * Get target position string
 */
function getTargetString(value: number, isRed: boolean): string {
  if (isRed) {
    return CHINESE_NUMBERS[value]
  } else {
    return ARABIC_NUMBERS[value]
  }
}

/**
 * Translate a single UCI move to Chinese notation given the board state
 */
export function translateUciMove(
  uciMove: string,
  board: (PieceType)[][],
  _isRedTurn: boolean
): string {
  const move = parseUciMove(uciMove)
  if (!move) return uciMove
  
  const { from, to } = move
  const piece = board[from.y][from.x]
  if (!piece) return uciMove
  
  const isRed = piece.startsWith('r-')
  const pieceName = getPieceName(piece)
  const pieceType = piece.split('-')[1]
  
  // Check for multiple pieces of the same type in the same column
  const sameTypePieces: Position[] = []
  for (let y = 0; y < 10; y++) {
    const p = board[y][from.x]
    if (p && p === piece) {
      sameTypePieces.push({ x: from.x, y })
    }
  }
  
  let sourceStr: string
  if (sameTypePieces.length > 1) {
    // Multiple pieces of same type in same column - use 前/后 (front/back)
    sameTypePieces.sort((a, b) => a.y - b.y)
    const index = sameTypePieces.findIndex(p => p.y === from.y)
    if (isRed) {
      // Red: smaller y is "front" (前), larger y is "back" (后)
      sourceStr = index === 0 ? '前' : '后'
    } else {
      // Black: larger y is "front" (前), smaller y is "back" (后)
      sourceStr = index === sameTypePieces.length - 1 ? '前' : '后'
    }
  } else {
    sourceStr = getPositionString(from.x, isRed)
  }
  
  // Calculate movement direction and target
  const dy = to.y - from.y
  
  let direction: string
  let target: string
  
  if (dy === 0) {
    // Horizontal move (平)
    direction = '平'
    target = getTargetString(isRed ? (8 - to.x) : to.x, isRed)
  } else {
    // Vertical or diagonal move
    if ((isRed && dy < 0) || (!isRed && dy > 0)) {
      direction = '进'
    } else {
      direction = '退'
    }
    
    // For pieces that move diagonally (horse, elephant, advisor), use target column
    if (pieceType === 'horse' || pieceType === 'elephant' || pieceType === 'advisor') {
      target = getTargetString(isRed ? (8 - to.x) : to.x, isRed)
    } else {
      // For straight-moving pieces (rook, cannon, pawn, king), use distance
      const distance = Math.abs(dy)
      target = getTargetString(distance - 1, isRed)
    }
  }
  
  return `${pieceName}${sourceStr}${direction}${target}`
}

/**
 * Clone a board for simulation
 */
function cloneBoard(board: (PieceType)[][]): (PieceType)[][] {
  return board.map(row => [...row])
}

/**
 * Apply a move to the board (mutates the board)
 */
function applyMove(board: (PieceType)[][], uciMove: string): void {
  const move = parseUciMove(uciMove)
  if (!move) return
  
  const { from, to } = move
  board[to.y][to.x] = board[from.y][from.x]
  board[from.y][from.x] = null
}

/**
 * Translate a sequence of UCI moves to Chinese notation
 */
export function translatePvLine(
  pvMoves: string[],
  board: (PieceType)[][],
  isRedTurn: boolean
): string[] {
  const result: string[] = []
  const simulatedBoard = cloneBoard(board)
  let currentTurn = isRedTurn
  
  for (const uciMove of pvMoves) {
    const chineseMove = translateUciMove(uciMove, simulatedBoard, currentTurn)
    result.push(chineseMove)
    applyMove(simulatedBoard, uciMove)
    currentTurn = !currentTurn
  }
  
  return result
}

/**
 * Format a PV line as a readable Chinese string
 */
export function formatPvLineAsChinese(
  pvMoves: string[],
  board: (PieceType)[][],
  isRedTurn: boolean,
  maxMoves: number = 8
): string {
  const translatedMoves = translatePvLine(pvMoves.slice(0, maxMoves), board, isRedTurn)
  return translatedMoves.join(' ')
}
