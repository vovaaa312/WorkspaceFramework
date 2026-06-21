import { useState, useEffect } from 'react'
import { useParams, Link, useNavigate } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { objectTypesApi } from '../api/objectTypes'
import { objectsApi } from '../api/objects'
import { Layout } from '../components/Layout'
import { DataTable, type Column } from '../components/DataTable'
import type { ObjectDto, FieldDefinitionDto, WorkspaceDto } from '../types'

type SortOrder = 'asc' | 'desc'

function renderCell(value: unknown, field: FieldDefinitionDto): string {
  if (value === null || value === undefined) return '—'
  if (field.fieldType === 'BOOLEAN') return value ? '✓' : '✗'
  return String(value)
}

function SortIcon({ field, current, order }: { field: string; current: string | null; order: SortOrder }) {
  if (current !== field) return <span className="ml-1 text-gray-300">↕</span>
  return <span className="ml-1 text-indigo-500">{order === 'asc' ? '↑' : '↓'}</span>
}

export function ObjectListPage() {
  const { wsId, typeId } = useParams<{ wsId: string; typeId: string }>()
  const workspaceId = Number(wsId)
  const typeIdNum = Number(typeId)
  const navigate = useNavigate()
  const qc = useQueryClient()

  const [searchInput, setSearchInput] = useState('')
  const [search, setSearch] = useState('')
  const [sortField, setSortField] = useState<string | null>(null)
  const [sortOrder, setSortOrder] = useState<SortOrder>('asc')
  const [confirmDelete, setConfirmDelete] = useState<number | null>(null)

  // Debounce search 300 ms
  useEffect(() => {
    const timer = setTimeout(() => setSearch(searchInput), 300)
    return () => clearTimeout(timer)
  }, [searchInput])

  const workspaces = qc.getQueryData<WorkspaceDto[]>(['workspaces'])
  const ws = workspaces?.find((w) => w.id === workspaceId)
  const canManage = ws?.myRole === 'OWNER' || ws?.myRole === 'ADMIN'

  const { data: objectType, isLoading: typeLoading } = useQuery({
    queryKey: ['types', workspaceId, typeIdNum],
    queryFn: () => objectTypesApi.get(workspaceId, typeIdNum).then((r) => r.data),
  })

  const { data: objects = [], isLoading: objLoading } = useQuery({
    queryKey: ['objects', workspaceId, typeIdNum, search, sortField, sortOrder],
    queryFn: () => objectsApi.list(workspaceId, typeIdNum, {
      search: search || undefined,
      sortField: sortField || undefined,
      sortOrder: sortField ? sortOrder : undefined,
    }).then((r) => r.data),
  })

  const deleteMutation = useMutation({
    mutationFn: (objId: number) => objectsApi.delete(workspaceId, typeIdNum, objId),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['objects', workspaceId, typeIdNum] })
      setConfirmDelete(null)
    },
  })

  function toggleSort(field: string) {
    if (sortField === field) {
      setSortOrder((o) => o === 'asc' ? 'desc' : 'asc')
    } else {
      setSortField(field)
      setSortOrder('asc')
    }
  }

  const isLoading = typeLoading || objLoading

  const columns: Column<ObjectDto>[] = [
    ...(objectType?.fields ?? []).map((field) => ({
      key: field.name,
      header: (
        <button
          onClick={() => toggleSort(field.name)}
          className="flex items-center text-left hover:text-indigo-600 transition-colors w-full"
        >
          {field.label}
          <SortIcon field={field.name} current={sortField} order={sortOrder} />
        </button>
      ) as unknown as string,
      render: (obj: ObjectDto) => (
        <span className="text-sm text-gray-800">{renderCell(obj.data[field.name], field)}</span>
      ),
    })),
    {
      key: 'actions',
      header: 'Actions',
      width: '120px',
      align: 'right' as const,
      render: (obj: ObjectDto) => (
        <div className="flex items-center justify-end gap-2">
          <button
            onClick={() => navigate(`/workspaces/${workspaceId}/types/${typeIdNum}/${obj.id}`)}
            className="text-xs text-indigo-600 hover:text-indigo-700 transition-colors"
          >
            {canManage ? 'Edit' : 'View'}
          </button>
          {canManage && (
            confirmDelete === obj.id ? (
              <>
                <button
                  onClick={() => deleteMutation.mutate(obj.id)}
                  disabled={deleteMutation.isPending}
                  className="text-xs text-red-600 font-medium disabled:opacity-40"
                >
                  Confirm
                </button>
                <button onClick={() => setConfirmDelete(null)} className="text-xs text-gray-400">✕</button>
              </>
            ) : (
              <button
                onClick={() => setConfirmDelete(obj.id)}
                className="text-xs text-red-400 hover:text-red-600 transition-colors"
              >
                Delete
              </button>
            )
          )}
        </div>
      ),
    },
  ]

  return (
    <Layout>
      <div className="flex items-center justify-between mb-5">
        <div>
          <Link to={`/workspaces/${workspaceId}`} className="text-sm text-indigo-600 hover:underline">
            ← Back to workspace
          </Link>
          <h1 className="text-xl font-semibold text-gray-900 mt-1">
            {objectType?.icon && <span className="mr-2">{objectType.icon}</span>}
            {objectType?.name ?? '…'}
            <span className="ml-2 text-base font-normal text-gray-400">
              ({objects.length} {objects.length === 1 ? 'record' : 'records'})
            </span>
          </h1>
        </div>
        <div className="flex items-center gap-2">
          {canManage && objectType && (
            <Link
              to={`/workspaces/${workspaceId}/types/${typeIdNum}/settings`}
              className="text-sm px-3 py-2 rounded-lg border border-gray-300 text-gray-700 hover:border-indigo-400 transition-colors"
            >
              Edit schema
            </Link>
          )}
          {canManage && (
            <Link
              to={`/workspaces/${workspaceId}/types/${typeIdNum}/new`}
              className="bg-indigo-600 text-white rounded-lg px-4 py-2 text-sm font-medium hover:bg-indigo-700 transition-colors"
            >
              + New record
            </Link>
          )}
        </div>
      </div>

      <div className="flex gap-4 items-start">
        {/* Left: search + fields info */}
        <aside className="w-48 shrink-0 bg-white border border-gray-200 rounded-xl p-4 space-y-4">
          <p className="text-xs font-semibold text-gray-400 uppercase tracking-wide">Search</p>
          <div className="relative">
            <svg
              className="absolute left-2.5 top-1/2 -translate-y-1/2 w-3.5 h-3.5 text-gray-400 pointer-events-none"
              fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}
            >
              <path strokeLinecap="round" strokeLinejoin="round" d="M21 21l-4.35-4.35M17 11A6 6 0 1 1 5 11a6 6 0 0 1 12 0z" />
            </svg>
            <input
              type="text"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Find..."
              className="w-full border border-gray-200 rounded-lg pl-8 pr-3 py-1.5 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>

          {sortField && (
            <div>
              <p className="text-xs font-medium text-gray-400 mb-1">Sorted by</p>
              <div className="flex items-center justify-between">
                <span className="text-xs text-indigo-600 font-medium">
                  {objectType?.fields.find(f => f.name === sortField)?.label ?? sortField} {sortOrder === 'asc' ? '↑' : '↓'}
                </span>
                <button
                  onClick={() => { setSortField(null); setSortOrder('asc') }}
                  className="text-xs text-gray-400 hover:text-gray-600"
                >
                  ✕
                </button>
              </div>
            </div>
          )}

          {objectType && objectType.fields.length > 0 && (
            <div>
              <p className="text-xs font-medium text-gray-500 mb-1.5">Fields</p>
              <div className="space-y-0.5">
                {objectType.fields.map((f) => (
                  <div key={f.name} className="text-xs text-gray-500 px-1 py-0.5">
                    <span className="font-medium">{f.label}</span>
                    <span className="text-gray-300 ml-1">{f.fieldType}</span>
                  </div>
                ))}
              </div>
            </div>
          )}
        </aside>

        {/* Right: table */}
        <div className="flex-1 min-w-0">
          {!isLoading && objectType && objectType.fields.length === 0 ? (
            <div className="bg-white border border-gray-200 rounded-xl p-8 text-center text-gray-400">
              <p className="text-sm">This type has no fields.</p>
              {canManage && (
                <Link
                  to={`/workspaces/${workspaceId}/types/${typeIdNum}/settings`}
                  className="text-sm text-indigo-600 hover:underline mt-2 block"
                >
                  Edit schema to add fields →
                </Link>
              )}
            </div>
          ) : (
            <DataTable
              columns={columns}
              data={objects}
              rowKey={(obj) => obj.id}
              isLoading={isLoading}
              emptyMessage={search ? `No records match "${search}".` : 'No records found.'}
            />
          )}
        </div>
      </div>
    </Layout>
  )
}
