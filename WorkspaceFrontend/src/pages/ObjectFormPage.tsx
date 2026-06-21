import { useState, type FormEvent } from 'react'
import { useParams, useNavigate, Link } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { objectTypesApi } from '../api/objectTypes'
import { objectsApi } from '../api/objects'
import { Layout } from '../components/Layout'
import { DynamicForm } from '../components/DynamicForm'
import type { WorkspaceDto } from '../types'

export function ObjectFormPage() {
  const { wsId, typeId, objId } = useParams<{ wsId: string; typeId: string; objId?: string }>()
  const workspaceId = Number(wsId)
  const typeIdNum = Number(typeId)
  const isEdit = !!objId && objId !== 'new'
  const objIdNum = isEdit ? Number(objId) : undefined
  const navigate = useNavigate()
  const qc = useQueryClient()

  const [formData, setFormData] = useState<Record<string, unknown>>({})
  const [initialized, setInitialized] = useState(false)
  const [error, setError] = useState('')

  const workspaces = qc.getQueryData<WorkspaceDto[]>(['workspaces'])
  const ws = workspaces?.find((w) => w.id === workspaceId)
  const canManage = ws?.myRole === 'OWNER' || ws?.myRole === 'ADMIN'

  const { data: objectType, isLoading: typeLoading } = useQuery({
    queryKey: ['types', workspaceId, typeIdNum],
    queryFn: () => objectTypesApi.get(workspaceId, typeIdNum).then((r) => r.data),
  })

  useQuery({
    queryKey: ['objects', workspaceId, typeIdNum, objIdNum],
    queryFn: () => objectsApi.get(workspaceId, typeIdNum, objIdNum!).then((r) => r.data),
    enabled: isEdit && !!objIdNum,
    select: (data) => {
      if (!initialized) {
        setFormData(data.data)
        setInitialized(true)
      }
      return data
    },
  })

  const saveMutation = useMutation({
    mutationFn: () =>
      isEdit
        ? objectsApi.update(workspaceId, typeIdNum, objIdNum!, { data: formData })
        : objectsApi.create(workspaceId, typeIdNum, { data: formData }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['objects', workspaceId, typeIdNum] })
      navigate(`/workspaces/${workspaceId}/types/${typeIdNum}`)
    },
    onError: (err: unknown) => {
      const msg = (err as { response?: { data?: { detail?: string } } }).response?.data?.detail
      setError(msg ?? 'Failed to save record')
    },
  })

  function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setError('')
    saveMutation.mutate()
  }

  const readOnly = !canManage

  return (
    <Layout>
      <div className="mb-5">
        <Link
          to={`/workspaces/${workspaceId}/types/${typeIdNum}`}
          className="text-sm text-indigo-600 hover:underline"
        >
          ← Back to {objectType?.name ?? 'records'}
        </Link>
        <h1 className="text-xl font-semibold text-gray-900 mt-1">
          {isEdit ? `Edit record #${objIdNum}` : `New ${objectType?.name ?? 'record'}`}
        </h1>
      </div>

      {typeLoading && <p className="text-sm text-gray-500">Loading…</p>}

      {objectType && (
        <form onSubmit={handleSubmit} className="max-w-lg">
          <div className="bg-white border border-gray-200 rounded-xl p-5 mb-4">
            {objectType.fields.length === 0 ? (
              <p className="text-sm text-gray-400 text-center py-4">
                This type has no fields.{' '}
                <Link
                  to={`/workspaces/${workspaceId}/types/${typeIdNum}/settings`}
                  className="text-indigo-600 hover:underline"
                >
                  Edit schema
                </Link>{' '}
                to add fields.
              </p>
            ) : (
              <DynamicForm
                fields={objectType.fields}
                value={formData}
                onChange={setFormData}
                readOnly={readOnly}
              />
            )}
          </div>

          {error && <p className="text-sm text-red-500 mb-3">{error}</p>}

          {!readOnly && (
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => navigate(`/workspaces/${workspaceId}/types/${typeIdNum}`)}
                className="border border-gray-300 text-gray-600 rounded-lg px-4 py-2 text-sm font-medium hover:border-gray-400 transition-colors"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={saveMutation.isPending}
                className="bg-indigo-600 text-white rounded-lg px-6 py-2 text-sm font-medium hover:bg-indigo-700 disabled:opacity-50 transition-colors"
              >
                {saveMutation.isPending ? 'Saving…' : isEdit ? 'Save changes' : 'Create record'}
              </button>
            </div>
          )}
        </form>
      )}
    </Layout>
  )
}
