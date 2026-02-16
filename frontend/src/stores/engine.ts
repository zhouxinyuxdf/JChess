import { defineStore } from 'pinia'
import { ref } from 'vue'
import { engineApi } from '@/api/engine'
import type { Position } from '@/types'
import { parseUciMove } from '@/utils/uciParser'

export const useEngineStore = defineStore('engine', () => {
  // Engine availability
  const isEngineAvailable = ref(false)
  
  // Engine play mode settings
  const enginePlaysRed = ref(false)
  const enginePlaysBlack = ref(false)
  const isThinking = ref(false)
  
  // Engine settings
  const thinkTime = ref(2000) // milliseconds
  const autoAnalyze = ref(false)
  
  // Last engine move for display
  const lastEngineMove = ref<{ from: Position; to: Position } | null>(null)
  const lastScore = ref<number | null>(null)

  // Check if engine should play for the current side
  function shouldEnginePlay(currentSide: 'red' | 'black'): boolean {
    if (currentSide === 'red') return enginePlaysRed.value
    return enginePlaysBlack.value
  }

  // Toggle engine playing as red
  function toggleEngineRed() {
    enginePlaysRed.value = !enginePlaysRed.value
    if (enginePlaysRed.value && enginePlaysBlack.value) {
      // If both are enabled, disable black (can only play one side at a time against human)
      // Or allow engine vs engine mode
    }
  }

  // Toggle engine playing as black
  function toggleEngineBlack() {
    enginePlaysBlack.value = !enginePlaysBlack.value
    if (enginePlaysBlack.value && enginePlaysRed.value) {
      // Allow engine vs engine mode
    }
  }

  // Reset engine mode
  function resetEngineMode() {
    enginePlaysRed.value = false
    enginePlaysBlack.value = false
    isThinking.value = false
    lastEngineMove.value = null
    lastScore.value = null
  }

  // Check engine status
  async function checkEngineStatus() {
    try {
      const status = await engineApi.getStatus()
      isEngineAvailable.value = status.available
    } catch {
      isEngineAvailable.value = false
    }
  }

  // Get engine move for current position
  async function getEngineMove(fen: string): Promise<{ from: Position; to: Position; score: number | null } | null> {
    if (!isEngineAvailable.value || isThinking.value) {
      return null
    }

    isThinking.value = true
    try {
      const result = await engineApi.getEngineMove(fen, thinkTime.value)
      
      if (result.bestMove) {
        const move = parseUciMove(result.bestMove)
        if (move) {
          lastEngineMove.value = move
          lastScore.value = result.score ?? (result.lines?.[0]?.score ?? null)
          return {
            ...move,
            score: lastScore.value
          }
        }
      }
      return null
    } catch (error) {
      console.error('Engine move failed:', error)
      return null
    } finally {
      isThinking.value = false
    }
  }

  // Stop current engine thinking
  function stopThinking() {
    if (isThinking.value) {
      engineApi.stopAnalysis()
      isThinking.value = false
    }
  }

  return {
    // State
    isEngineAvailable,
    enginePlaysRed,
    enginePlaysBlack,
    isThinking,
    thinkTime,
    autoAnalyze,
    lastEngineMove,
    lastScore,
    
    // Actions
    shouldEnginePlay,
    toggleEngineRed,
    toggleEngineBlack,
    resetEngineMode,
    checkEngineStatus,
    getEngineMove,
    stopThinking
  }
})
