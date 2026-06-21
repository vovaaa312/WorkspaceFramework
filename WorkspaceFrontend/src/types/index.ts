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

// --- Phase 2: Custom types ---

export type FieldType = 'TEXT' | 'NUMBER' | 'DATE' | 'BOOLEAN' | 'SELECT' | 'RELATION'

export interface FieldDefinitionDto {
  id?: number
  name: string
  label: string
  fieldType: FieldType
  required: boolean
  position: number
  options?: { values?: string[] } | null
}

export interface ObjectTypeDto {
  id: number
  workspaceId: number
  name: string
  icon: string | null
  createdAt: string
  fields: FieldDefinitionDto[]
}

export interface ObjectDto {
  id: number
  objectTypeId: number
  workspaceId: number
  data: Record<string, unknown>
  createdAt: string
  updatedAt: string
}

export interface CreateObjectTypePayload {
  name: string
  icon?: string | null
  fields: FieldDefinitionDto[]
}

export interface CreateObjectPayload {
  data: Record<string, unknown>
}

// --- Phase 3: Profile + Admin ---

export type GlobalRole = 'USER' | 'SUPER_ADMIN'

export interface ProfileDto {
  id: number
  email: string
  globalRole: GlobalRole
  createdAt: string
}

export interface AdminUserDto {
  id: number
  email: string
  globalRole: GlobalRole
  enabled: boolean
  createdAt: string
}

export interface AdminWorkspaceDto {
  id: number
  name: string
  ownerEmail: string
  memberCount: number
  createdAt: string
}

export interface AdminStatsDto {
  users: number
  workspaces: number
}

export interface InvitationDto {
  id: number
  workspaceId: number
  workspaceName: string
  inviterEmail: string
  role: WorkspaceRole
  status: InvitationStatus
  createdAt: string
}
