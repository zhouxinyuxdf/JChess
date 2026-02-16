import type { BoardState, PieceType } from '@/types'

// Initialize the starting position of Chinese Chess
export function getInitialBoard(): BoardState {
  const pieces: (PieceType)[][] = Array(10).fill(null).map(() => Array(9).fill(null))
  
  // Black pieces (top, rows 0-4)
  pieces[0][0] = 'b-rook'
  pieces[0][1] = 'b-horse'
  pieces[0][2] = 'b-elephant'
  pieces[0][3] = 'b-advisor'
  pieces[0][4] = 'b-king'
  pieces[0][5] = 'b-advisor'
  pieces[0][6] = 'b-elephant'
  pieces[0][7] = 'b-horse'
  pieces[0][8] = 'b-rook'
  
  pieces[2][1] = 'b-cannon'
  pieces[2][7] = 'b-cannon'
  
  pieces[3][0] = 'b-pawn'
  pieces[3][2] = 'b-pawn'
  pieces[3][4] = 'b-pawn'
  pieces[3][6] = 'b-pawn'
  pieces[3][8] = 'b-pawn'
  
  // Red pieces (bottom, rows 5-9)
  pieces[6][0] = 'r-pawn'
  pieces[6][2] = 'r-pawn'
  pieces[6][4] = 'r-pawn'
  pieces[6][6] = 'r-pawn'
  pieces[6][8] = 'r-pawn'
  
  pieces[7][1] = 'r-cannon'
  pieces[7][7] = 'r-cannon'
  
  pieces[9][0] = 'r-rook'
  pieces[9][1] = 'r-horse'
  pieces[9][2] = 'r-elephant'
  pieces[9][3] = 'r-advisor'
  pieces[9][4] = 'r-king'
  pieces[9][5] = 'r-advisor'
  pieces[9][6] = 'r-elephant'
  pieces[9][7] = 'r-horse'
  pieces[9][8] = 'r-rook'
  
  return {
    pieces,
    currentSide: 'red'
  }
}

export function copyBoard(board: BoardState): BoardState {
  return {
    pieces: board.pieces.map(row => [...row]),
    currentSide: board.currentSide
  }
}
