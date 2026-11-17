import { useCallback } from 'react';
import { Link } from 'react-router-dom';
import { Plus, Server } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { LiveStatusBar } from '../components/LiveStatusBar';
import { StatusBadge } from '../components/StatusBadge';
import { fetchDashboardSummary, fetchIncidents, fetchMonitors } from '../api/endpoints';
import { useLiveClock } from '../hooks/useLiveClock';
import { useLivePolling } from '../hooks/useLivePolling';
import type { DashboardSummary, Incident, Monitor } from '../types/api';
import {
  formatDuration,
  formatInterval,
  formatRelativeTime,
  formatTimestamp,
  formatUptime,
} from '../utils/format';

interface DashboardData {
  summary: DashboardSummary;
  monitors: Monitor[];
  incidents: Incident[];
}

export function DashboardPage() {
  const nowMs = useLiveClock(1000);

  const fetchDashboard = useCallback(async (): Promise<DashboardData> => {
    const [summary, monitors, incidentsPage] = await Promise.all([
      fetchDashboardSummary(),
      fetchMonitors(),
      fetchIncidents(0, 5, 'ALL'),
    ]);
    return { summary, monitors, incidents: incidentsPage.content };
  }, []);

  const { data, loading, error, lastUpdatedAt, isTabVisible } = useLivePolling(fetchDashboard, {
    intervalMs: 5000,
  });

  const summary = data?.summary ?? null;
  const monitors = data?.monitors ?? [];
  const incidents = data?.incidents ?? [];

  return (
    <AppShell title="Dashboard">
      <LiveStatusBar
        nowMs={nowMs}
        lastUpdatedAt={lastUpdatedAt}
        isTabVisible={isTabVisible}
        error={error}
      />

      {error && data && (
        <div className="mb-4 p-3 rounded-md bg-amber-50 border border-amber-200 text-xs text-amber-800">
          Live refresh failed ({error}). Showing last fetched data.
        </div>
      )}

      {loading && !data ? (
        <div className="text-sm text-slate-500 py-12 text-center">Loading monitoring overview...</div>
      ) : error && !data ? (
        <div className="p-4 rounded-md bg-red-50 border border-red-200 text-sm text-red-700">
          {error}
        </div>
      ) : monitors.length === 0 ? (
        <div className="bg-white border border-slate-200 rounded-lg p-10 text-center max-w-lg mx-auto mt-8">
          <Server className="h-8 w-8 text-slate-400 mx-auto mb-3" />
          <h2 className="text-base font-semibold text-slate-900">No monitors configured yet</h2>
          <p className="mt-1.5 text-sm text-slate-600">
            Add your first website or API URL to start tracking availability, response times, and incidents.
          </p>
          <Link
            to="/monitors/new"
            className="mt-5 inline-flex items-center gap-1.5 px-4 py-2 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800"
          >
            <Plus className="h-4 w-4" />
            <span>Add your first monitor</span>
          </Link>
        </div>
      ) : (
        <div className="space-y-6">
          {summary && (
            <div className="bg-white border border-slate-200 rounded-lg grid grid-cols-2 sm:grid-cols-5 divide-y sm:divide-y-0 sm:divide-x divide-slate-200">
              <div className="p-4">
                <div className="text-xs text-slate-500">Total Monitors</div>
                <div className="mt-1 text-2xl font-semibold text-slate-900">{summary.totalMonitors}</div>
              </div>
              <div className="p-4">
                <div className="text-xs text-slate-500">Currently UP</div>
                <div className="mt-1 text-2xl font-semibold text-emerald-600">{summary.upCount}</div>
              </div>
              <div className="p-4">
                <div className="text-xs text-slate-500">Currently DOWN</div>
                <div className="mt-1 text-2xl font-semibold text-red-600">{summary.downCount}</div>
              </div>
              <div className="p-4">
                <div className="text-xs text-slate-500">Currently SLOW</div>
                <div className="mt-1 text-2xl font-semibold text-amber-600">{summary.slowCount}</div>
              </div>
              <div className="p-4 col-span-2 sm:col-span-1">
                <div className="text-xs text-slate-500">24h Uptime</div>
                <div className="mt-1 text-2xl font-semibold text-slate-900">
                  {formatUptime(summary.overallUptime24h)}
                </div>
              </div>
            </div>
          )}

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            <div className="lg:col-span-2 bg-white border border-slate-200 rounded-lg overflow-hidden">
              <div className="px-4 py-3 border-b border-slate-200 flex items-center justify-between">
                <h2 className="text-sm font-semibold text-slate-900">Monitored Services</h2>
                <Link to="/monitors" className="text-xs font-medium text-slate-600 hover:text-slate-900">
                  View all
                </Link>
              </div>
              <div className="divide-y divide-slate-100">
                {monitors.slice(0, 8).map((m) => (
                  <Link
                    key={m.id}
                    to={`/monitors/${m.id}`}
                    className="px-4 py-3 flex items-center justify-between gap-4 hover:bg-slate-50 transition-colors"
                  >
                    <div className="min-w-0">
                      <div className="text-sm font-medium text-slate-900 truncate">{m.name}</div>
                      <div className="text-xs font-mono text-slate-500 truncate">{m.url}</div>
                      <div className="text-[11px] text-slate-400 mt-0.5">
                        {formatRelativeTime(m.lastCheckedAt, nowMs)}
                      </div>
                    </div>
                    <div className="flex items-center gap-3 shrink-0">
                      <span className="hidden sm:inline text-xs font-mono text-slate-500">
                        {m.lastResponseTimeMs !== null ? `${m.lastResponseTimeMs} ms` : '--'}
                      </span>
                      <span className="hidden md:inline text-xs text-slate-400">
                        {formatInterval(m.intervalSeconds)}
                      </span>
                      <StatusBadge status={m.currentStatus} />
                    </div>
                  </Link>
                ))}
              </div>
            </div>

            <div className="bg-white border border-slate-200 rounded-lg overflow-hidden">
              <div className="px-4 py-3 border-b border-slate-200 flex items-center justify-between">
                <h2 className="text-sm font-semibold text-slate-900">Recent Incidents</h2>
                <Link to="/incidents" className="text-xs font-medium text-slate-600 hover:text-slate-900">
                  History
                </Link>
              </div>
              {incidents.length === 0 ? (
                <div className="p-6 text-sm text-slate-500 text-center">
                  No incidents recorded yet.
                </div>
              ) : (
                <div className="divide-y divide-slate-100">
                  {incidents.map((inc) => (
                    <div key={inc.id} className="px-4 py-3">
                      <div className="flex items-center justify-between gap-2">
                        <Link
                          to={`/monitors/${inc.monitorId}`}
                          className="text-sm font-medium text-slate-900 hover:underline truncate"
                        >
                          {inc.monitorName}
                        </Link>
                        <StatusBadge status={inc.status} />
                      </div>
                      <div className="mt-1 text-xs text-slate-500">
                        {formatTimestamp(inc.startedAt)} · {formatDuration(inc.durationSeconds)}
                      </div>
                      {inc.errorDetails && (
                        <div className="mt-1 text-xs font-mono text-red-600 truncate">
                          {inc.errorDetails}
                        </div>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </AppShell>
  );
}
