import api from './index'
import type { ApiResponse, AnalysisResult } from '@/types'

export const engineApi = {
  async getStatus(): Promise<{ available: boolean; engine: string }> {
    const response = await api.get<ApiResponse<{ available: boolean; engine: string }>>('/engine/status')
    return response.data.data
  },

  async analyze(
    fen: string,
    depth = 20,
    multiPv = 3,
    gameId?: number,
    threads?: number,
    hash?: number,
    showWDL?: boolean
  ): Promise<AnalysisResult> {
    const response = await api.post<ApiResponse<AnalysisResult>>('/engine/analyze', null, {
      params: { fen, depth, multiPv, gameId, threads, hash, showWDL }
    })
    return response.data.data
  },

  async stopAnalysis(): Promise<void> {
    await api.post('/engine/stop')
  },

  /**
   * Get engine move for human vs engine mode
   */
  async getEngineMove(
    fen: string,
    thinkTime = 2000
  ): Promise<AnalysisResult> {
    const response = await api.post<ApiResponse<AnalysisResult>>('/engine/play', null, {
      params: { fen, thinkTime }
    })
    return response.data.data
  }
}
