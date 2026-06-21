interface FilterOption {
  label: string
  value: string
}

interface SearchBarProps {
  value: string
  onChange: (value: string) => void
  placeholder?: string
  filters?: FilterOption[]
  activeFilter?: string
  onFilterChange?: (value: string) => void
}

export function SearchBar({
  value,
  onChange,
  placeholder = 'Search…',
  filters,
  activeFilter = '',
  onFilterChange,
}: SearchBarProps) {
  return (
    <div className="flex items-center gap-2">
      <div className="relative flex-1">
        <svg
          className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400 pointer-events-none"
          fill="none"
          viewBox="0 0 24 24"
          stroke="currentColor"
          strokeWidth={2}
        >
          <path strokeLinecap="round" strokeLinejoin="round" d="M21 21l-4.35-4.35M17 11A6 6 0 1 1 5 11a6 6 0 0 1 12 0z" />
        </svg>
        <input
          type="text"
          value={value}
          onChange={(e) => onChange(e.target.value)}
          placeholder={placeholder}
          className="w-full border border-gray-300 rounded-lg pl-9 pr-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
        />
      </div>
      {filters && filters.length > 0 && (
        <div className="flex gap-1 shrink-0">
          {filters.map((f) => (
            <button
              key={f.value}
              type="button"
              onClick={() => onFilterChange?.(activeFilter === f.value ? '' : f.value)}
              className={`text-xs px-3 py-2 rounded-lg border transition-colors ${
                activeFilter === f.value
                  ? 'bg-indigo-600 text-white border-indigo-600'
                  : 'bg-white text-gray-600 border-gray-300 hover:border-indigo-400'
              }`}
            >
              {f.label}
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
