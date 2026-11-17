import { useCallback, useState } from 'react';
import { Link } from 'react-router-dom';
import { Pause, Play, Plus, Trash2 } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { LiveStatusBar } from '../components/LiveStatusBar';
import { StatusBadge } from '../components/StatusBadge';
import { deleteMonitor, fetchMonitors, pauseMonitor, resumeMonitor } from '../api/endpoints';
import { useLiveClock } from '../hooks/useLiveClock';
import { useLivePolling } from '../hooks/useLivePolling';
import type { Monitor } from '../types/api';
import { formatInterval, formatRelativeTime } from '../utils/format';

export function MonitorsPage() {
  const nowMs = useLiveClock(1000);
  const fetcher = useCallback(() => fetchMonitors(), []);
  const {
    data: monitorsData,
    setData: setMonitors,
    loading,
    error,
    lastUpdatedAt,
    isTabVisible,
  } = useLivePolling<Monitor[]>(fetcher, { intervalMs: 5000 });

  const [actionError, setActionError] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<number | null>(null);

  const monitors = monitorsData ?? [];

  const handleTogglePause = async (monitor: Monitor) => {
    setBusyId(monitor.id);
    setActionError(null);
    try {
      const updated =
        monitor.currentStatus === 'PAUSED'
          ? await resumeMonitor(monitor.id)
          : await pauseMonitor(monitor.id);
      setMonitors((prev) => (prev ? prev.map((m) => (m.id === monitor.id ? updated : m)) : prev));
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Unable to update monitor status.');
    } finally {
      setBusyId(null);
    }
  };

  const handleDelete = async (monitor: Monitor) => {
    const confirmed = window.confirm(
      `Delete monitor "${monitor.name}"? Historical checks and incidents will be preserved.`
    );
    if (!confirmed) return;

    setBusyId(monitor.id);
    setActionError(null);
    try {
      await deleteMonitor(monitor.id);
      setMonitors((prev) => (prev ? prev.filter((m) => m.id !== monitor.id) : prev));
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Unable to delete monitor.');
    } finally {
      setBusyId(null);
    }
  };

  return (
    <AppShell title="Monitors">
      <LiveStatusBar
        nowMs={nowMs}
        lastUpdatedAt={lastUpdatedAt}
        isTabVisible={isTabVisible}
        error={error}
      />

      {(actionError || (error && !monitorsData)) && (
        <div className="mb-4 p-3 rounded-md bg-red-50 border border-red-200 text-sm text-red-700">
          {actionError || error}
        </div>
      )}

      {loading && !monitorsData ? (
        <div className="text-sm text-slate-500 py-12 text-center">Loading monitors...</div>
      ) : monitors.length === 0 ? (
        <div className="bg-white border border-slate-200 rounded-lg p-10 text-center max-w-lg mx-auto mt-6">
          <h2 className="text-base font-semibold text-slate-900">No monitors yet</h2>
          <p className="mt-1 text-sm text-slate-600">
            Create a monitor to begin automatic availability checks.
          </p>
          <Link
            to="/monitors/new"
            className="mt-4 inline-flex items-center gap-1.5 px-4 py-2 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800"
          >
            <Plus className="h-4 w-4" />
            <span>Add Monitor</span>
          </Link>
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
                  <th className="py-3 px-4 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 text-sm">
                {monitors.map((m) => (
                  <tr key={m.id} className="hover:bg-slate-50">
                    <td className="py-3 px-4 max-w-xs">
                      <Link
                        to={`/monitors/${m.id}`}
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
                    <td className="py-3 px-4 text-right">
                      <div className="inline-flex items-center gap-1">
                        <button
                          type="button"
                          disabled={busyId === m.id}
                          onClick={() => handleTogglePause(m)}
                          title={m.currentStatus === 'PAUSED' ? 'Resume monitoring' : 'Pause monitoring'}
                          className="p-1.5 rounded text-slate-500 hover:text-slate-900 hover:bg-slate-100 disabled:opacity-50"
                        >
                          {m.currentStatus === 'PAUSED' ? (
                            <Play className="h-4 w-4" />
                          ) : (
                            <Pause className="h-4 w-4" />
                          )}
                        </button>
                        <button
                          type="button"
                          disabled={busyId === m.id}
                          onClick={() => handleDelete(m)}
                          title="Delete monitor"
                          className="p-1.5 rounded text-slate-500 hover:text-red-600 hover:bg-red-50 disabled:opacity-50"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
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
