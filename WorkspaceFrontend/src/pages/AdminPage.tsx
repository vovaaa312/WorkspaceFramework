import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { adminApi } from '../api/admin'
import { workspacesApi } from '../api/workspaces'
import { objectTypesApi } from '../api/objectTypes'
import { Layout } from '../components/Layout'
import { DataTable, type Column } from '../components/DataTable'
import { useAuth } from '../contexts/AuthContext'
import type { AdminUserDto, AdminWorkspaceDto, GlobalRole, MemberDto, ObjectTypeDto } from '../types'

type Tab = 'users' | 'workspaces'

const ROLE_OPTIONS: GlobalRole[] = ['USER', 'SUPER_ADMIN']

const ROLE_BADGE: Record<string, string> = {
  OWNER: 'bg-indigo-100 text-indigo-700',
  ADMIN: 'bg-amber-100 text-amber-700',
  MEMBER: 'bg-gray-100 text-gray-600',
}

function WorkspaceDetail({ wsId }: { wsId: number }) {
  const { data: members = [], isLoading: mLoading } = useQuery({
    queryKey: ['admin', 'ws-members', wsId],
    queryFn: () => workspacesApi.getMembers(wsId).then((r) => r.data),
  })
  const { data: types = [], isLoading: tLoading } = useQuery({
    queryKey: ['admin', 'ws-types', wsId],
    queryFn: () => objectTypesApi.list(wsId).then((r) => r.data),
  })

  if (mLoading || tLoading) {
    return <p className="text-xs text-gray-400 px-1 py-3">Loading…</p>
  }

  return (
    <div className="grid grid-cols-2 gap-6 py-4 px-2">
      {/* Members */}
      <div>
        <p className="text-xs font-semibold text-gray-400 uppercase tracking-wide mb-2">
          Members ({members.length})
        </p>
        {members.length === 0 ? (
          <p className="text-xs text-gray-400">No members</p>
        ) : (
          <div className="space-y-1.5">
            {members.map((m: MemberDto) => (
              <div key={m.userId} className="flex items-center justify-between">
                <span className="text-sm text-gray-700">{m.email}</span>
                <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${ROLE_BADGE[m.role]}`}>
                  {m.role}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Object types */}
      <div>
        <p className="text-xs font-semibold text-gray-400 uppercase tracking-wide mb-2">
          Object types ({types.length})
        </p>
        {types.length === 0 ? (
          <p className="text-xs text-gray-400">No types defined</p>
        ) : (
          <div className="space-y-3">
            {types.map((t: ObjectTypeDto) => (
              <div key={t.id}>
                <div className="flex items-center gap-1.5 mb-1">
                  {t.icon && <span>{t.icon}</span>}
                  <span className="text-sm font-medium text-gray-800">{t.name}</span>
                  <span className="text-xs text-gray-400 ml-1">
                    {t.fields.length} {t.fields.length === 1 ? 'field' : 'fields'}
                  </span>
                </div>
                {t.fields.length > 0 && (
                  <div className="ml-2 space-y-0.5">
                    {t.fields.map((f) => (
                      <div key={f.name} className="flex items-center gap-2">
                        <span className="text-xs text-gray-600">{f.label}</span>
                        <span className="text-[10px] px-1.5 py-0.5 rounded bg-gray-100 text-gray-400 font-mono">
                          {f.fieldType}
                        </span>
                        {f.required && (
                          <span className="text-[10px] text-red-400">required</span>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}

export function AdminPage() {
  const [tab, setTab] = useState<Tab>('users')
  const [confirmDelete, setConfirmDelete] = useState<number | null>(null)
  const [expandedWsId, setExpandedWsId] = useState<number | null>(null)
  const qc = useQueryClient()
  const { email: currentEmail } = useAuth()

  const { data: stats } = useQuery({
    queryKey: ['admin', 'stats'],
    queryFn: () => adminApi.getStats().then((r) => r.data),
  })

  const { data: users = [], isLoading: usersLoading } = useQuery({
    queryKey: ['admin', 'users'],
    queryFn: () => adminApi.getUsers().then((r) => r.data),
    enabled: tab === 'users',
  })

  const { data: workspaces = [], isLoading: wsLoading } = useQuery({
    queryKey: ['admin', 'workspaces'],
    queryFn: () => adminApi.getWorkspaces().then((r) => r.data),
    enabled: tab === 'workspaces',
  })

  const updateRoleMutation = useMutation({
    mutationFn: ({ id, role }: { id: number; role: GlobalRole }) => adminApi.updateUserRole(id, role),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['admin', 'users'] }),
  })

  const deleteUserMutation = useMutation({
    mutationFn: (id: number) => adminApi.deleteUser(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['admin', 'users'] })
      qc.invalidateQueries({ queryKey: ['admin', 'stats'] })
      setConfirmDelete(null)
    },
  })

  const userColumns: Column<AdminUserDto>[] = [
    {
      key: 'email',
      header: 'Email',
      render: (u) => (
        <span className="text-sm text-gray-900">
          {u.email}
          {u.email === currentEmail && (
            <span className="ml-2 text-xs text-gray-400">(you)</span>
          )}
        </span>
      ),
    },
    {
      key: 'globalRole',
      header: 'Role',
      width: '160px',
      render: (u) => {
        const isSelf = u.email === currentEmail
        return isSelf ? (
          <span className="text-xs px-2 py-1 rounded-lg bg-purple-50 text-purple-700 font-medium">
            Super Admin
          </span>
        ) : (
          <select
            value={u.globalRole}
            onChange={(e) => updateRoleMutation.mutate({ id: u.id, role: e.target.value as GlobalRole })}
            disabled={updateRoleMutation.isPending}
            className="border border-gray-200 rounded-lg px-2 py-1 text-xs w-full focus:outline-none focus:ring-1 focus:ring-indigo-500"
          >
            {ROLE_OPTIONS.map((r) => (
              <option key={r} value={r}>{r === 'SUPER_ADMIN' ? 'Super Admin' : 'User'}</option>
            ))}
          </select>
        )
      },
    },
    {
      key: 'enabled',
      header: 'Status',
      width: '80px',
      render: (u) => (
        <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${u.enabled ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-600'}`}>
          {u.enabled ? 'Active' : 'Disabled'}
        </span>
      ),
    },
    {
      key: 'createdAt',
      header: 'Joined',
      width: '120px',
      render: (u) => <span className="text-xs text-gray-400">{new Date(u.createdAt).toLocaleDateString()}</span>,
    },
    {
      key: 'actions',
      header: '',
      width: '100px',
      align: 'right',
      render: (u) => {
        if (u.email === currentEmail) return null
        return confirmDelete === u.id ? (
          <div className="flex items-center justify-end gap-1">
            <button
              onClick={() => deleteUserMutation.mutate(u.id)}
              disabled={deleteUserMutation.isPending}
              className="text-xs text-red-600 font-medium disabled:opacity-40"
            >
              Confirm
            </button>
            <button onClick={() => setConfirmDelete(null)} className="text-xs text-gray-400">✕</button>
          </div>
        ) : (
          <button
            onClick={() => setConfirmDelete(u.id)}
            className="text-xs text-red-400 hover:text-red-600 transition-colors"
          >
            Delete
          </button>
        )
      },
    },
  ]

  return (
    <Layout>
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-xl font-semibold text-gray-900">Admin panel</h1>
        {stats && (
          <div className="flex gap-4 text-sm text-gray-500">
            <span><strong className="text-gray-900">{stats.users}</strong> users</span>
            <span><strong className="text-gray-900">{stats.workspaces}</strong> workspaces</span>
          </div>
        )}
      </div>

      {/* Tabs */}
      <div className="flex gap-1 mb-5 border-b border-gray-200">
        {(['users', 'workspaces'] as Tab[]).map((t) => (
          <button
            key={t}
            onClick={() => setTab(t)}
            className={`px-4 py-2 text-sm font-medium capitalize border-b-2 -mb-px transition-colors ${
              tab === t
                ? 'border-indigo-600 text-indigo-600'
                : 'border-transparent text-gray-500 hover:text-gray-700'
            }`}
          >
            {t}
          </button>
        ))}
      </div>

      {tab === 'users' && (
        <DataTable
          columns={userColumns}
          data={users}
          rowKey={(u) => u.id}
          isLoading={usersLoading}
          emptyMessage="No users found."
        />
      )}

      {tab === 'workspaces' && (
        wsLoading ? (
          <p className="text-sm text-gray-500">Loading…</p>
        ) : workspaces.length === 0 ? (
          <p className="text-sm text-gray-400 text-center py-12">No workspaces found.</p>
        ) : (
          <div className="bg-white border border-gray-200 rounded-xl overflow-hidden">
            {/* Header */}
            <div className="grid grid-cols-[1fr_180px_80px_100px_40px] gap-4 px-5 py-2.5 border-b border-gray-100 bg-gray-50">
              {['Workspace', 'Owner', 'Members', 'Created', ''].map((h) => (
                <span key={h} className="text-xs font-semibold text-gray-400 uppercase tracking-wide">{h}</span>
              ))}
            </div>

            {workspaces.map((ws: AdminWorkspaceDto, idx: number) => (
              <div key={ws.id}>
                {/* Row */}
                <div
                  className={`grid grid-cols-[1fr_180px_80px_100px_40px] gap-4 items-center px-5 py-3.5 cursor-pointer hover:bg-gray-50 transition-colors ${
                    idx !== workspaces.length - 1 || expandedWsId === ws.id ? 'border-b border-gray-100' : ''
                  }`}
                  onClick={() => setExpandedWsId(expandedWsId === ws.id ? null : ws.id)}
                >
                  <span className="text-sm font-medium text-gray-900">{ws.name}</span>
                  <span className="text-sm text-gray-500 truncate">{ws.ownerEmail}</span>
                  <span className="text-sm text-gray-600">{ws.memberCount}</span>
                  <span className="text-xs text-gray-400">{new Date(ws.createdAt).toLocaleDateString()}</span>
                  <span className={`text-gray-400 text-xs transition-transform ${expandedWsId === ws.id ? 'rotate-180' : ''}`}>
                    ▼
                  </span>
                </div>

                {/* Expanded detail */}
                {expandedWsId === ws.id && (
                  <div className="px-5 border-b border-gray-100 bg-gray-50">
                    <WorkspaceDetail wsId={ws.id} />
                  </div>
                )}
              </div>
            ))}
          </div>
        )
      )}
    </Layout>
  )
}
