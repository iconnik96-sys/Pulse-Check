import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Edit2, Pause, Play, Trash2 } from 'lucide-react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { AppShell } from '../components/AppShell';
import { LiveStatusBar } from '../components/LiveStatusBar';
import { StatusBadge } from '../components/StatusBadge';
import {
  deleteMonitor,
  fetchMonitor,
  fetchMonitorHistory,
  fetchMonitorResponseTimes,
  fetchMonitorUptime,
  pauseMonitor,
  resumeMonitor,
} from '../api/endpoints';
import { useLiveClock } from '../hooks/useLiveClock';
import { useLivePolling } from '../hooks/useLivePolling';
import type {
  Monitor,
  MonitoringResult,
  PagedResponse,
  ResponseTimePoint,
  UptimeSummary,
} from '../types/api';
import {
  formatInterval,
  formatRelativeTime,
  formatShortTime,
  formatTimestamp,
  formatUptime,
  mergeChartPoints,
} from '../utils/format';

interface DetailPayload {
  monitor: Monitor;
  uptime: UptimeSummary;
  responseTimes: ResponseTimePoint[];
  history: PagedResponse<MonitoringResult>;
}

export function MonitorDetailPage() {
  const { id } = useParams();
  const monitorId = Number(id);
  const navigate = useNavigate();
  const nowMs = useLiveClock(1000);

  const [range, setRange] = useState<'24h' | '7d'>('24h');
  const [page, setPage] = useState(0);
  const [chartPoints, setChartPoints] = useState<ResponseTimePoint[]>([]);
  const [actionError, setActionError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  // Reset accumulated chart points when switching monitor or time window
  useEffect(() => {
    setChartPoints([]);
  }, [monitorId, range]);

  const fetcher = useCallback(async (): Promise<DetailPayload> => {
    const [monitor, uptime, responseTimes, history] = await Promise.all([
      fetchMonitor(monitorId),
      fetchMonitorUptime(monitorId),
      fetchMonitorResponseTimes(monitorId, range),
      fetchMonitorHistory(monitorId, page, 15, range),
    ]);
    return { monitor, uptime, responseTimes, history };
  }, [monitorId, range, page]);

  const { data, setData, loading, error, lastUpdatedAt, isTabVisible, refresh } =
    useLivePolling<DetailPayload>(fetcher, { intervalMs: 5000 });

  // Refresh immediately when range or page changes
  useEffect(() => {
    void refresh();
  }, [range, page, refresh]);

  // Append newly arrived points without duplicating historical timestamps
  useEffect(() => {
    if (data?.responseTimes) {
      setChartPoints((prev) => mergeChartPoints(prev, data.responseTimes));
    }
  }, [data?.responseTimes]);

  const monitor = data?.monitor ?? null;
  const uptime = data?.uptime ?? null;
  const history = data?.history ?? null;

  const handleTogglePause = async () => {
    if (!monitor) return;
    setBusy(true);
    setActionError(null);
    try {
      const updated =
        monitor.currentStatus === 'PAUSED'
          ? await resumeMonitor(monitor.id)
          : await pauseMonitor(monitor.id);
      setData((prev) => (prev ? { ...prev, monitor: updated } : prev));
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Action failed.');
    } finally {
      setBusy(false);
    }
  };

  const handleDelete = async () => {
    if (!monitor) return;
    if (!window.confirm(`Delete "${monitor.name}"? Historical records will be preserved.`)) return;
    setBusy(true);
    try {
      await deleteMonitor(monitor.id);
      navigate('/monitors');
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Delete failed.');
      setBusy(false);
    }
  };

  const chartData = chartPoints
    .filter((p) => p.responseTimeMs !== null)
    .map((p) => ({
      time: formatShortTime(p.checkedAt),
      ms: p.responseTimeMs,
    }));

  return (
    <AppShell title={monitor ? monitor.name : 'Monitor Details'}>
      <LiveStatusBar
        nowMs={nowMs}
        lastUpdatedAt={lastUpdatedAt}
        isTabVisible={isTabVisible}
        error={error}
      />

      <Link
        to="/monitors"
        className="inline-flex items-center gap-1.5 text-sm text-slate-600 hover:text-slate-900 mb-4"
      >
        <ArrowLeft className="h-4 w-4" />
        <span>Back to monitors</span>
      </Link>

      {loading && !monitor ? (
        <div className="text-sm text-slate-500 py-12 text-center">Loading monitor details...</div>
      ) : error && !monitor ? (
        <div className="p-4 rounded-md bg-red-50 border border-red-200 text-sm text-red-700">{error}</div>
      ) : monitor ? (
        <div className="space-y-6">
          {(actionError || error) && (
            <div className="p-3 rounded-md bg-amber-50 border border-amber-200 text-xs text-amber-800">
              {actionError || `Live refresh failed (${error}). Showing last fetched data.`}
            </div>
          )}

          <div className="bg-white border border-slate-200 rounded-lg p-5 flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div className="min-w-0">
              <div className="flex items-center gap-3">
                <h2 className="text-lg font-semibold text-slate-900 truncate">{monitor.name}</h2>
                <StatusBadge status={monitor.currentStatus} />
              </div>
              <div className="mt-1 text-xs font-mono text-slate-500 break-all">{monitor.url}</div>
              <div className="mt-2 text-xs text-slate-500">
                Interval: {formatInterval(monitor.intervalSeconds)} ·{' '}
                {formatRelativeTime(monitor.lastCheckedAt, nowMs)}
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-2 shrink-0">
              <button
                type="button"
                disabled={busy}
                onClick={handleTogglePause}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-md border border-slate-300 text-sm text-slate-700 hover:bg-slate-50 disabled:opacity-50"
              >
                {monitor.currentStatus === 'PAUSED' ? (
                  <>
                    <Play className="h-4 w-4" />
                    <span>Resume</span>
                  </>
                ) : (
                  <>
                    <Pause className="h-4 w-4" />
                    <span>Pause</span>
                  </>
                )}
              </button>
              <Link
                to={`/monitors/${monitor.id}/edit`}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-md border border-slate-300 text-sm text-slate-700 hover:bg-slate-50"
              >
                <Edit2 className="h-4 w-4" />
                <span>Edit</span>
              </Link>
              <button
                type="button"
                disabled={busy}
                onClick={handleDelete}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-md border border-red-200 text-sm text-red-600 hover:bg-red-50 disabled:opacity-50"
              >
                <Trash2 className="h-4 w-4" />
                <span>Delete</span>
              </button>
            </div>
          </div>

          {uptime && (
            <div className="bg-white border border-slate-200 rounded-lg grid grid-cols-1 sm:grid-cols-3 divide-y sm:divide-y-0 sm:divide-x divide-slate-200">
              <div className="p-4">
                <div className="text-xs text-slate-500">24-hour uptime</div>
                <div className="mt-1 text-xl font-semibold text-slate-900">{formatUptime(uptime.uptime24h)}</div>
                <div className="text-xs text-slate-400">{uptime.totalChecks24h} checks</div>
              </div>
              <div className="p-4">
                <div className="text-xs text-slate-500">7-day uptime</div>
                <div className="mt-1 text-xl font-semibold text-slate-900">{formatUptime(uptime.uptime7d)}</div>
                <div className="text-xs text-slate-400">{uptime.totalChecks7d} checks</div>
              </div>
              <div className="p-4">
                <div className="text-xs text-slate-500">30-day uptime</div>
                <div className="mt-1 text-xl font-semibold text-slate-900">{formatUptime(uptime.uptime30d)}</div>
                <div className="text-xs text-slate-400">{uptime.totalChecks30d} checks</div>
              </div>
            </div>
          )}

          <div className="bg-white border border-slate-200 rounded-lg p-5">
            <div className="flex items-center justify-between mb-4">
              <h3 className="text-sm font-semibold text-slate-900">Response Time (ms)</h3>
              <div className="inline-flex rounded-md border border-slate-200 overflow-hidden text-xs">
                <button
                  type="button"
                  onClick={() => {
                    setRange('24h');
                    setPage(0);
                  }}
                  className={`px-3 py-1 ${range === '24h' ? 'bg-slate-900 text-white' : 'bg-white text-slate-600'}`}
                >
                  24h
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setRange('7d');
                    setPage(0);
                  }}
                  className={`px-3 py-1 ${range === '7d' ? 'bg-slate-900 text-white' : 'bg-white text-slate-600'}`}
                >
                  7d
                </button>
              </div>
            </div>

            {chartData.length === 0 ? (
              <div className="h-48 flex items-center justify-center text-sm text-slate-500">
                No check measurements recorded in this window yet.
              </div>
            ) : (
              <div className="h-56 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={chartData}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                    <XAxis dataKey="time" tick={{ fontSize: 11, fill: '#64748b' }} />
                    <YAxis tick={{ fontSize: 11, fill: '#64748b' }} unit="ms" />
                    <Tooltip />
                    <Area
                      type="monotone"
                      dataKey="ms"
                      stroke="#0f172a"
                      fill="#e2e8f0"
                      strokeWidth={2}
                      isAnimationActive={false}
                    />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            )}
          </div>

          <div className="bg-white border border-slate-200 rounded-lg overflow-hidden">
            <div className="px-4 py-3 border-b border-slate-200">
              <h3 className="text-sm font-semibold text-slate-900">Check History</h3>
            </div>
            {!history || history.content.length === 0 ? (
              <div className="p-6 text-sm text-slate-500 text-center">No check history recorded yet.</div>
            ) : (
              <>
                <div className="overflow-x-auto">
                  <table className="w-full text-left border-collapse text-sm">
                    <thead>
                      <tr className="border-b border-slate-200 bg-slate-50 text-xs font-medium text-slate-500 uppercase">
                        <th className="py-2.5 px-4">Timestamp</th>
                        <th className="py-2.5 px-4">Status</th>
                        <th className="py-2.5 px-4">HTTP</th>
                        <th className="py-2.5 px-4">Response</th>
                        <th className="py-2.5 px-4">Details</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {history.content.map((row) => (
                        <tr key={row.id}>
                          <td className="py-2.5 px-4 text-xs text-slate-600 whitespace-nowrap">
                            {formatTimestamp(row.checkedAt)}
                          </td>
                          <td className="py-2.5 px-4">
                            <StatusBadge status={row.status} />
                          </td>
                          <td className="py-2.5 px-4 font-mono text-xs text-slate-700">
                            {row.httpStatusCode ?? '--'}
                          </td>
                          <td className="py-2.5 px-4 font-mono text-xs text-slate-700">
                            {row.responseTimeMs !== null ? `${row.responseTimeMs} ms` : '--'}
                          </td>
                          <td className="py-2.5 px-4 text-xs font-mono text-red-600">
                            {row.errorMessage ?? 'OK'}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                {history.totalPages > 1 && (
                  <div className="px-4 py-3 border-t border-slate-200 flex items-center justify-between text-xs text-slate-600">
                    <span>
                      Page {history.page + 1} of {history.totalPages}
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
                        disabled={page + 1 >= history.totalPages}
                        onClick={() => setPage((p) => p + 1)}
                        className="px-2.5 py-1 rounded border border-slate-300 disabled:opacity-50"
                      >
                        Next
                      </button>
                    </div>
                  </div>
                )}
              </>
            )}
          </div>
        </div>
      ) : null}
    </AppShell>
  );
}
