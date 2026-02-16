// Position on the board
export interface Position {
  x: number // 0-8 (columns)
  y: number // 0-9 (rows)
}

// Move information
export interface Move {
  from: Position
  to: Position
  piece: PieceType
  notation: string // Chinese notation like "炮二平五"
  captured?: PieceType
}

// Piece types
export type PieceType =
  | 'r-king' | 'r-advisor' | 'r-elephant' | 'r-horse' | 'r-rook' | 'r-cannon' | 'r-pawn'
  | 'b-king' | 'b-advisor' | 'b-elephant' | 'b-horse' | 'b-rook' | 'b-cannon' | 'b-pawn'
  | null

export type Side = 'red' | 'black'

// Game status types
export type GameStatus = 'playing' | 'check' | 'checkmate' | 'stalemate'

// Move tree node
export interface MoveNode {
  id: string
  move: Move | null // null for root node
  comment: string
  position: BoardState
  parent: string | null
  children: MoveNode[]
  side: Side
}

// Board state
export interface BoardState {
  pieces: (PieceType)[][]
  currentSide: Side
}

// Game info
export interface GameInfo {
  title: string
  redPlayer: string
  blackPlayer: string
  date: string
  event?: string
  result?: string
}

// Full game data
export interface GameData {
  info: GameInfo
  rootNode: MoveNode
  currentNodeId: string
}

// Piece display names
export const PIECE_NAMES: Record<string, string> = {
  'r-king': '帅',
  'r-advisor': '仕',
  'r-elephant': '相',
  'r-horse': '马',
  'r-rook': '车',
  'r-cannon': '炮',
  'r-pawn': '兵',
  'b-king': '将',
  'b-advisor': '士',
  'b-elephant': '象',
  'b-horse': '馬',
  'b-rook': '車',
  'b-cannon': '砲',
  'b-pawn': '卒'
}

// API Types
export interface User {
  id: number
  username: string
  email: string
  avatar?: string
  createdAt: string
}

export interface AuthResponse {
  message: string
  user: User
  token: string
}

export interface Tag {
  id: number
  userId: number
  name: string
  color: string
  gameCount?: number
  createdAt: string
}

export interface Game {
  id: number
  userId: number
  username?: string
  title: string
  redPlayer?: string
  blackPlayer?: string
  event?: string
  gameDate?: string
  result?: string
  comment?: string
  /** Omitted in list/search responses; present when fetching a single game */
  gameData?: string
  isPublic: boolean
  viewCount?: number
  tags?: Tag[]
  isFavorite?: boolean
  createdAt: string
  updatedAt: string
}

export interface PageResponse<T> {
  items: T[]
  page: number
  limit: number
  total: number
  totalPages: number
}

export interface ApiResponse<T> {
  success: boolean
  message?: string
  data: T
}

// Engine analysis types
export interface EngineAnalysis {
  depth: number
  score: number
  scoreType: 'cp' | 'mate'
  pv: string[]
  nodes: number
  time: number
  nps: number
  /** Win/Draw/Loss in per-mille (0-1000) when 胜率 is enabled */
  wdlWin?: number
  wdlDraw?: number
  wdlLoss?: number
}

export interface AnalysisResult {
  positionFen: string
  lines: EngineAnalysis[]
  bestMove: string
  completed?: boolean
  score?: number       // Centipawn score for trending chart
  scoreType?: string   // "cp" for centipawn or "mate" for mate-in-X
}
