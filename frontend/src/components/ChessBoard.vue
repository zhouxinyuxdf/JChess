<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted } from 'vue'
import type { BoardState, Position, PieceType } from '@/types'
import { PIECE_NAMES } from '@/types'
import { soundManager } from '@/utils/sounds'
import { canGo, wouldLeaveInCheck, getLegalMoves, type GameStatus } from '@/utils/xiangqiRules'
import { useSettingsStore } from '@/stores/settingsStore'
import { useSkinStore } from '@/stores/skinStore'

export interface HintMove {
  from: Position
  to: Position
  order: number
}

interface Props {
  boardState: BoardState
  highlightedMove?: { from: Position; to: Position } | null
  bestMove?: { from: Position; to: Position } | null      // Primary best move arrow (green)
  ponderMove?: { from: Position; to: Position } | null    // Secondary move arrow (purple)
  hintMoves?: HintMove[] | null                           // Multiple correct moves with order (e.g. study guess wrong)
  showArrows?: boolean
  gameStatus?: GameStatus
}

const props = withDefaults(defineProps<Props>(), {
  showArrows: true,
  gameStatus: 'playing'
})

const emit = defineEmits<{
  move: [from: Position, to: Position]
  statusChange: [status: GameStatus]
}>()

const settingsStore = useSettingsStore()
const skinStore = useSkinStore()

const canvasRef = ref<HTMLCanvasElement | null>(null)
const containerRef = ref<HTMLDivElement | null>(null)
const selectedPos = ref<Position | null>(null)
const legalMoves = ref<Position[]>([])
const scale = ref(1)

const BOARD_PADDING = 45
const CELL_SIZE = 60
const BOARD_WIDTH = 8 * CELL_SIZE
const BOARD_HEIGHT = 9 * CELL_SIZE
const CANVAS_WIDTH = BOARD_WIDTH + BOARD_PADDING * 2
const CANVAS_HEIGHT = BOARD_HEIGHT + BOARD_PADDING * 2
const PIECE_RADIUS = 26

function drawBoard(
  ctx: CanvasRenderingContext2D,
  boardState: BoardState,
  selectedPosition: Position | null,
  highlightedMove: { from: Position; to: Position } | null | undefined,
  bestMove: { from: Position; to: Position } | null | undefined,
  ponderMove: { from: Position; to: Position } | null | undefined,
  hintMoves: { from: Position; to: Position; order: number }[] | null | undefined,
  showArrows: boolean,
  legalMovesList: Position[]
) {
  // Get current skin colors
  const boardSkin = skinStore.boardSkin
  
  // Clear canvas with board background
  ctx.fillStyle = boardSkin.boardBg
  ctx.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT)

  // Draw grid lines
  ctx.strokeStyle = boardSkin.gridColor
  ctx.lineWidth = 2

  // Vertical lines (don't cross the river for middle lines)
  for (let i = 0; i <= 8; i++) {
    const x = BOARD_PADDING + i * CELL_SIZE
    
    if (i === 0 || i === 8) {
      // Edge lines go all the way
      ctx.beginPath()
      ctx.moveTo(x, BOARD_PADDING)
      ctx.lineTo(x, BOARD_PADDING + BOARD_HEIGHT)
      ctx.stroke()
    } else {
      // Other lines split at the river
      ctx.beginPath()
      ctx.moveTo(x, BOARD_PADDING)
      ctx.lineTo(x, BOARD_PADDING + 4 * CELL_SIZE)
      ctx.stroke()
      
      ctx.beginPath()
      ctx.moveTo(x, BOARD_PADDING + 5 * CELL_SIZE)
      ctx.lineTo(x, BOARD_PADDING + BOARD_HEIGHT)
      ctx.stroke()
    }
  }

  // Horizontal lines
  for (let i = 0; i <= 9; i++) {
    const y = BOARD_PADDING + i * CELL_SIZE
    ctx.beginPath()
    ctx.moveTo(BOARD_PADDING, y)
    ctx.lineTo(BOARD_PADDING + BOARD_WIDTH, y)
    ctx.stroke()
  }

  // Draw river background
  ctx.fillStyle = boardSkin.riverBg
  ctx.fillRect(
    BOARD_PADDING, 
    BOARD_PADDING + 4 * CELL_SIZE, 
    BOARD_WIDTH, 
    CELL_SIZE
  )

  // Draw river text with better styling
  ctx.font = 'bold 32px STKaiti, KaiTi, serif'
  ctx.fillStyle = boardSkin.riverTextColor
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  
  const riverY = BOARD_PADDING + 4.5 * CELL_SIZE
  ctx.fillText('楚', BOARD_PADDING + CELL_SIZE * 1.8, riverY)
  ctx.fillText('河', BOARD_PADDING + CELL_SIZE * 2.8, riverY)
  
  ctx.fillText('汉', BOARD_PADDING + CELL_SIZE * 5.2, riverY)
  ctx.fillText('界', BOARD_PADDING + CELL_SIZE * 6.2, riverY)

  // Draw palace diagonals
  drawPalaceDiagonals(ctx)

  // Highlight selected position
  if (selectedPosition) {
    drawHighlight(ctx, selectedPosition, '#2196F3')
  }

  // Draw legal move highlights if enabled
  if (settingsStore.showLegalMoves && legalMovesList.length > 0) {
    for (const pos of legalMovesList) {
      drawLegalMoveIndicator(ctx, pos)
    }
  }

  // Highlight last move
  if (highlightedMove) {
    drawHighlight(ctx, highlightedMove.from, '#d73737')
    drawHighlight(ctx, highlightedMove.to, '#d73737')
  }

  // Draw pieces
  for (let y = 0; y < 10; y++) {
    for (let x = 0; x < 9; x++) {
      const piece = boardState.pieces[y][x]
      if (piece) {
        // Check if this is the king that's in check
        const isKingInCheck = props.gameStatus === 'check' && 
          ((piece === 'r-king' && props.boardState.currentSide === 'red') ||
           (piece === 'b-king' && props.boardState.currentSide === 'black'))
        drawPiece(ctx, piece, { x, y }, isKingInCheck)
      }
    }
  }

  // Draw best move / hint arrows (on top of pieces)
  if (showArrows) {
    if (ponderMove) {
      drawArrow(ctx, ponderMove.from, ponderMove.to, '#b02727', 0.5) // Red for ponder
    }
    if (hintMoves && hintMoves.length > 0) {
      hintMoves.forEach((h) => {
        drawArrow(ctx, h.from, h.to, '#4CAF50', 0.6)
        drawArrowOrderLabel(ctx, h.to, h.order)
      })
    } else if (bestMove) {
      drawArrow(ctx, bestMove.from, bestMove.to, '#4CAF50', 0.6) // Green for best move
    }
  }
}

function drawPalaceDiagonals(ctx: CanvasRenderingContext2D) {
  ctx.strokeStyle = skinStore.boardSkin.gridColor
  ctx.lineWidth = 2

  // Top palace (black)
  const topX = BOARD_PADDING + 3 * CELL_SIZE
  const topY = BOARD_PADDING
  ctx.beginPath()
  ctx.moveTo(topX, topY)
  ctx.lineTo(topX + 2 * CELL_SIZE, topY + 2 * CELL_SIZE)
  ctx.stroke()
  ctx.beginPath()
  ctx.moveTo(topX + 2 * CELL_SIZE, topY)
  ctx.lineTo(topX, topY + 2 * CELL_SIZE)
  ctx.stroke()

  // Bottom palace (red)
  const bottomX = BOARD_PADDING + 3 * CELL_SIZE
  const bottomY = BOARD_PADDING + 7 * CELL_SIZE
  ctx.beginPath()
  ctx.moveTo(bottomX, bottomY)
  ctx.lineTo(bottomX + 2 * CELL_SIZE, bottomY + 2 * CELL_SIZE)
  ctx.stroke()
  ctx.beginPath()
  ctx.moveTo(bottomX + 2 * CELL_SIZE, bottomY)
  ctx.lineTo(bottomX, bottomY + 2 * CELL_SIZE)
  ctx.stroke()
}

function drawHighlight(ctx: CanvasRenderingContext2D, pos: Position, color: string) {
  const x = BOARD_PADDING + pos.x * CELL_SIZE
  const y = BOARD_PADDING + pos.y * CELL_SIZE
  const size = PIECE_RADIUS + 1
  
  ctx.strokeStyle = color
  
  // Draw corner brackets for emphasis
  const cornerLength = 10
  ctx.lineWidth = 3
  
  // Top-left corner
  ctx.beginPath()
  ctx.moveTo(x - size + cornerLength, y - size)
  ctx.lineTo(x - size, y - size)
  ctx.lineTo(x - size, y - size + cornerLength)
  ctx.stroke()
  
  // Top-right corner
  ctx.beginPath()
  ctx.moveTo(x + size - cornerLength, y - size)
  ctx.lineTo(x + size, y - size)
  ctx.lineTo(x + size, y - size + cornerLength)
  ctx.stroke()
  
  // Bottom-left corner
  ctx.beginPath()
  ctx.moveTo(x - size, y + size - cornerLength)
  ctx.lineTo(x - size, y + size)
  ctx.lineTo(x - size + cornerLength, y + size)
  ctx.stroke()
  
  // Bottom-right corner
  ctx.beginPath()
  ctx.moveTo(x + size, y + size - cornerLength)
  ctx.lineTo(x + size, y + size)
  ctx.lineTo(x + size - cornerLength, y + size)
  ctx.stroke()
}

function drawLegalMoveIndicator(ctx: CanvasRenderingContext2D, pos: Position) {
  const x = BOARD_PADDING + pos.x * CELL_SIZE
  const y = BOARD_PADDING + pos.y * CELL_SIZE
  
  // Check if there's a piece at this position (capture) or empty square (move)
  const hasPiece = props.boardState.pieces[pos.y][pos.x] !== null
  
  ctx.globalAlpha = 0.5
  
  if (hasPiece) {
    // Draw a circle border for capture moves
    ctx.strokeStyle = '#4CAF50'
    ctx.lineWidth = 4
    ctx.beginPath()
    ctx.arc(x, y, PIECE_RADIUS + 8, 0, Math.PI * 2)
    ctx.stroke()
  } else {
    // Draw a filled circle for regular moves
    ctx.fillStyle = '#4CAF50'
    ctx.beginPath()
    ctx.arc(x, y, 8, 0, Math.PI * 2)
    ctx.fill()
  }
  
  ctx.globalAlpha = 1.0
}

function drawPiece(ctx: CanvasRenderingContext2D, piece: PieceType, pos: Position, isInCheck: boolean = false) {
  if (!piece) return

  const x = BOARD_PADDING + pos.x * CELL_SIZE
  const y = BOARD_PADDING + pos.y * CELL_SIZE
  const isRed = piece.startsWith('r-')
  
  // Get current piece skin colors
  const pieceSkin = skinStore.pieceSkin
  const borderColor = isRed ? pieceSkin.redColor : pieceSkin.blackColor

  // Drop shadow for depth
  ctx.shadowColor = 'rgba(0, 0, 0, 0.4)'
  ctx.shadowBlur = 6
  ctx.shadowOffsetX = 2
  ctx.shadowOffsetY = 2

  // Main circle background
  ctx.fillStyle = pieceSkin.pieceBg
  ctx.beginPath()
  ctx.arc(x, y, PIECE_RADIUS, 0, Math.PI * 2)
  ctx.fill()

  // Reset shadow for borders
  ctx.shadowColor = 'transparent'
  ctx.shadowBlur = 0
  ctx.shadowOffsetX = 0
  ctx.shadowOffsetY = 0

  // If king is in check, draw pulsing red glow
  if (isInCheck) {
    ctx.strokeStyle = '#FF0000'
    ctx.lineWidth = 5
    ctx.globalAlpha = 0.7
    ctx.beginPath()
    ctx.arc(x, y, PIECE_RADIUS + 4, 0, Math.PI * 2)
    ctx.stroke()
    ctx.globalAlpha = 1.0
  }

  // Outer colored border
  ctx.strokeStyle = borderColor
  ctx.lineWidth = 4
  ctx.beginPath()
  ctx.arc(x, y, PIECE_RADIUS, 0, Math.PI * 2)
  ctx.stroke()

  // Inner colored circle (1px)
  ctx.strokeStyle = borderColor
  ctx.lineWidth = 1
  ctx.beginPath()
  ctx.arc(x, y, PIECE_RADIUS - 6, 0, Math.PI * 2)
  ctx.stroke()

  // Draw piece text (same color as border)
  ctx.font = 'bold 32px "PingFang SC"'
  ctx.fillStyle = borderColor
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText(PIECE_NAMES[piece], x, y - 1)
}

/**
 * Draw an arrow from one position to another
 * Inspired by TChess BaseBoardRender.drawStepTips()
 */
function drawArrow(
  ctx: CanvasRenderingContext2D,
  from: Position,
  to: Position,
  color: string,
  alpha: number = 0.6
) {
  const x1 = BOARD_PADDING + from.x * CELL_SIZE
  const y1 = BOARD_PADDING + from.y * CELL_SIZE
  const x2 = BOARD_PADDING + to.x * CELL_SIZE
  const y2 = BOARD_PADDING + to.y * CELL_SIZE

  // Calculate the distance and angle
  const dx = x2 - x1
  const dy = y2 - y1
  const distance = Math.sqrt(dx * dx + dy * dy)
  const angle = Math.atan2(dy, dx)

  // Arrow dimensions (scaled to distance)
  const headLength = Math.min(25, distance * 0.3)
  const headWidth = 18
  const shaftWidth = 10

  ctx.save()
  ctx.globalAlpha = alpha
  ctx.fillStyle = color
  ctx.strokeStyle = color

  // Translate and rotate to draw arrow along the line
  ctx.translate(x1, y1)
  ctx.rotate(angle)

  // Draw arrow shape (shaft + head)
  // Start from origin, draw towards positive x-axis
  const shaftLength = distance - headLength

  ctx.beginPath()
  // Start at origin, go along shaft
  ctx.moveTo(0, -shaftWidth / 2)
  ctx.lineTo(shaftLength, -shaftWidth / 2)
  // Arrow head left side
  ctx.lineTo(shaftLength, -headWidth / 2)
  // Arrow tip
  ctx.lineTo(distance, 0)
  // Arrow head right side
  ctx.lineTo(shaftLength, headWidth / 2)
  ctx.lineTo(shaftLength, shaftWidth / 2)
  // Back along shaft
  ctx.lineTo(0, shaftWidth / 2)
  ctx.closePath()

  ctx.fill()

  // Add a subtle border for better visibility
  ctx.lineWidth = 1
  ctx.globalAlpha = alpha * 0.5
  ctx.stroke()

  ctx.restore()
}

/** Draw order number label at arrow destination (for multiple hint moves). */
function drawArrowOrderLabel(ctx: CanvasRenderingContext2D, to: Position, order: number) {
  const x = BOARD_PADDING + to.x * CELL_SIZE
  const y = BOARD_PADDING + to.y * CELL_SIZE
  const radius = 14
  ctx.save()
  ctx.fillStyle = '#4CAF50'
  ctx.strokeStyle = '#2E7D32'
  ctx.lineWidth = 2
  ctx.beginPath()
  ctx.arc(x, y, radius, 0, Math.PI * 2)
  ctx.fill()
  ctx.stroke()
  ctx.fillStyle = '#fff'
  ctx.font = 'bold 14px sans-serif'
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText(String(order), x, y)
  ctx.restore()
}

function getPositionFromClick(e: MouseEvent): Position | null {
  const canvas = canvasRef.value
  if (!canvas) return null

  const rect = canvas.getBoundingClientRect()
  const x = (e.clientX - rect.left) / scale.value
  const y = (e.clientY - rect.top) / scale.value

  const col = Math.round((x - BOARD_PADDING) / CELL_SIZE)
  const row = Math.round((y - BOARD_PADDING) / CELL_SIZE)

  if (col >= 0 && col <= 8 && row >= 0 && row <= 9) {
    return { x: col, y: row }
  }
  return null
}

function handleClick(e: MouseEvent) {
  const pos = getPositionFromClick(e)
  if (!pos) return

  // Don't allow moves if game has ended
  if (props.gameStatus === 'checkmate' || props.gameStatus === 'stalemate') {
    return
  }

  if (!selectedPos.value) {
    // Select a piece
    const piece = props.boardState.pieces[pos.y][pos.x]
    if (piece && piece.startsWith(props.boardState.currentSide.charAt(0))) {
      soundManager.playClick()
      selectedPos.value = pos
      
      // Calculate legal moves if setting is enabled
      if (settingsStore.showLegalMoves) {
        legalMoves.value = getLegalMoves(props.boardState.pieces, pos)
      }
    }
  } else {
    // Try to move
    if (pos.x === selectedPos.value.x && pos.y === selectedPos.value.y) {
      // Deselect
      soundManager.playClick()
      selectedPos.value = null
      legalMoves.value = []
    } else {
      // Validate move before emitting
      if (!canGo(props.boardState.pieces, selectedPos.value, pos)) {
        // Illegal move - silently ignore and clear selection
        selectedPos.value = null
        legalMoves.value = []
        return
      }

      // Check if move would leave king in check
      if (wouldLeaveInCheck(props.boardState.pieces, selectedPos.value, pos, props.boardState.currentSide)) {
        // Would leave king in check - silently ignore and clear selection
        selectedPos.value = null
        legalMoves.value = []
        return
      }

      // Move is legal
      soundManager.playMove()
      emit('move', selectedPos.value, pos)
      selectedPos.value = null
      legalMoves.value = []
      
      // Check game status after move will be applied
      // Note: The parent component should update gameStatus after applying the move
    }
  }
}

function updateScale() {
  const container = containerRef.value
  if (!container) return

  const containerWidth = container.clientWidth
  const containerHeight = container.clientHeight
  
  // Calculate scale to fit container while maintaining aspect ratio
  // Remove padding to maximize board size
  const scaleX = containerWidth / CANVAS_WIDTH
  const scaleY = containerHeight / CANVAS_HEIGHT
  scale.value = Math.min(scaleX, scaleY)
}

function redraw() {
  const canvas = canvasRef.value
  if (!canvas) return

  const ctx = canvas.getContext('2d')
  if (!ctx) return

  drawBoard(
    ctx,
    props.boardState,
    selectedPos.value,
    props.highlightedMove,
    props.bestMove,
    props.ponderMove,
    props.hintMoves ?? null,
    props.showArrows,
    legalMoves.value
  )
}

watch(
  () => [
    props.boardState,
    selectedPos.value,
    props.highlightedMove,
    props.bestMove,
    props.ponderMove,
    props.hintMoves,
    props.showArrows,
    props.gameStatus,
    legalMoves.value,
    settingsStore.showLegalMoves,
    skinStore.boardSkinId,
    skinStore.pieceSkinId
  ],
  redraw,
  { deep: true }
)

let resizeObserver: ResizeObserver | null = null
let observedElement: HTMLDivElement | null = null

onMounted(() => {
  updateScale()
  redraw()
  window.addEventListener('resize', updateScale)
  
  // Recalculate scale when container size changes (e.g. layout toggles)
  const container = containerRef.value
  if (container && typeof ResizeObserver !== 'undefined') {
    observedElement = container
    resizeObserver = new ResizeObserver(() => {
      updateScale()
    })
    resizeObserver.observe(container)
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', updateScale)
  if (resizeObserver && observedElement) {
    resizeObserver.unobserve(observedElement)
    resizeObserver = null
    observedElement = null
  }
})
</script>

<template>
  <div 
    ref="containerRef"
    class="chessboard-container"
  >
    <canvas
      ref="canvasRef"
      :width="CANVAS_WIDTH"
      :height="CANVAS_HEIGHT"
      class="chessboard-canvas"
      :style="{ transform: `scale(${scale})` }"
      @click="handleClick"
    />
  </div>
</template>

<style lang="scss" scoped>
.chessboard-container {
  width: 100%;
  height: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
  overflow: hidden;
}

.chessboard-canvas {
  cursor: pointer;
  border-radius: 4px;
  box-shadow: var(--shadow-md, 0 4px 12px rgba(0, 0, 0, 0.4));
  transform-origin: center center;
}
</style>
