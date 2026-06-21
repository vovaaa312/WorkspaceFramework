import { apiClient } from './client'
import type { InvitationDto } from '../types'

export const invitationsApi = {
  getPending: () => apiClient.get<InvitationDto[]>('/invitations'),
  accept: (id: number) => apiClient.post(`/invitations/${id}/accept`),
  decline: (id: number) => apiClient.post(`/invitations/${id}/decline`),
}
