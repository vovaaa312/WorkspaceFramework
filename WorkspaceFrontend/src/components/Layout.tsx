import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import type { ReactNode } from 'react'

export function Layout({ children }: { children: ReactNode }) {
  const { logout, email, globalRole } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/login')
  }

  return (
    <div className="min-h-screen bg-gray-50">
      <header className="bg-white border-b border-gray-200 shadow-sm px-6 py-3 flex items-center justify-between">
        <Link to="/workspaces" className="text-lg font-semibold text-gray-900 hover:text-indigo-600">
          WorkspaceFramework
        </Link>
        <div className="flex items-center gap-4">
          {globalRole === 'SUPER_ADMIN' && (
            <Link to="/admin" className="text-sm text-purple-600 hover:text-purple-700 font-medium transition-colors">
              Admin
            </Link>
          )}
          <Link to="/profile" className="text-sm text-gray-500 hover:text-gray-800 transition-colors">
            {email}
          </Link>
          <button
            onClick={handleLogout}
            className="text-sm text-gray-400 hover:text-red-600 transition-colors"
          >
            Logout
          </button>
        </div>
      </header>
      <main className="max-w-4xl mx-auto p-6">{children}</main>
    </div>
  )
}
