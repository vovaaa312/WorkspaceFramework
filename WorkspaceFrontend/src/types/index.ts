export type WorkspaceRole = 'MEMBER' | 'ADMIN' | 'OWNER'

export interface AuthResponse {
  token: string
}

export interface WorkspaceDto {
  id: number
  name: string
  description: string | null
  ownerId: number
  myRole: WorkspaceRole
  createdAt: string
}

export interface MemberDto {
  userId: number
  email: string
  role: WorkspaceRole
}

export interface CreateWorkspacePayload {
  name: string
  description: string | null
}

export interface InviteMemberPayload {
  email: string
  role: WorkspaceRole
}

export interface UpdateMemberRolePayload {
  role: WorkspaceRole
}

export type InvitationStatus = 'PENDING' | 'ACCEPTED' | 'DECLINED'

export interface InvitationDto {
  id: number
  workspaceId: number
  workspaceName: string
  inviterEmail: string
  role: WorkspaceRole
  status: InvitationStatus
  createdAt: string
}
