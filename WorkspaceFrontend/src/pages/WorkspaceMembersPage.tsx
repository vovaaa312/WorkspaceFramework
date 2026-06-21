import { useState, type FormEvent } from 'react'
import { useParams, Link } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { workspacesApi } from '../api/workspaces'
import { Layout } from '../components/Layout'
import { DataTable, type Column } from '../components/DataTable'
import { useAuth } from '../contexts/AuthContext'
import type { MemberDto, WorkspaceDto, WorkspaceRole } from '../types'

const ROLES: WorkspaceRole[] = ['MEMBER', 'ADMIN', 'OWNER']

const ROLE_BADGE: Record<WorkspaceRole, string> = {
  OWNER: 'bg-indigo-100 text-indigo-700',
  ADMIN: 'bg-amber-100 text-amber-700',
  MEMBER: 'bg-gray-100 text-gray-600',
}

export function WorkspaceMembersPage() {
  const { id } = useParams<{ id: string }>()
  const workspaceId = Number(id)
  const qc = useQueryClient()
  const { email: currentEmail } = useAuth()

  const [showModal, setShowModal] = useState(false)
  const [inviteEmail, setInviteEmail] = useState('')
  const [inviteRole, setInviteRole] = useState<WorkspaceRole>('MEMBER')
  const [inviteError, setInviteError] = useState('')

  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState<WorkspaceRole | ''>('')

  const { data: members = [], isLoading } = useQuery({
    queryKey: ['members', workspaceId],
    queryFn: () => workspacesApi.getMembers(workspaceId).then((r) => r.data),
  })

  const myRole = members.find((m) => m.email === currentEmail)?.role
  const canManage = myRole === 'OWNER'

  const workspaces = qc.getQueryData<WorkspaceDto[]>(['workspaces'])
  const wsName = workspaces?.find((w) => w.id === workspaceId)?.name

  const filtered = members.filter((m) => {
    const matchesSearch = m.email.toLowerCase().includes(search.toLowerCase())
    const matchesRole = roleFilter === '' || m.role === roleFilter
    return matchesSearch && matchesRole
  })

  const inviteMutation = useMutation({
    mutationFn: () =>
      workspacesApi.sendInvitation(workspaceId, { email: inviteEmail.trim(), role: inviteRole }),
    onSuccess: () => {
      setInviteEmail('')
      setInviteRole('MEMBER')
      setInviteError('')
      setShowModal(false)
    },
    onError: (err: unknown) => {
      const status = (err as { response?: { status?: number } }).response?.status
      if (status === 409) setInviteError('Already invited or already a member')
      else if (status === 404) setInviteError('User not found — they must register first')
      else if (status === 403) setInviteError('Only the owner can send invitations')
      else setInviteError('Failed to send invitation')
    },
  })

  const updateRoleMutation = useMutation({
    mutationFn: ({ userId, role }: { userId: number; role: WorkspaceRole }) =>
      workspacesApi.updateMemberRole(workspaceId, userId, { role }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['members', workspaceId] }),
  })

  const removeMutation = useMutation({
    mutationFn: (userId: number) => workspacesApi.removeMember(workspaceId, userId),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['members', workspaceId] }),
  })

  const columns: Column<MemberDto>[] = [
    {
      key: 'member',
      header: 'Member',
      render: (member) => (
        <div className="flex items-center gap-3 min-w-0">
          <div className="w-8 h-8 shrink-0 rounded-full bg-indigo-100 flex items-center justify-center text-indigo-700 text-xs font-bold uppercase">
            {member.email[0]}
          </div>
          <span className="text-sm text-gray-800 truncate">
            {member.email}
            {member.email === currentEmail && (
              <span className="ml-1.5 text-xs text-gray-400">(you)</span>
            )}
          </span>
        </div>
      ),
    },
    {
      key: 'role',
      header: 'Role',
      width: '160px',
      render: (member) =>
        canManage && member.role !== 'OWNER' ? (
          <select
            value={member.role}
            onChange={(e) =>
              updateRoleMutation.mutate({ userId: member.userId, role: e.target.value as WorkspaceRole })
            }
            className="border border-gray-200 rounded-lg px-2 py-1 text-xs w-full focus:outline-none focus:ring-1 focus:ring-indigo-500"
          >
            {ROLES.filter((r) => r !== 'OWNER').map((r) => (
              <option key={r} value={r}>{r}</option>
            ))}
          </select>
        ) : (
          <span className={`inline-block text-xs px-2.5 py-1 rounded-full font-medium ${ROLE_BADGE[member.role]}`}>
            {member.role}
          </span>
        ),
    },
    {
      key: 'actions',
      header: 'Actions',
      width: '72px',
      align: 'right',
      render: (member) =>
        canManage && member.role !== 'OWNER' ? (
          <button
            onClick={() => removeMutation.mutate(member.userId)}
            disabled={removeMutation.isPending}
            className="text-xs text-red-500 hover:text-red-700 disabled:opacity-40 transition-colors"
          >
            Remove
          </button>
        ) : null,
    },
  ]

  function handleInvite(e: FormEvent) {
    e.preventDefault()
    if (!inviteEmail.trim()) return
    setInviteError('')
    inviteMutation.mutate()
  }

  function openModal() {
    setInviteEmail('')
    setInviteRole('MEMBER')
    setInviteError('')
    setShowModal(true)
  }

  return (
    <Layout>
      {/* Page header */}
      <div className="flex items-center justify-between mb-5">
        <div>
          <Link to="/workspaces" className="text-sm text-indigo-600 hover:underline">
            ← Back to workspaces
          </Link>
          <h1 className="text-xl font-semibold text-gray-900 mt-1">
            {wsName ?? `Workspace #${workspaceId}`}
            <span className="ml-2 text-base font-normal text-gray-400">
              ({members.length} {members.length === 1 ? 'member' : 'members'})
            </span>
          </h1>
        </div>
        {canManage && (
          <button
            onClick={openModal}
            className="bg-indigo-600 text-white rounded-lg px-4 py-2 text-sm font-medium hover:bg-indigo-700 transition-colors"
          >
            + Invite member
          </button>
        )}
      </div>

      {/* Two-column layout */}
      <div className="flex gap-4 items-start">
        {/* Left: filter panel */}
        <aside className="w-48 shrink-0 bg-white border border-gray-200 rounded-xl p-4 space-y-5">
          <p className="text-xs font-semibold text-gray-400 uppercase tracking-wide">Filters</p>

          <div>
            <p className="text-xs font-medium text-gray-500 mb-1.5">Search</p>
            <div className="relative">
              <svg
                className="absolute left-2.5 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-gray-400 pointer-events-none"
                fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}
              >
                <path strokeLinecap="round" strokeLinejoin="round" d="M21 21l-4.35-4.35M17 11A6 6 0 1 1 5 11a6 6 0 0 1 12 0z" />
              </svg>
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Find..."
                className="w-full border border-gray-200 rounded-lg pl-8 pr-3 py-1.5 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
              />
            </div>
          </div>

          <div>
            <p className="text-xs font-medium text-gray-500 mb-1.5">Role</p>
            <div className="space-y-0.5">
              {ROLES.map((r) => (
                <button
                  key={r}
                  type="button"
                  onClick={() => setRoleFilter(roleFilter === r ? '' : r)}
                  className={`w-full text-left text-sm px-3 py-1.5 rounded-lg transition-colors ${
                    roleFilter === r
                      ? 'bg-indigo-50 text-indigo-700 font-medium'
                      : 'text-gray-600 hover:bg-gray-50'
                  }`}
                >
                  {r}
                </button>
              ))}
              {roleFilter !== '' && (
                <button
                  type="button"
                  onClick={() => setRoleFilter('')}
                  className="w-full text-left text-xs px-3 py-1 text-gray-400 hover:text-gray-600 transition-colors"
                >
                  Clear filter
                </button>
              )}
            </div>
          </div>
        </aside>

        {/* Right: table */}
        <div className="flex-1 min-w-0">
          <DataTable
            columns={columns}
            data={filtered}
            rowKey={(m) => m.userId}
            isLoading={isLoading}
            emptyMessage="No members found."
          />
        </div>
      </div>

      {/* Invite modal */}
      {showModal && (
        <div
          className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50"
          onClick={() => setShowModal(false)}
        >
          <div
            className="bg-white rounded-2xl shadow-xl p-6 w-full max-w-md mx-4"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between mb-5">
              <h2 className="text-base font-semibold text-gray-900">Invite member</h2>
              <button
                onClick={() => setShowModal(false)}
                className="text-gray-400 hover:text-gray-600 transition-colors text-lg leading-none"
              >
                ✕
              </button>
            </div>
            <form onSubmit={handleInvite} className="space-y-4">
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1.5">Email address</label>
                <input
                  type="email"
                  placeholder="user@example.com"
                  value={inviteEmail}
                  onChange={(e) => { setInviteEmail(e.target.value); setInviteError('') }}
                  required
                  autoFocus
                  className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-gray-500 mb-1.5">Role</label>
                <select
                  value={inviteRole}
                  onChange={(e) => setInviteRole(e.target.value as WorkspaceRole)}
                  className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                >
                  {ROLES.map((r) => <option key={r} value={r}>{r}</option>)}
                </select>
              </div>
              {inviteError && <p className="text-xs text-red-500">{inviteError}</p>}
              <div className="flex gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => setShowModal(false)}
                  className="flex-1 border border-gray-300 text-gray-600 rounded-lg px-4 py-2 text-sm font-medium hover:border-gray-400 transition-colors"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={inviteMutation.isPending}
                  className="flex-1 bg-indigo-600 text-white rounded-lg px-4 py-2 text-sm font-medium hover:bg-indigo-700 disabled:opacity-50 transition-colors"
                >
                  {inviteMutation.isPending ? 'Sending…' : 'Send invite'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </Layout>
  )
}
