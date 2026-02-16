import type { GameData, GameInfo, MoveNode, Move, BoardState, PieceType, Position } from '@/types'
import { getInitialBoard, copyBoard } from './boardSetup'
import { generateChineseNotation } from './notation'

const TAG_REGEX = /\[DhtmlXQ_(\w+)\]([\s\S]*?)\[\/DhtmlXQ_\1\]/g

export type ParseResult =
  | { success: true; data: GameData }
  | { success: false; error: string }

/**
 * Parse DhtmlXQ UBB notation into a Record of tag name -> value.
 */
function parseTags(rawText: string): Record<string, string> {
  const tags: Record<string, string> = {}
  let m: RegExpExecArray | null
  TAG_REGEX.lastIndex = 0
  while ((m = TAG_REGEX.exec(rawText)) !== null) {
    tags[m[1]] = m[2].trim()
  }
  return tags
}

function applyMove(position: BoardState, move: Move): BoardState {
  const newBoard = copyBoard(position)
  const piece = newBoard.pieces[move.from.y][move.from.x]
  newBoard.pieces[move.to.y][move.to.x] = piece
  newBoard.pieces[move.from.y][move.from.x] = null
  newBoard.currentSide = position.currentSide === 'red' ? 'black' : 'red'
  return newBoard
}

function mapResult(resultStr: string): string | undefined {
  if (/红胜|红方胜/.test(resultStr)) return 'red_win'
  if (/黑胜|黑方胜/.test(resultStr)) return 'black_win'
  if (/和棋|和/.test(resultStr)) return 'draw'
  return undefined
}

function parseDate(dateStr: string): string {
  if (!dateStr || !dateStr.trim()) return ''
  const match = dateStr.trim().match(/^(\d{4})-(\d{2})-(\d{2})/)
  if (match) return `${match[1]}-${match[2]}-${match[3]}`
  return new Date().toISOString().split('T')[0]
}

/**
 * Parse DhtmlXQ notation text into GameData.
 * Uses standard initial position only; ignores binit for v1.
 */
export function parseDhtmlXQ(rawText: string): ParseResult {
  if (!rawText || !rawText.trim()) {
    return { success: false, error: '内容为空' }
  }

  const tags = parseTags(rawText)
  const movelistStr = tags['movelist']
  if (!movelistStr || !movelistStr.trim()) {
    return { success: false, error: '未找到招法序列' }
  }

  const digits = movelistStr.trim().replace(/\s/g, '')
  if (digits.length % 4 !== 0) {
    return { success: false, error: '招法序列长度不正确（应为4的倍数）' }
  }

  const moves: Array<{ fromCol: number; fromRow: number; toCol: number; toRow: number }> = []
  for (let i = 0; i < digits.length; i += 4) {
    const fromCol = parseInt(digits[i], 10)
    const fromRow = parseInt(digits[i + 1], 10)
    const toCol = parseInt(digits[i + 2], 10)
    const toRow = parseInt(digits[i + 3], 10)
    if (Number.isNaN(fromCol) || Number.isNaN(fromRow) || Number.isNaN(toCol) || Number.isNaN(toRow)) {
      return { success: false, error: `第 ${moves.length + 1} 步坐标含有非数字字符` }
    }
    if (fromCol < 0 || fromCol > 8 || fromRow < 0 || fromRow > 9) {
      return { success: false, error: `第 ${moves.length + 1} 步起点坐标越界 (${fromCol},${fromRow})` }
    }
    if (toCol < 0 || toCol > 8 || toRow < 0 || toRow > 9) {
      return { success: false, error: `第 ${moves.length + 1} 步终点坐标越界 (${toCol},${toRow})` }
    }
    moves.push({ fromCol, fromRow, toCol, toRow })
  }

  const rootNode: MoveNode = {
    id: 'root',
    move: null,
    comment: (tags['comment0'] ?? '').trim(),
    position: getInitialBoard(),
    parent: null,
    children: [],
    side: 'red'
  }

  let currentNode = rootNode
  let position = getInitialBoard()

  for (let index = 0; index < moves.length; index++) {
    const { fromCol, fromRow, toCol, toRow } = moves[index]
    const from: Position = { x: fromCol, y: fromRow }
    const to: Position = { x: toCol, y: toRow }

    const piece = position.pieces[fromRow][fromCol] as PieceType
    if (!piece) {
      return { success: false, error: `第 ${index + 1} 步：起点 (${fromCol},${fromRow}) 无棋子` }
    }
    const expectedSide = position.currentSide
    const pieceSide = piece.startsWith('r-') ? 'red' : 'black'
    if (pieceSide !== expectedSide) {
      return { success: false, error: `第 ${index + 1} 步：应由${expectedSide === 'red' ? '红' : '黑'}方行棋` }
    }

    const notation = generateChineseNotation(piece, from, to, position.pieces)
    const move: Move = { from, to, piece, notation }
    position = applyMove(position, move)

    const newSide = currentNode.side === 'red' ? 'black' : 'red'
    const commentKey = `comment${index + 1}`
    const comment = (tags[commentKey] ?? '').trim()
    const newNode: MoveNode = {
      id: `node-${index}-${Math.random().toString(36).slice(2, 11)}`,
      move,
      comment,
      position,
      parent: currentNode.id,
      children: [],
      side: newSide
    }
    currentNode.children.push(newNode)
    currentNode = newNode
  }

  const title = tags['title']?.trim() || '导入的棋谱'
  const redPlayer = tags['red']?.trim() || tags['redname']?.trim() || ''
  const blackPlayer = tags['black']?.trim() || tags['blackname']?.trim() || ''
  const event = tags['event']?.trim() || undefined
  const date = parseDate(tags['date'] || '')
  const result = tags['result'] ? mapResult(tags['result']) : undefined

  const info: GameInfo = {
    title,
    redPlayer,
    blackPlayer,
    date: date || new Date().toISOString().split('T')[0],
    event,
    result
  }

  const gameData: GameData = {
    info,
    rootNode,
    currentNodeId: 'root'
  }

  return { success: true, data: gameData }
}
