import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { objectTypesApi } from '../api/objectTypes'
import { Layout } from '../components/Layout'
import type { ObjectTypeDto, WorkspaceDto } from '../types'

const FIELD_TYPE_LABELS: Record<string, string> = {
  TEXT: 'Text', NUMBER: 'Number', DATE: 'Date',
  BOOLEAN: 'Boolean', SELECT: 'Select', RELATION: 'Relation',
}

export function WorkspaceDashboardPage() {
  const { wsId } = useParams<{ wsId: string }>()
  const workspaceId = Number(wsId)
  const qc = useQueryClient()

  const [showCreateForm, setShowCreateForm] = useState(false)
  const [newTypeName, setNewTypeName] = useState('')
  const [newTypeIcon, setNewTypeIcon] = useState('')
  const [createError, setCreateError] = useState('')
  const [confirmDelete, setConfirmDelete] = useState<number | null>(null)

  const workspaces = qc.getQueryData<WorkspaceDto[]>(['workspaces'])
  const ws = workspaces?.find((w) => w.id === workspaceId)
  const canManage = ws?.myRole === 'OWNER' || ws?.myRole === 'ADMIN'
  const isOwner = ws?.myRole === 'OWNER'

  const { data: types = [], isLoading } = useQuery({
    queryKey: ['types', workspaceId],
    queryFn: () => objectTypesApi.list(workspaceId).then((r) => r.data),
  })

  const createMutation = useMutation({
    mutationFn: () =>
      objectTypesApi.create(workspaceId, { name: newTypeName.trim(), icon: newTypeIcon.trim() || null, fields: [] }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['types', workspaceId] })
      setNewTypeName('')
      setNewTypeIcon('')
      setShowCreateForm(false)
      setCreateError('')
    },
    onError: () => setCreateError('Failed to create type'),
  })

  const deleteMutation = useMutation({
    mutationFn: (typeId: number) => objectTypesApi.delete(workspaceId, typeId),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['types', workspaceId] })
      setConfirmDelete(null)
    },
  })

  function handleCreate(e: FormEvent) {
    e.preventDefault()
    if (!newTypeName.trim()) return
    setCreateError('')
    createMutation.mutate()
  }

  return (
    <Layout>
      <div className="flex items-center justify-between mb-5">
        <div>
          <Link to="/workspaces" className="text-sm text-indigo-600 hover:underline">
            ← Back to workspaces
          </Link>
          <h1 className="text-xl font-semibold text-gray-900 mt-1">
            {ws?.name ?? `Workspace #${workspaceId}`}
            <span className="ml-2 text-base font-normal text-gray-400">
              ({types.length} {types.length === 1 ? 'type' : 'types'})
            </span>
          </h1>
        </div>
        <div className="flex items-center gap-2">
          <Link
            to={`/workspaces/${workspaceId}/members`}
            className="text-sm px-4 py-2 rounded-lg border border-gray-300 text-gray-700 hover:border-indigo-400 transition-colors"
          >
            Members
          </Link>
          {canManage && (
            <button
              onClick={() => { setShowCreateForm((v) => !v); setCreateError('') }}
              className="bg-indigo-600 text-white rounded-lg px-4 py-2 text-sm font-medium hover:bg-indigo-700 transition-colors"
            >
              {showCreateForm ? 'Cancel' : '+ New type'}
            </button>
          )}
        </div>
      </div>

      {showCreateForm && (
        <form onSubmit={handleCreate} className="bg-white border border-gray-200 rounded-xl p-5 mb-5 flex gap-2 items-end">
          <div className="flex-1">
            <label className="block text-xs font-medium text-gray-500 mb-1.5">Type name</label>
            <input
              type="text"
              placeholder="e.g. Task, Invoice, Contact"
              value={newTypeName}
              onChange={(e) => setNewTypeName(e.target.value)}
              required
              autoFocus
              className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
          <div className="w-24">
            <label className="block text-xs font-medium text-gray-500 mb-1.5">Icon (emoji)</label>
            <input
              type="text"
              placeholder="📋"
              value={newTypeIcon}
              onChange={(e) => setNewTypeIcon(e.target.value)}
              className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
          <button
            type="submit"
            disabled={createMutation.isPending}
            className="bg-indigo-600 text-white rounded-lg px-4 py-2 text-sm font-medium hover:bg-indigo-700 disabled:opacity-50 transition-colors whitespace-nowrap"
          >
            {createMutation.isPending ? 'Creating…' : 'Create'}
          </button>
          {createError && <p className="text-xs text-red-500 mt-1">{createError}</p>}
        </form>
      )}

      {isLoading && <p className="text-sm text-gray-500">Loading…</p>}

      {!isLoading && types.length === 0 && (
        <div className="text-center py-16 text-gray-400">
          <p className="text-4xl mb-3">📦</p>
          <p className="text-sm">No object types yet.</p>
          {canManage && (
            <p className="text-sm mt-1">Create one to start adding records.</p>
          )}
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        {types.map((type: ObjectTypeDto) => (
          <div
            key={type.id}
            className="bg-white border border-gray-200 rounded-xl p-5 hover:border-gray-300 transition-colors"
          >
            <div className="flex items-start justify-between">
              <Link to={`/workspaces/${workspaceId}/types/${type.id}`} className="flex items-center gap-3 min-w-0 flex-1">
                {type.icon && (
                  <span className="text-2xl shrink-0">{type.icon}</span>
                )}
                <div className="min-w-0">
                  <p className="font-medium text-gray-900 truncate hover:text-indigo-600 transition-colors">
                    {type.name}
                  </p>
                  <p className="text-xs text-gray-400 mt-0.5">
                    {type.fields.length} {type.fields.length === 1 ? 'field' : 'fields'}
                    {type.fields.length > 0 && (
                      <span className="ml-1">
                        · {type.fields.slice(0, 3).map(f => FIELD_TYPE_LABELS[f.fieldType] ?? f.fieldType).join(', ')}
                        {type.fields.length > 3 && '…'}
                      </span>
                    )}
                  </p>
                </div>
              </Link>
              <div className="flex items-center gap-2 ml-3 shrink-0">
                {canManage && (
                  <Link
                    to={`/workspaces/${workspaceId}/types/${type.id}/settings`}
                    className="text-xs text-gray-400 hover:text-indigo-600 transition-colors"
                  >
                    Edit
                  </Link>
                )}
                {isOwner && (
                  confirmDelete === type.id ? (
                    <div className="flex items-center gap-1">
                      <button
                        onClick={() => deleteMutation.mutate(type.id)}
                        disabled={deleteMutation.isPending}
                        className="text-xs text-red-600 font-medium hover:text-red-700 disabled:opacity-40"
                      >
                        Confirm
                      </button>
                      <button
                        onClick={() => setConfirmDelete(null)}
                        className="text-xs text-gray-400 hover:text-gray-600"
                      >
                        Cancel
                      </button>
                    </div>
                  ) : (
                    <button
                      onClick={() => setConfirmDelete(type.id)}
                      className="text-xs text-red-400 hover:text-red-600 transition-colors"
                    >
                      Delete
                    </button>
                  )
                )}
              </div>
            </div>
          </div>
        ))}
      </div>
    </Layout>
  )
}
