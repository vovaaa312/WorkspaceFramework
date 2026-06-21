import { Link } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { invitationsApi } from '../api/invitations'
import { Layout } from '../components/Layout'
import type { InvitationDto } from '../types'

const ROLE_BADGE: Record<string, string> = {
  OWNER: 'bg-indigo-100 text-indigo-700',
  ADMIN: 'bg-amber-100 text-amber-700',
  MEMBER: 'bg-gray-100 text-gray-600',
}

export function InvitationsPage() {
  const qc = useQueryClient()

  const { data: invitations = [], isLoading } = useQuery({
    queryKey: ['invitations'],
    queryFn: () => invitationsApi.getPending().then((r) => r.data),
  })

  const acceptMutation = useMutation({
    mutationFn: (id: number) => invitationsApi.accept(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['invitations'] })
      qc.invalidateQueries({ queryKey: ['workspaces'] })
    },
  })

  const declineMutation = useMutation({
    mutationFn: (id: number) => invitationsApi.decline(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['invitations'] }),
  })

  const busy = acceptMutation.isPending || declineMutation.isPending

  return (
    <Layout>
      <div className="flex items-center justify-between mb-6">
        <div>
          <Link to="/workspaces" className="text-sm text-indigo-600 hover:underline">
            ← Back to workspaces
          </Link>
          <h1 className="text-xl font-semibold text-gray-900 mt-2">Pending invitations</h1>
        </div>
      </div>

      {isLoading && <p className="text-sm text-gray-500">Loading…</p>}

      {!isLoading && invitations.length === 0 && (
        <p className="text-sm text-gray-400 text-center py-16">No pending invitations.</p>
      )}

      <div className="space-y-3">
        {invitations.map((inv: InvitationDto) => (
          <div
            key={inv.id}
            className="bg-white border border-gray-200 rounded-xl px-5 py-4 flex items-center justify-between"
          >
            <div className="min-w-0">
              <div className="flex items-center gap-2 mb-1">
                <span className="font-medium text-gray-900">{inv.workspaceName}</span>
                <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${ROLE_BADGE[inv.role]}`}>
                  {inv.role}
                </span>
              </div>
              <p className="text-sm text-gray-500">
                Invited by <span className="text-gray-700">{inv.inviterEmail}</span>
              </p>
            </div>
            <div className="flex items-center gap-2 ml-4 shrink-0">
              <button
                onClick={() => acceptMutation.mutate(inv.id)}
                disabled={busy}
                className="text-sm px-4 py-1.5 rounded-lg bg-indigo-600 text-white hover:bg-indigo-700 disabled:opacity-50 transition-colors"
              >
                Accept
              </button>
              <button
                onClick={() => declineMutation.mutate(inv.id)}
                disabled={busy}
                className="text-sm px-4 py-1.5 rounded-lg border border-gray-300 text-gray-600 hover:border-gray-400 disabled:opacity-50 transition-colors"
              >
                Decline
              </button>
            </div>
          </div>
        ))}
      </div>
    </Layout>
  )
}
