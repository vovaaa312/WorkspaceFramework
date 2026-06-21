import type { ReactNode } from 'react'

export interface Column<T> {
  key: string
  header: string
  width?: string
  align?: 'left' | 'right'
  render: (row: T) => ReactNode
}

interface DataTableProps<T> {
  columns: Column<T>[]
  data: T[]
  rowKey: (row: T) => string | number
  isLoading?: boolean
  emptyMessage?: string
}

export function DataTable<T>({
  columns,
  data,
  rowKey,
  isLoading,
  emptyMessage = 'No data.',
}: DataTableProps<T>) {
  const gridTemplateColumns = columns.map((col) => col.width ?? '1fr').join(' ')

  return (
    <div className="bg-white border border-gray-200 rounded-xl overflow-hidden">
      <div
        className="grid px-5 py-2.5 bg-gray-50 border-b border-gray-200"
        style={{ gridTemplateColumns }}
      >
        {columns.map((col) => (
          <span
            key={col.key}
            className={`text-xs font-semibold text-gray-400 uppercase tracking-wide ${
              col.align === 'right' ? 'text-right' : ''
            }`}
          >
            {col.header}
          </span>
        ))}
      </div>

      {isLoading && (
        <p className="text-sm text-gray-500 px-5 py-8">Loading…</p>
      )}

      {!isLoading && data.length === 0 && (
        <p className="text-sm text-gray-400 text-center py-10">{emptyMessage}</p>
      )}

      {!isLoading &&
        data.map((row, index) => (
          <div
            key={rowKey(row)}
            className={`grid items-center px-5 py-3 hover:bg-gray-50 transition-colors ${
              index !== data.length - 1 ? 'border-b border-gray-100' : ''
            }`}
            style={{ gridTemplateColumns }}
          >
            {columns.map((col) => (
              <div
                key={col.key}
                className={`min-w-0 ${col.align === 'right' ? 'flex justify-end' : ''}`}
              >
                {col.render(row)}
              </div>
            ))}
          </div>
        ))}
    </div>
  )
}
