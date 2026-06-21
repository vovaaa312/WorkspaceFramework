import { apiClient } from './client'
import type { ObjectDto, CreateObjectPayload } from '../types'

export const objectsApi = {
  list: (wsId: number, typeId: number, params?: { search?: string; sortField?: string; sortOrder?: 'asc' | 'desc' }) =>
    apiClient.get<ObjectDto[]>(`/workspaces/${wsId}/types/${typeId}/objects`, { params }),

  get: (wsId: number, typeId: number, objId: number) =>
    apiClient.get<ObjectDto>(`/workspaces/${wsId}/types/${typeId}/objects/${objId}`),

  create: (wsId: number, typeId: number, payload: CreateObjectPayload) =>
    apiClient.post<ObjectDto>(`/workspaces/${wsId}/types/${typeId}/objects`, payload),

  update: (wsId: number, typeId: number, objId: number, payload: CreateObjectPayload) =>
    apiClient.put<ObjectDto>(`/workspaces/${wsId}/types/${typeId}/objects/${objId}`, payload),

  delete: (wsId: number, typeId: number, objId: number) =>
    apiClient.delete(`/workspaces/${wsId}/types/${typeId}/objects/${objId}`),
}
