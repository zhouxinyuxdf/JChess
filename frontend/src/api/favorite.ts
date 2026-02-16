import api from './index'
import type { Game, PageResponse, ApiResponse } from '@/types'

export const favoriteApi = {
  async listFavorites(page = 1, limit = 20): Promise<PageResponse<Game>> {
    const response = await api.get<ApiResponse<PageResponse<Game>>>('/favorites', {
      params: { page, limit }
    })
    return response.data.data
  },

  async addFavorite(gameId: number): Promise<void> {
    await api.post(`/favorites/${gameId}`)
  },

  async removeFavorite(gameId: number): Promise<void> {
    await api.delete(`/favorites/${gameId}`)
  }
}
