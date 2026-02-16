import type { PieceType, Position } from '@/types'

// Generate Chinese notation for a move
export function generateChineseNotation(
  piece: PieceType,
  from: Position,
  to: Position,
  _board: (PieceType)[][]
): string {
  if (!piece) return ''

  const isRed = piece.startsWith('r-')
  const pieceType = piece.split('-')[1]
  
  // Get piece name in Chinese
  const pieceName = getPieceName(pieceType, isRed)
  
  // Get source position
  const sourcePos = getPositionString(from.x, isRed)
  
  // Get direction and target
  const { direction, target } = getMoveDescription(from, to, isRed)
  
  return `${pieceName}${sourcePos}${direction}${target}`
}

function getPieceName(type: string, isRed: boolean): string {
  const names: Record<string, [string, string]> = {
    'king': ['帅', '将'],
    'advisor': ['仕', '士'],
    'elephant': ['相', '象'],
    'horse': ['马', '馬'],
    'rook': ['车', '車'],
    'cannon': ['炮', '砲'],
    'pawn': ['兵', '卒']
  }
  
  return names[type]?.[isRed ? 0 : 1] || '?'
}

function getPositionString(x: number, isRed: boolean): string {
  const positions = ['一', '二', '三', '四', '五', '六', '七', '八', '九']
  
  if (isRed) {
    // Red: 9->一, 8->二, ..., 1->九
    return positions[8 - x]
  } else {
    // Black: 1->一, 2->二, ..., 9->九
    return positions[x]
  }
}

function getMoveDescription(
  from: Position,
  to: Position,
  isRed: boolean
): { direction: string; target: string } {
  const dy = to.y - from.y
  const dx = to.x - from.x
  
  const numbers = ['一', '二', '三', '四', '五', '六', '七', '八', '九']
  
  // Determine direction
  let direction: string
  
  if (dy === 0) {
    // Purely horizontal move (平)
    direction = '平'
    const targetX = isRed ? (8 - to.x) : to.x
    return { direction, target: numbers[targetX] }
  } else {
    // Vertical or diagonal move (进/退)
    if ((isRed && dy < 0) || (!isRed && dy > 0)) {
      direction = '进'
    } else {
      direction = '退'
    }
    
    if (dx === 0) {
      // Pure vertical move - use distance
      const distance = Math.abs(dy)
      return { direction, target: numbers[distance - 1] }
    } else {
      // Diagonal move - use target x position (like elephant/advisor)
      const targetX = isRed ? (8 - to.x) : to.x
      return { direction, target: numbers[targetX] }
    }
  }
}
