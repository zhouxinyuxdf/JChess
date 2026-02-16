import api from './index'
import type { Tag, ApiResponse } from '@/types'

export interface CreateTagRequest {
  name: string
  color?: string
}

export const tagApi = {
  async listTags(): Promise<Tag[]> {
    const response = await api.get<ApiResponse<Tag[]>>('/tags')
    return response.data.data
  },

  async getTag(id: number): Promise<Tag> {
    const response = await api.get<ApiResponse<Tag>>(`/tags/${id}`)
    return response.data.data
  },

  async createTag(data: CreateTagRequest): Promise<Tag> {
    const response = await api.post<ApiResponse<Tag>>('/tags', data)
    return response.data.data
  },

  async updateTag(id: number, data: CreateTagRequest): Promise<Tag> {
    const response = await api.put<ApiResponse<Tag>>(`/tags/${id}`, data)
    return response.data.data
  },

  async deleteTag(id: number): Promise<void> {
    await api.delete(`/tags/${id}`)
  }
}
