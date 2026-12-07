import { useCallback } from 'react';
import { Link } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { LiveStatusBar } from '../components/LiveStatusBar';
import { StatusBadge } from '../components/StatusBadge';
import { fetchDemoDashboard } from '../api/endpoints';
import { useLiveClock } from '../hooks/useLiveClock';
import { useLivePolling } from '../hooks/useLivePolling';
import type { DemoDashboardResponse } from '../types/api';
import { formatInterval, formatRelativeTime } from '../utils/format';

export function DemoMonitorsPage() {
  const nowMs = useLiveClock(1000);
  const fetcher = useCallback(() => fetchDemoDashboard(), []);
  const { data, loading, error, lastUpdatedAt, isTabVisible } =
    useLivePolling<DemoDashboardResponse>(fetcher, { intervalMs: 5000 });

  const monitors = data?.monitors ?? [];

  return (
    <AppShell title="Monitors" mode="demo">
      <LiveStatusBar
        nowMs={nowMs}
        lastUpdatedAt={lastUpdatedAt}
        isTabVisible={isTabVisible}
        error={error}
      />

      {loading && !data ? (
        <div className="text-sm text-slate-500 py-12 text-center">Loading monitors...</div>
      ) : error && !data ? (
        <div className="p-4 rounded-md bg-red-50 border border-red-200 text-sm text-red-700">{error}</div>
      ) : monitors.length === 0 ? (
        <div className="bg-white border border-slate-200 rounded-lg p-10 text-center text-sm text-slate-500">
          No showcase monitors available yet.
        </div>
      ) : (
        <div className="bg-white border border-slate-200 rounded-lg overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="border-b border-slate-200 bg-slate-50 text-xs font-medium text-slate-500 uppercase tracking-wider">
                  <th className="py-3 px-4">Monitor</th>
                  <th className="py-3 px-4">Status</th>
                  <th className="py-3 px-4 hidden sm:table-cell">Interval</th>
                  <th className="py-3 px-4 hidden md:table-cell">Latency</th>
                  <th className="py-3 px-4 hidden lg:table-cell">Last Checked</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 text-sm">
                {monitors.map((m) => (
                  <tr key={m.id} className="hover:bg-slate-50">
                    <td className="py-3 px-4 max-w-xs">
                      <Link
                        to={`/demo/monitors/${m.id}`}
                        className="font-medium text-slate-900 hover:underline block truncate"
                      >
                        {m.name}
                      </Link>
                      <span className="text-xs font-mono text-slate-500 block truncate">{m.url}</span>
                    </td>
                    <td className="py-3 px-4">
                      <StatusBadge status={m.currentStatus} />
                    </td>
                    <td className="py-3 px-4 hidden sm:table-cell text-slate-600">
                      {formatInterval(m.intervalSeconds)}
                    </td>
                    <td className="py-3 px-4 hidden md:table-cell font-mono text-slate-600">
                      {m.lastResponseTimeMs !== null ? `${m.lastResponseTimeMs} ms` : '--'}
                    </td>
                    <td className="py-3 px-4 hidden lg:table-cell text-xs text-slate-500">
                      {formatRelativeTime(m.lastCheckedAt, nowMs)}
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
