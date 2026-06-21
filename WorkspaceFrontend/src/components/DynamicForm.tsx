import type { FieldDefinitionDto } from '../types'

interface Props {
  fields: FieldDefinitionDto[]
  value: Record<string, unknown>
  onChange: (data: Record<string, unknown>) => void
  readOnly?: boolean
}

export function DynamicForm({ fields, value, onChange, readOnly }: Props) {
  const sorted = [...fields].sort((a, b) => a.position - b.position)

  return (
    <div className="space-y-4">
      {sorted.map((field) => (
        <div key={field.name}>
          <label className="block text-xs font-medium text-gray-500 mb-1.5">
            {field.label}
            {field.required && <span className="text-red-500 ml-0.5">*</span>}
          </label>
          <DynamicField
            field={field}
            value={value[field.name]}
            onChange={(v) => onChange({ ...value, [field.name]: v })}
            readOnly={readOnly}
          />
        </div>
      ))}
    </div>
  )
}

interface FieldProps {
  field: FieldDefinitionDto
  value: unknown
  onChange: (v: unknown) => void
  readOnly?: boolean
}

function DynamicField({ field, value, onChange, readOnly }: FieldProps) {
  const base =
    'w-full border border-gray-300 rounded-lg px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 disabled:bg-gray-50 disabled:text-gray-400'

  switch (field.fieldType) {
    case 'TEXT':
      return (
        <input
          type="text"
          value={(value as string) ?? ''}
          onChange={(e) => onChange(e.target.value)}
          disabled={readOnly}
          className={base}
        />
      )
    case 'NUMBER':
      return (
        <input
          type="number"
          value={(value as number) ?? ''}
          onChange={(e) => onChange(e.target.value === '' ? null : Number(e.target.value))}
          disabled={readOnly}
          className={base}
        />
      )
    case 'DATE':
      return (
        <input
          type="date"
          value={(value as string) ?? ''}
          onChange={(e) => onChange(e.target.value)}
          disabled={readOnly}
          className={base}
        />
      )
    case 'BOOLEAN':
      return (
        <div className="flex items-center gap-2">
          <input
            type="checkbox"
            checked={!!value}
            onChange={(e) => onChange(e.target.checked)}
            disabled={readOnly}
            className="w-4 h-4 rounded border-gray-300 text-indigo-600 focus:ring-indigo-500"
          />
          <span className="text-sm text-gray-600">{field.label}</span>
        </div>
      )
    case 'SELECT': {
      const options = field.options?.values ?? []
      return (
        <select
          value={(value as string) ?? ''}
          onChange={(e) => onChange(e.target.value)}
          disabled={readOnly}
          className={base}
        >
          <option value="">— select —</option>
          {options.map((opt) => (
            <option key={opt} value={opt}>{opt}</option>
          ))}
        </select>
      )
    }
    default:
      return (
        <input
          type="text"
          value={(value as string) ?? ''}
          onChange={(e) => onChange(e.target.value)}
          disabled={readOnly}
          className={base}
        />
      )
  }
}
