import { useState, type FormEvent } from 'react'
import { useParams, useNavigate, Link } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { objectTypesApi } from '../api/objectTypes'
import { Layout } from '../components/Layout'
import type { FieldDefinitionDto, FieldType } from '../types'

const FIELD_TYPES: FieldType[] = ['TEXT', 'NUMBER', 'DATE', 'BOOLEAN', 'SELECT']

interface FieldDraft extends Omit<FieldDefinitionDto, 'id'> {
  selectOptions: string
}

function emptyField(position: number): FieldDraft {
  return { name: '', label: '', fieldType: 'TEXT', required: false, position, options: null, selectOptions: '' }
}

export function ObjectTypeSchemaPage() {
  const { wsId, typeId } = useParams<{ wsId: string; typeId?: string }>()
  const workspaceId = Number(wsId)
  const isEdit = !!typeId
  const navigate = useNavigate()
  const qc = useQueryClient()

  const [name, setName] = useState('')
  const [icon, setIcon] = useState('')
  const [fields, setFields] = useState<FieldDraft[]>([])
  const [error, setError] = useState('')
  const [initialized, setInitialized] = useState(false)

  useQuery({
    queryKey: ['types', workspaceId, typeId],
    queryFn: () => objectTypesApi.get(workspaceId, Number(typeId)).then((r) => r.data),
    enabled: isEdit,
    refetchOnMount: true,
    refetchOnWindowFocus: false,
    select: (data) => {
      if (!initialized) {
        setName(data.name)
        setIcon(data.icon ?? '')
        setFields(data.fields.map((f) => ({
          ...f,
          selectOptions: f.options?.values?.join(', ') ?? '',
        })))
        setInitialized(true)
      }
      return data
    },
  })

  const saveMutation = useMutation({
    mutationFn: () => {
      const payload = {
        name: name.trim(),
        icon: icon.trim() || null,
        fields: fields.map((f, i) => ({
          name: f.name.trim(),
          label: f.label.trim(),
          fieldType: f.fieldType,
          required: f.required,
          position: i,
          options: f.fieldType === 'SELECT' && f.selectOptions.trim()
            ? { values: f.selectOptions.split(',').map((s) => s.trim()).filter(Boolean) }
            : null,
        })),
      }
      return isEdit
        ? objectTypesApi.update(workspaceId, Number(typeId), payload)
        : objectTypesApi.create(workspaceId, payload)
    },
    onSuccess: (res) => {
      qc.invalidateQueries({ queryKey: ['types', workspaceId] })
      navigate(`/workspaces/${workspaceId}/types/${res.data.id}`)
    },
    onError: () => setError('Failed to save. Check all fields.'),
  })

  function addField() {
    setFields((prev) => [...prev, emptyField(prev.length)])
  }

  function updateField(i: number, patch: Partial<FieldDraft>) {
    setFields((prev) => prev.map((f, idx) => idx === i ? { ...f, ...patch } : f))
  }

  function removeField(i: number) {
    setFields((prev) => prev.filter((_, idx) => idx !== i))
  }

  function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setError('')
    saveMutation.mutate()
  }

  return (
    <Layout>
      <div className="mb-5">
        <Link to={`/workspaces/${workspaceId}`} className="text-sm text-indigo-600 hover:underline">
          ← Back to workspace
        </Link>
        <h1 className="text-xl font-semibold text-gray-900 mt-1">
          {isEdit ? 'Edit type schema' : 'New object type'}
        </h1>
      </div>

      <form onSubmit={handleSubmit} className="space-y-4 max-w-2xl">
        {/* Type info */}
        <div className="bg-white border border-gray-200 rounded-xl p-5 flex gap-3">
          <div className="flex-1">
            <label className="block text-xs font-medium text-gray-500 mb-1.5">Type name</label>
            <input
              type="text"
              placeholder="e.g. Task, Invoice, Contact"
              value={name}
              onChange={(e) => setName(e.target.value)}
              required
              className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
          <div className="w-24">
            <label className="block text-xs font-medium text-gray-500 mb-1.5">Icon</label>
            <input
              type="text"
              placeholder="📋"
              value={icon}
              onChange={(e) => setIcon(e.target.value)}
              className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
        </div>

        {/* Fields */}
        <div className="bg-white border border-gray-200 rounded-xl overflow-hidden">
          <div className="flex items-center justify-between px-5 py-3 border-b border-gray-100">
            <span className="text-sm font-medium text-gray-700">Fields</span>
            <button
              type="button"
              onClick={addField}
              className="text-xs text-indigo-600 hover:text-indigo-700 font-medium"
            >
              + Add field
            </button>
          </div>

          {fields.length === 0 && (
            <p className="text-sm text-gray-400 text-center py-8">No fields yet. Add one to define the schema.</p>
          )}

          {fields.map((field, i) => (
            <div key={i} className={`px-5 py-4 ${i !== fields.length - 1 ? 'border-b border-gray-100' : ''}`}>
              <div className="grid grid-cols-[1fr_1fr_100px_auto] gap-2 items-end">
                <div>
                  <label className="block text-xs text-gray-400 mb-1">Field key (name)</label>
                  <input
                    type="text"
                    placeholder="e.g. title"
                    value={field.name}
                    onChange={(e) => updateField(i, { name: e.target.value.replace(/\s+/g, '_').toLowerCase() })}
                    className="w-full border border-gray-200 rounded-lg px-2.5 py-1.5 text-sm focus:outline-none focus:ring-1 focus:ring-indigo-500"
                  />
                </div>
                <div>
                  <label className="block text-xs text-gray-400 mb-1">Label (display name)</label>
                  <input
                    type="text"
                    placeholder="e.g. Title"
                    value={field.label}
                    onChange={(e) => updateField(i, { label: e.target.value })}
                    className="w-full border border-gray-200 rounded-lg px-2.5 py-1.5 text-sm focus:outline-none focus:ring-1 focus:ring-indigo-500"
                  />
                </div>
                <div>
                  <label className="block text-xs text-gray-400 mb-1">Type</label>
                  <select
                    value={field.fieldType}
                    onChange={(e) => updateField(i, { fieldType: e.target.value as FieldType })}
                    className="w-full border border-gray-200 rounded-lg px-2 py-1.5 text-sm focus:outline-none focus:ring-1 focus:ring-indigo-500"
                  >
                    {FIELD_TYPES.map((t) => <option key={t} value={t}>{t}</option>)}
                  </select>
                </div>
                <div className="flex items-center gap-3 pb-0.5">
                  <label className="flex items-center gap-1 text-xs text-gray-500 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={field.required}
                      onChange={(e) => updateField(i, { required: e.target.checked })}
                      className="rounded border-gray-300"
                    />
                    Req.
                  </label>
                  <button
                    type="button"
                    onClick={() => removeField(i)}
                    className="text-red-400 hover:text-red-600 transition-colors text-xs"
                  >
                    ✕
                  </button>
                </div>
              </div>

              {field.fieldType === 'SELECT' && (
                <div className="mt-2">
                  <label className="block text-xs text-gray-400 mb-1">Options (comma-separated)</label>
                  <input
                    type="text"
                    placeholder="Open, In Progress, Done"
                    value={field.selectOptions}
                    onChange={(e) => updateField(i, { selectOptions: e.target.value })}
                    className="w-full border border-gray-200 rounded-lg px-2.5 py-1.5 text-sm focus:outline-none focus:ring-1 focus:ring-indigo-500"
                  />
                </div>
              )}
            </div>
          ))}
        </div>

        {error && <p className="text-sm text-red-500">{error}</p>}

        <div className="flex gap-2">
          <button
            type="button"
            onClick={() => navigate(`/workspaces/${workspaceId}`)}
            className="border border-gray-300 text-gray-600 rounded-lg px-4 py-2 text-sm font-medium hover:border-gray-400 transition-colors"
          >
            Cancel
          </button>
          <button
            type="submit"
            disabled={saveMutation.isPending || !name.trim()}
            className="bg-indigo-600 text-white rounded-lg px-6 py-2 text-sm font-medium hover:bg-indigo-700 disabled:opacity-50 transition-colors"
          >
            {saveMutation.isPending ? 'Saving…' : isEdit ? 'Save changes' : 'Create type'}
          </button>
        </div>
      </form>
    </Layout>
  )
}
