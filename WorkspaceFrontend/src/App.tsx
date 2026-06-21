import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AuthProvider } from './contexts/AuthContext'
import { ProtectedRoute } from './components/ProtectedRoute'
import { LoginPage } from './pages/LoginPage'
import { RegisterPage } from './pages/RegisterPage'
import { WorkspacesPage } from './pages/WorkspacesPage'
import { WorkspaceMembersPage } from './pages/WorkspaceMembersPage'
import { InvitationsPage } from './pages/InvitationsPage'
import { WorkspaceDashboardPage } from './pages/WorkspaceDashboardPage'
import { ObjectTypeSchemaPage } from './pages/ObjectTypeSchemaPage'
import { ObjectListPage } from './pages/ObjectListPage'
import { ObjectFormPage } from './pages/ObjectFormPage'
import { ProfilePage } from './pages/ProfilePage'
import { AdminPage } from './pages/AdminPage'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: { retry: false, staleTime: 30_000 },
  },
})

function Protected({ children }: { children: React.ReactNode }) {
  return <ProtectedRoute>{children}</ProtectedRoute>
}

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/workspaces" element={<Protected><WorkspacesPage /></Protected>} />
            <Route path="/workspaces/:id/members" element={<Protected><WorkspaceMembersPage /></Protected>} />
            <Route path="/invitations" element={<Protected><InvitationsPage /></Protected>} />

            {/* Phase 2: Workspace Dashboard + Object Types */}
            <Route path="/workspaces/:wsId" element={<Protected><WorkspaceDashboardPage /></Protected>} />
            <Route path="/workspaces/:wsId/types/new" element={<Protected><ObjectTypeSchemaPage /></Protected>} />
            <Route path="/workspaces/:wsId/types/:typeId/settings" element={<Protected><ObjectTypeSchemaPage /></Protected>} />
            <Route path="/workspaces/:wsId/types/:typeId/new" element={<Protected><ObjectFormPage /></Protected>} />
            <Route path="/workspaces/:wsId/types/:typeId/:objId" element={<Protected><ObjectFormPage /></Protected>} />
            <Route path="/workspaces/:wsId/types/:typeId" element={<Protected><ObjectListPage /></Protected>} />

            <Route path="/profile" element={<Protected><ProfilePage /></Protected>} />
            <Route path="/admin" element={<Protected><AdminPage /></Protected>} />

            <Route path="*" element={<Navigate to="/workspaces" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  )
}
