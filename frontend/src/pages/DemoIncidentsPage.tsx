import { useCallback } from 'react';
import { Link } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { LiveStatusBar } from '../components/LiveStatusBar';
import { StatusBadge } from '../components/StatusBadge';
import { fetchDemoDashboard } from '../api/endpoints';
import { useLiveClock } from '../hooks/useLiveClock';
import { useLivePolling } from '../hooks/useLivePolling';
import type { DemoDashboardResponse } from '../types/api';
import { formatDuration, formatTimestamp } from '../utils/format';

export function DemoIncidentsPage() {
  const nowMs = useLiveClock(1000);
  const fetcher = useCallback(() => fetchDemoDashboard(), []);
  const { data, loading, error, lastUpdatedAt, isTabVisible } =
    useLivePolling<DemoDashboardResponse>(fetcher, { intervalMs: 5000 });

  const incidents = data?.recentIncidents ?? [];

  return (
    <AppShell title="Incidents" mode="demo">
      <LiveStatusBar
        nowMs={nowMs}
        lastUpdatedAt={lastUpdatedAt}
        isTabVisible={isTabVisible}
        error={error}
      />

      {loading && !data ? (
        <div className="text-sm text-slate-500 py-12 text-center">Loading incidents...</div>
      ) : error && !data ? (
        <div className="p-4 rounded-md bg-red-50 border border-red-200 text-sm text-red-700">{error}</div>
      ) : incidents.length === 0 ? (
        <div className="bg-white border border-slate-200 rounded-lg p-10 text-center text-sm text-slate-500">
          No incidents recorded yet.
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
                {incidents.map((inc) => (
                  <tr key={inc.id} className="hover:bg-slate-50">
                    <td className="py-3 px-4">
                      <Link
                        to={`/demo/monitors/${inc.monitorId}`}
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
        </div>
      )}
    </AppShell>
  );
}
