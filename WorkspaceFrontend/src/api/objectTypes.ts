import { apiClient } from './client'
import type { ObjectTypeDto, CreateObjectTypePayload } from '../types'

export const objectTypesApi = {
  list: (wsId: number) =>
    apiClient.get<ObjectTypeDto[]>(`/workspaces/${wsId}/types`),

  get: (wsId: number, typeId: number) =>
    apiClient.get<ObjectTypeDto>(`/workspaces/${wsId}/types/${typeId}`),

  create: (wsId: number, payload: CreateObjectTypePayload) =>
    apiClient.post<ObjectTypeDto>(`/workspaces/${wsId}/types`, payload),

  update: (wsId: number, typeId: number, payload: CreateObjectTypePayload) =>
    apiClient.put<ObjectTypeDto>(`/workspaces/${wsId}/types/${typeId}`, payload),

  delete: (wsId: number, typeId: number) =>
    apiClient.delete(`/workspaces/${wsId}/types/${typeId}`),
}
