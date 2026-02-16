import api from './index'
import type { Game, PageResponse, ApiResponse } from '@/types'

export interface CreateGameRequest {
  title?: string
  redPlayer?: string
  blackPlayer?: string
  event?: string
  gameDate?: string
  result?: string
  comment?: string
  gameData: string
  isPublic?: boolean
  tagIds?: number[]
}

export const gameApi = {
  async listGames(page = 1, limit = 20): Promise<PageResponse<Game>> {
    const response = await api.get<ApiResponse<PageResponse<Game>>>('/games', {
      params: { page, limit }
    })
    return response.data.data
  },

  async searchGames(
    keyword?: string,
    tagId?: number | null,
    page = 1,
    limit = 20
  ): Promise<PageResponse<Game>> {
    const response = await api.get<ApiResponse<PageResponse<Game>>>('/games/search', {
      params: { keyword, tagId, page, limit }
    })
    return response.data.data
  },

  async getGame(id: number): Promise<Game> {
    const response = await api.get<ApiResponse<Game>>(`/games/${id}`)
    return response.data.data
  },

  async createGame(data: CreateGameRequest): Promise<Game> {
    const response = await api.post<ApiResponse<Game>>('/games', data)
    return response.data.data
  },

  async updateGame(id: number, data: CreateGameRequest): Promise<Game> {
    const response = await api.put<ApiResponse<Game>>(`/games/${id}`, data)
    return response.data.data
  },

  async deleteGame(id: number): Promise<void> {
    await api.delete(`/games/${id}`)
  }
}
