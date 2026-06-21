import { apiClient } from './client'
import type { AdminUserDto, AdminWorkspaceDto, AdminStatsDto, GlobalRole } from '../types'

export const adminApi = {
  getUsers: () => apiClient.get<AdminUserDto[]>('/admin/users'),
  updateUserRole: (id: number, globalRole: GlobalRole) =>
    apiClient.put<AdminUserDto>(`/admin/users/${id}/role`, { globalRole }),
  deleteUser: (id: number) => apiClient.delete(`/admin/users/${id}`),

  getWorkspaces: () => apiClient.get<AdminWorkspaceDto[]>('/admin/workspaces'),

  getStats: () => apiClient.get<AdminStatsDto>('/admin/stats'),
}
