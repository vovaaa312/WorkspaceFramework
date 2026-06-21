import { apiClient } from './client'
import type { ProfileDto } from '../types'

export const profileApi = {
  get: () => apiClient.get<ProfileDto>('/profile'),

  updateEmail: (payload: { newEmail: string; password: string }) =>
    apiClient.put<ProfileDto>('/profile/email', payload),

  updatePassword: (payload: { currentPassword: string; newPassword: string }) =>
    apiClient.put<void>('/profile/password', payload),
}
