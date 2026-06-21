import { createContext, useContext, useState, useCallback, type ReactNode } from 'react'
import type { GlobalRole } from '../types'

interface JwtPayload {
  sub?: string
  role?: string
}

function parseToken(token: string): JwtPayload {
  try {
    return JSON.parse(atob(token.split('.')[1]))
  } catch {
    return {}
  }
}

interface AuthState {
  token: string | null
  email: string | null
  globalRole: GlobalRole | null
  login: (token: string) => void
  logout: () => void
}

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const init = () => {
    const t = localStorage.getItem('token')
    if (!t) return { email: null, globalRole: null }
    const p = parseToken(t)
    return { email: p.sub ?? null, globalRole: (p.role as GlobalRole) ?? null }
  }

  const [token, setToken] = useState<string | null>(() => localStorage.getItem('token'))
  const [email, setEmail] = useState<string | null>(() => init().email)
  const [globalRole, setGlobalRole] = useState<GlobalRole | null>(() => init().globalRole)

  const login = useCallback((newToken: string) => {
    localStorage.setItem('token', newToken)
    const p = parseToken(newToken)
    setToken(newToken)
    setEmail(p.sub ?? null)
    setGlobalRole((p.role as GlobalRole) ?? null)
  }, [])

  const logout = useCallback(() => {
    localStorage.removeItem('token')
    setToken(null)
    setEmail(null)
    setGlobalRole(null)
  }, [])

  return (
    <AuthContext.Provider value={{ token, email, globalRole, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider')
  return ctx
}
