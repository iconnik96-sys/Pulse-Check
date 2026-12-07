import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Activity, ArrowLeft, Eye } from 'lucide-react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { LiveStatusBar } from '../components/LiveStatusBar';
import { StatusBadge } from '../components/StatusBadge';
import {
  fetchDemoMonitor,
  fetchDemoMonitorHistory,
  fetchDemoMonitorResponseTimes,
  fetchDemoMonitorUptime,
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

interface DemoDetailPayload {
  monitor: Monitor;
  uptime: UptimeSummary;
  responseTimes: ResponseTimePoint[];
  history: PagedResponse<MonitoringResult>;
}

export function DemoMonitorDetailPage() {
  const { id } = useParams();
  const monitorId = Number(id);
  const nowMs = useLiveClock(1000);

  const [range, setRange] = useState<'24h' | '7d'>('24h');
  const [page, setPage] = useState(0);
  const [chartPoints, setChartPoints] = useState<ResponseTimePoint[]>([]);

  useEffect(() => {
    setChartPoints([]);
  }, [monitorId, range]);

  const fetcher = useCallback(async (): Promise<DemoDetailPayload> => {
    const [monitor, uptime, responseTimes, history] = await Promise.all([
      fetchDemoMonitor(monitorId),
      fetchDemoMonitorUptime(monitorId),
      fetchDemoMonitorResponseTimes(monitorId, range),
      fetchDemoMonitorHistory(monitorId, page, 15, range),
    ]);
    return { monitor, uptime, responseTimes, history };
  }, [monitorId, range, page]);

  const { data, loading, error, lastUpdatedAt, isTabVisible, refresh } =
    useLivePolling<DemoDetailPayload>(fetcher, { intervalMs: 5000 });

  useEffect(() => {
    void refresh();
  }, [range, page, refresh]);

  useEffect(() => {
    if (data?.responseTimes) {
      setChartPoints((prev) => mergeChartPoints(prev, data.responseTimes));
    }
  }, [data?.responseTimes]);

  const monitor = data?.monitor ?? null;
  const uptime = data?.uptime ?? null;
  const history = data?.history ?? null;

  const chartData = chartPoints
    .filter((p) => p.responseTimeMs !== null)
    .map((p) => ({
      time: formatShortTime(p.checkedAt),
      ms: p.responseTimeMs,
    }));

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="bg-white border-b border-slate-200 sticky top-0 z-20">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <Link to="/" className="flex items-center gap-2 font-semibold text-slate-900">
              <Activity className="h-5 w-5 text-emerald-600" />
              <span>PulseCheck</span>
            </Link>
            <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-slate-100 text-slate-700 text-xs font-medium">
              <Eye className="h-3.5 w-3.5" />
              Read-Only Demo
            </span>
          </div>
          <Link
            to="/register"
            className="px-3.5 py-1.5 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800"
          >
            Sign up
          </Link>
        </div>
      </header>

      <main className="max-w-6xl mx-auto px-4 sm:px-6 py-6">
        <LiveStatusBar
          nowMs={nowMs}
          lastUpdatedAt={lastUpdatedAt}
          isTabVisible={isTabVisible}
          error={error}
        />

        <Link
          to="/demo"
          className="inline-flex items-center gap-1.5 text-sm text-slate-600 hover:text-slate-900 mb-4"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>Back to demo dashboard</span>
        </Link>

        {loading && !monitor ? (
          <div className="text-sm text-slate-500 py-12 text-center">Loading monitor details...</div>
        ) : error && !monitor ? (
          <div className="p-4 rounded-md bg-red-50 border border-red-200 text-sm text-red-700">{error}</div>
        ) : monitor ? (
          <div className="space-y-6">
            <div className="bg-white border border-slate-200 rounded-lg p-5">
              <div className="flex items-center gap-3">
                <h1 className="text-lg font-semibold text-slate-900">{monitor.name}</h1>
                <StatusBadge status={monitor.currentStatus} />
              </div>
              <div className="mt-1 text-xs font-mono text-slate-500 break-all">{monitor.url}</div>
              <div className="mt-2 text-xs text-slate-500">
                Interval: {formatInterval(monitor.intervalSeconds)} ·{' '}
                {formatRelativeTime(monitor.lastCheckedAt, nowMs)}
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
                <h2 className="text-sm font-semibold text-slate-900">Response Time (ms)</h2>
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
                <h2 className="text-sm font-semibold text-slate-900">Check History</h2>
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
      </main>
    </div>
  );
}
