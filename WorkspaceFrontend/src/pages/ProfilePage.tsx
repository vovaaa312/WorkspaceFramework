import { useState, type FormEvent } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { profileApi } from '../api/profile'
import { Layout } from '../components/Layout'
import { useAuth } from '../contexts/AuthContext'

export function ProfilePage() {
  const { login } = useAuth()
  const qc = useQueryClient()

  const [newEmail, setNewEmail] = useState('')
  const [emailPassword, setEmailPassword] = useState('')
  const [emailError, setEmailError] = useState('')
  const [emailSuccess, setEmailSuccess] = useState('')

  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [passwordError, setPasswordError] = useState('')
  const [passwordSuccess, setPasswordSuccess] = useState('')

  const { data: profile, isLoading } = useQuery({
    queryKey: ['profile'],
    queryFn: () => profileApi.get().then((r) => r.data),
  })

  const emailMutation = useMutation({
    mutationFn: () => profileApi.updateEmail({ newEmail: newEmail.trim(), password: emailPassword }),
    onSuccess: (res) => {
      const newToken = res.headers['x-new-token']
      if (newToken) login(newToken)
      qc.invalidateQueries({ queryKey: ['profile'] })
      setNewEmail('')
      setEmailPassword('')
      setEmailError('')
      setEmailSuccess('Email updated successfully.')
    },
    onError: (err: unknown) => {
      const msg = (err as { response?: { data?: { detail?: string } } }).response?.data?.detail
      setEmailError(msg ?? 'Failed to update email')
      setEmailSuccess('')
    },
  })

  const passwordMutation = useMutation({
    mutationFn: () => profileApi.updatePassword({ currentPassword, newPassword }),
    onSuccess: () => {
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
      setPasswordError('')
      setPasswordSuccess('Password updated successfully.')
    },
    onError: (err: unknown) => {
      const msg = (err as { response?: { data?: { detail?: string } } }).response?.data?.detail
      setPasswordError(msg ?? 'Failed to update password')
      setPasswordSuccess('')
    },
  })

  function handleEmailSubmit(e: FormEvent) {
    e.preventDefault()
    setEmailError('')
    setEmailSuccess('')
    emailMutation.mutate()
  }

  function handlePasswordSubmit(e: FormEvent) {
    e.preventDefault()
    setPasswordError('')
    setPasswordSuccess('')
    if (newPassword !== confirmPassword) {
      setPasswordError('Passwords do not match')
      return
    }
    passwordMutation.mutate()
  }

  return (
    <Layout>
      <h1 className="text-xl font-semibold text-gray-900 mb-6">Profile</h1>

      {isLoading && <p className="text-sm text-gray-500">Loading…</p>}

      {profile && (
        <div className="space-y-5 max-w-lg">
          {/* Current info */}
          <div className="bg-white border border-gray-200 rounded-xl p-5">
            <p className="text-xs font-semibold text-gray-400 uppercase tracking-wide mb-3">Account info</p>
            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-sm text-gray-500">Email</span>
                <span className="text-sm font-medium text-gray-900">{profile.email}</span>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-sm text-gray-500">Role</span>
                <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${
                  profile.globalRole === 'SUPER_ADMIN'
                    ? 'bg-purple-100 text-purple-700'
                    : 'bg-gray-100 text-gray-600'
                }`}>
                  {profile.globalRole === 'SUPER_ADMIN' ? 'Super Admin' : 'User'}
                </span>
              </div>
              <div className="flex items-center justify-between">
                <span className="text-sm text-gray-500">Member since</span>
                <span className="text-sm text-gray-700">{new Date(profile.createdAt).toLocaleDateString()}</span>
              </div>
            </div>
          </div>

          {/* Change email */}
          <div className="bg-white border border-gray-200 rounded-xl p-5">
            <p className="text-xs font-semibold text-gray-400 uppercase tracking-wide mb-4">Change email</p>
            <form onSubmit={handleEmailSubmit} className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1.5">New email</label>
                <input
                  type="email"
                  value={newEmail}
                  onChange={(e) => setNewEmail(e.target.value)}
                  required
                  placeholder="new@example.com"
                  className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1.5">Current password</label>
                <input
                  type="password"
                  value={emailPassword}
                  onChange={(e) => setEmailPassword(e.target.value)}
                  required
                  placeholder="Confirm with your password"
                  className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
              </div>
              {emailError && <p className="text-xs text-red-500">{emailError}</p>}
              {emailSuccess && <p className="text-xs text-green-600">{emailSuccess}</p>}
              <button
                type="submit"
                disabled={emailMutation.isPending}
                className="bg-indigo-600 text-white rounded-lg px-4 py-2 text-sm font-medium hover:bg-indigo-700 disabled:opacity-50 transition-colors"
              >
                {emailMutation.isPending ? 'Saving…' : 'Update email'}
              </button>
            </form>
          </div>

          {/* Change password */}
          <div className="bg-white border border-gray-200 rounded-xl p-5">
            <p className="text-xs font-semibold text-gray-400 uppercase tracking-wide mb-4">Change password</p>
            <form onSubmit={handlePasswordSubmit} className="space-y-3">
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1.5">Current password</label>
                <input
                  type="password"
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  required
                  className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1.5">New password</label>
                <input
                  type="password"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  required
                  minLength={8}
                  placeholder="Min. 8 characters"
                  className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1.5">Confirm new password</label>
                <input
                  type="password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  required
                  className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
              </div>
              {passwordError && <p className="text-xs text-red-500">{passwordError}</p>}
              {passwordSuccess && <p className="text-xs text-green-600">{passwordSuccess}</p>}
              <button
                type="submit"
                disabled={passwordMutation.isPending}
                className="bg-indigo-600 text-white rounded-lg px-4 py-2 text-sm font-medium hover:bg-indigo-700 disabled:opacity-50 transition-colors"
              >
                {passwordMutation.isPending ? 'Saving…' : 'Update password'}
              </button>
            </form>
          </div>
        </div>
      )}
    </Layout>
  )
}
