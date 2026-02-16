import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { GameData, GameInfo, MoveNode, BoardState, Move } from '@/types'
import { MoveTree } from '@/utils/moveTree'

export interface ScorePoint {
  moveNumber: number
  score: number
  notation?: string
}

export const useGameStore = defineStore('game', () => {
  const moveTree = ref<MoveTree>(new MoveTree())
  const currentNodeId = ref<string>('root')
  const gameInfo = ref<GameInfo>({
    title: '新棋谱',
    redPlayer: '',
    blackPlayer: '',
    date: new Date().toISOString().split('T')[0],
    result: ''
  })
  const isDirty = ref(false)
  const currentGameId = ref<number | null>(null)
  
  // Score history for trending chart
  const scoreHistory = ref<ScorePoint[]>([])

  const currentNode = computed<MoveNode>(() => moveTree.value.getCurrentNode())
  const currentPosition = computed<BoardState>(() => currentNode.value.position)
  const currentSide = computed(() => currentPosition.value.currentSide)
  const mainLine = computed(() => moveTree.value.getMainLine())
  const currentLine = computed(() => moveTree.value.getCurrentLine())

  function newGame() {
    moveTree.value = new MoveTree()
    currentNodeId.value = 'root'
    gameInfo.value = {
      title: '新棋谱',
      redPlayer: '',
      blackPlayer: '',
      date: new Date().toISOString().split('T')[0],
      result: ''
    }
    isDirty.value = false
    currentGameId.value = null
    scoreHistory.value = []
  }

  function loadGame(data: GameData, gameId?: number) {
    moveTree.value = MoveTree.fromJSON(data)
    currentNodeId.value = data.currentNodeId
    gameInfo.value = { ...data.info, result: data.info.result ?? '' }
    isDirty.value = false
    currentGameId.value = gameId ?? null
  }

  function makeMove(move: Move) {
    moveTree.value.addMove(move)
    currentNodeId.value = moveTree.value.getCurrentNode().id
    isDirty.value = true
  }

  function goToNode(nodeId: string) {
    if (moveTree.value.goToNode(nodeId)) {
      currentNodeId.value = nodeId
    }
  }

  function goBack() {
    if (moveTree.value.goBack()) {
      currentNodeId.value = moveTree.value.getCurrentNode().id
    }
  }

  function goForward(childIndex = 0) {
    if (moveTree.value.goForward(childIndex)) {
      currentNodeId.value = moveTree.value.getCurrentNode().id
    }
  }

  function goToStart() {
    moveTree.value.goToStart()
    currentNodeId.value = 'root'
  }

  function goToEnd() {
    moveTree.value.goToEnd()
    currentNodeId.value = moveTree.value.getCurrentNode().id
  }

  function updateComment(comment: string) {
    moveTree.value.updateComment(currentNodeId.value, comment)
    isDirty.value = true
  }

  function deleteCurrentBranch() {
    if (moveTree.value.deleteNode(currentNodeId.value)) {
      currentNodeId.value = moveTree.value.getCurrentNode().id
      isDirty.value = true
    }
  }

  function toJSON(): GameData {
    const data = moveTree.value.toJSON()
    data.info = gameInfo.value
    return data
  }

  // Score history management for trending chart
  function addScore(moveNumber: number, score: number, notation?: string) {
    // Clamp score to [-1000, 1000] range like TChess
    const clampedScore = Math.max(-1000, Math.min(1000, score))
    
    // Check if we already have a score for this move number
    const existingIndex = scoreHistory.value.findIndex(s => s.moveNumber === moveNumber)
    if (existingIndex >= 0) {
      // Update existing score
      scoreHistory.value[existingIndex] = { moveNumber, score: clampedScore, notation }
    } else {
      // Add new score and keep sorted
      scoreHistory.value.push({ moveNumber, score: clampedScore, notation })
      scoreHistory.value.sort((a, b) => a.moveNumber - b.moveNumber)
    }
  }

  function clearScoreHistory() {
    scoreHistory.value = []
  }

  // Get current move number based on position in tree
  const currentMoveNumber = computed(() => {
    return currentLine.value.length
  })

  return {
    moveTree,
    currentNodeId,
    gameInfo,
    isDirty,
    currentGameId,
    currentNode,
    currentPosition,
    currentSide,
    mainLine,
    currentLine,
    scoreHistory,
    currentMoveNumber,
    newGame,
    loadGame,
    makeMove,
    goToNode,
    goBack,
    goForward,
    goToStart,
    goToEnd,
    updateComment,
    deleteCurrentBranch,
    toJSON,
    addScore,
    clearScoreHistory
  }
})
