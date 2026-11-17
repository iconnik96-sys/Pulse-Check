import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { LiveStatusBar } from '../components/LiveStatusBar';
import { StatusBadge } from '../components/StatusBadge';
import { fetchIncidents } from '../api/endpoints';
import { useLiveClock } from '../hooks/useLiveClock';
import { useLivePolling } from '../hooks/useLivePolling';
import type { Incident, PagedResponse } from '../types/api';
import { formatDuration, formatTimestamp } from '../utils/format';

export function IncidentsPage() {
  const nowMs = useLiveClock(1000);
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'OPEN' | 'RESOLVED'>('ALL');
  const [page, setPage] = useState(0);

  const fetcher = useCallback(
    () => fetchIncidents(page, 20, statusFilter),
    [page, statusFilter]
  );

  const { data, loading, error, lastUpdatedAt, isTabVisible, refresh } =
    useLivePolling<PagedResponse<Incident>>(fetcher, { intervalMs: 5000 });

  useEffect(() => {
    void refresh();
  }, [page, statusFilter, refresh]);

  return (
    <AppShell title="Incidents">
      <LiveStatusBar
        nowMs={nowMs}
        lastUpdatedAt={lastUpdatedAt}
        isTabVisible={isTabVisible}
        error={error}
      />

      <div className="mb-4 flex items-center gap-2">
        {(['ALL', 'OPEN', 'RESOLVED'] as const).map((tab) => (
          <button
            key={tab}
            type="button"
            onClick={() => {
              setStatusFilter(tab);
              setPage(0);
            }}
            className={`px-3 py-1.5 rounded-md text-xs font-medium border ${
              statusFilter === tab
                ? 'bg-slate-900 text-white border-slate-900'
                : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'
            }`}
          >
            {tab}
          </button>
        ))}
      </div>

      {error && !data && (
        <div className="mb-4 p-3 rounded-md bg-red-50 border border-red-200 text-sm text-red-700">
          {error}
        </div>
      )}

      {loading && !data ? (
        <div className="text-sm text-slate-500 py-12 text-center">Loading incidents...</div>
      ) : !data || data.content.length === 0 ? (
        <div className="bg-white border border-slate-200 rounded-lg p-10 text-center text-sm text-slate-500">
          No incidents found for this filter.
        </div>
      ) : (
        <div className="bg-white border border-slate-200 rounded-lg overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-sm">
              <thead>
                <tr className="border-b border-slate-200 bg-slate-50 text-xs font-medium text-slate-500 uppercase">
                  <th className="py-3 px-4">Monitor</th>
                  <th className="py-3 px-4">Status</th>
                  <th className="py-3 px-4">Started</th>
                  <th className="py-3 px-4 hidden md:table-cell">Duration</th>
                  <th className="py-3 px-4 hidden lg:table-cell">Error Details</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((inc) => (
                  <tr key={inc.id} className="hover:bg-slate-50">
                    <td className="py-3 px-4">
                      <Link
                        to={`/monitors/${inc.monitorId}`}
                        className="font-medium text-slate-900 hover:underline block"
                      >
                        {inc.monitorName}
                      </Link>
                      <span className="text-xs font-mono text-slate-500 block truncate max-w-xs">
                        {inc.monitorUrl}
                      </span>
                    </td>
                    <td className="py-3 px-4">
                      <StatusBadge status={inc.status} />
                    </td>
                    <td className="py-3 px-4 text-xs text-slate-600 whitespace-nowrap">
                      {formatTimestamp(inc.startedAt)}
                    </td>
                    <td className="py-3 px-4 hidden md:table-cell text-xs font-mono text-slate-700">
                      {formatDuration(inc.durationSeconds)}
                    </td>
                    <td className="py-3 px-4 hidden lg:table-cell text-xs font-mono text-red-600 max-w-xs truncate">
                      {inc.errorDetails ?? '--'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {data.totalPages > 1 && (
            <div className="px-4 py-3 border-t border-slate-200 flex items-center justify-between text-xs text-slate-600">
              <span>
                Page {data.page + 1} of {data.totalPages}
              </span>
              <div className="flex gap-2">
                <button
                  type="button"
                  disabled={page === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="px-2.5 py-1 rounded border border-slate-300 disabled:opacity-50"
                >
                  Previous
                </button>
                <button
                  type="button"
                  disabled={page + 1 >= data.totalPages}
                  onClick={() => setPage((p) => p + 1)}
                  className="px-2.5 py-1 rounded border border-slate-300 disabled:opacity-50"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </div>
      )}
    </AppShell>
  );
}
