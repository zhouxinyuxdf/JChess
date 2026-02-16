import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Game, PageResponse } from '@/types'
import { gameApi } from '@/api/game'

export const useLibraryStore = defineStore('library', () => {
  const games = ref<Game[]>([])
  const loading = ref(false)
  const pagination = ref({
    page: 1,
    limit: 20,
    total: 0,
    totalPages: 0
  })
  const filters = ref({
    keyword: ''
  })

  async function loadGames(page = 1) {
    loading.value = true
    try {
      let response: PageResponse<Game>
      if (filters.value.keyword) {
        response = await gameApi.searchGames(
          filters.value.keyword,
          null,
          page,
          pagination.value.limit
        )
      } else {
        response = await gameApi.listGames(page, pagination.value.limit)
      }
      games.value = response.items
      pagination.value = {
        page: response.page,
        limit: response.limit,
        total: response.total,
        totalPages: response.totalPages
      }
    } finally {
      loading.value = false
    }
  }

  function setFilters(keyword: string) {
    filters.value = { keyword }
    loadGames(1)
  }

  function clearFilters() {
    filters.value = { keyword: '' }
    loadGames(1)
  }

  async function deleteGame(gameId: number) {
    await gameApi.deleteGame(gameId)
    await loadGames(pagination.value.page)
  }

  return {
    games,
    loading,
    pagination,
    filters,
    loadGames,
    setFilters,
    clearFilters,
    deleteGame
  }
})
