import { apiClient } from './client'
import type {
  WorkspaceDto,
  MemberDto,
  InvitationDto,
  CreateWorkspacePayload,
  InviteMemberPayload,
  UpdateMemberRolePayload,
} from '../types'

export const workspacesApi = {
  list: () => apiClient.get<WorkspaceDto[]>('/workspaces'),

  create: (payload: CreateWorkspacePayload) =>
    apiClient.post<WorkspaceDto>('/workspaces', payload),

  delete: (id: number) => apiClient.delete(`/workspaces/${id}`),

  getMembers: (workspaceId: number) =>
    apiClient.get<MemberDto[]>(`/workspaces/${workspaceId}/members`),

  sendInvitation: (workspaceId: number, payload: InviteMemberPayload) =>
    apiClient.post<InvitationDto>(`/workspaces/${workspaceId}/invitations`, payload),

  updateMemberRole: (workspaceId: number, userId: number, payload: UpdateMemberRolePayload) =>
    apiClient.put<MemberDto>(`/workspaces/${workspaceId}/members/${userId}`, payload),

  removeMember: (workspaceId: number, userId: number) =>
    apiClient.delete(`/workspaces/${workspaceId}/members/${userId}`),
}
