import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { workspacesApi } from '../api/workspaces'
import { invitationsApi } from '../api/invitations'
import { Layout } from '../components/Layout'
import type { WorkspaceDto } from '../types'

const ROLE_BADGE: Record<string, string> = {
  OWNER: 'bg-indigo-100 text-indigo-700',
  ADMIN: 'bg-amber-100 text-amber-700',
  MEMBER: 'bg-gray-100 text-gray-600',
}

export function WorkspacesPage() {
  const qc = useQueryClient()
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [showForm, setShowForm] = useState(false)
  const [createError, setCreateError] = useState('')

  const { data: pendingInvitations = [] } = useQuery({
    queryKey: ['invitations'],
    queryFn: () => invitationsApi.getPending().then((r) => r.data),
  })

  const { data: workspaces = [], isLoading } = useQuery({
    queryKey: ['workspaces'],
    queryFn: () => workspacesApi.list().then((r) => r.data),
  })

  const createMutation = useMutation({
    mutationFn: (payload: { name: string; description: string | null }) =>
      workspacesApi.create(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['workspaces'] })
      setName('')
      setDescription('')
      setShowForm(false)
      setCreateError('')
    },
    onError: () => setCreateError('Failed to create workspace'),
  })

  const deleteMutation = useMutation({
    mutationFn: (id: number) => workspacesApi.delete(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['workspaces'] }),
  })

  function handleCreate(e: FormEvent) {
    e.preventDefault()
    if (!name.trim()) return
    createMutation.mutate({ name: name.trim(), description: description.trim() || null })
  }

  return (
    <Layout>
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-xl font-semibold text-gray-900">Workspaces</h1>
        <div className="flex items-center gap-2">
          <Link
            to="/invitations"
            className="relative text-sm px-4 py-2 rounded-lg border border-gray-300 text-gray-700 hover:border-indigo-400 transition-colors"
          >
            Invitations
            {pendingInvitations.length > 0 && (
              <span className="absolute -top-1.5 -right-1.5 w-5 h-5 flex items-center justify-center rounded-full bg-indigo-600 text-white text-[10px] font-bold">
                {pendingInvitations.length}
              </span>
            )}
          </Link>
          <button
            onClick={() => { setShowForm((v) => !v); setCreateError('') }}
            className="bg-indigo-600 text-white rounded-lg px-4 py-2 text-sm font-medium hover:bg-indigo-700 transition-colors"
          >
            {showForm ? 'Cancel' : '+ New workspace'}
          </button>
        </div>
      </div>

      {showForm && (
        <form
          onSubmit={handleCreate}
          className="bg-white border border-gray-200 rounded-xl p-5 mb-6 space-y-3"
        >
          <h2 className="text-sm font-medium text-gray-700">New workspace</h2>
          <input
            type="text"
            placeholder="Workspace name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
            className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
          <input
            type="text"
            placeholder="Description (optional)"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
          {createError && <p className="text-sm text-red-600">{createError}</p>}
          <button
            type="submit"
            disabled={createMutation.isPending}
            className="bg-indigo-600 text-white rounded-lg px-4 py-2 text-sm font-medium hover:bg-indigo-700 disabled:opacity-50 transition-colors"
          >
            {createMutation.isPending ? 'Creating…' : 'Create'}
          </button>
        </form>
      )}

      {isLoading && <p className="text-sm text-gray-500">Loading…</p>}

      {!isLoading && workspaces.length === 0 && (
        <p className="text-sm text-gray-400 text-center py-12">
          No workspaces yet. Create one to get started.
        </p>
      )}

      <div className="space-y-3">
        {workspaces.map((ws: WorkspaceDto) => (
          <div
            key={ws.id}
            className="bg-white border border-gray-200 rounded-xl p-5 flex items-center justify-between hover:border-gray-300 transition-colors"
          >
            <div className="flex-1 min-w-0">
              <div className="flex items-center gap-2 mb-1">
                <Link
                  to={`/workspaces/${ws.id}`}
                  className="font-medium text-gray-900 truncate hover:text-indigo-600 transition-colors"
                >
                  {ws.name}
                </Link>
                <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${ROLE_BADGE[ws.myRole]}`}>
                  {ws.myRole}
                </span>
              </div>
              {ws.description && (
                <p className="text-sm text-gray-500 truncate">{ws.description}</p>
              )}
            </div>
            <div className="flex items-center gap-2 ml-4 shrink-0">
              <Link
                to={`/workspaces/${ws.id}`}
                className="text-sm text-indigo-600 hover:underline"
              >
                Open
              </Link>
              <Link
                to={`/workspaces/${ws.id}/members`}
                className="text-sm text-gray-500 hover:text-indigo-600 transition-colors"
              >
                Members
              </Link>
              {ws.myRole === 'OWNER' && (
                <button
                  onClick={() => deleteMutation.mutate(ws.id)}
                  disabled={deleteMutation.isPending}
                  className="text-sm text-red-500 hover:text-red-700 disabled:opacity-40 transition-colors"
                >
                  Delete
                </button>
              )}
            </div>
          </div>
        ))}
      </div>
    </Layout>
  )
}
