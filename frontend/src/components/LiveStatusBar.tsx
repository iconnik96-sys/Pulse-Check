import { formatClockTime, formatRelativeTime } from '../utils/format';

interface LiveStatusBarProps {
  nowMs: number;
  lastUpdatedAt: number | null;
  isTabVisible: boolean;
  error: string | null;
}

export function LiveStatusBar({
  nowMs,
  lastUpdatedAt,
  isTabVisible,
  error,
}: LiveStatusBarProps) {
  const lastUpdatedIso = lastUpdatedAt ? new Date(lastUpdatedAt).toISOString() : null;

  return (
    <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500 mb-4">
      <div className="flex items-center gap-2.5">
        {error ? (
          <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-amber-50 text-amber-700 font-medium">
            <span className="h-1.5 w-1.5 rounded-full bg-amber-500" />
            Reconnecting
          </span>
        ) : !isTabVisible ? (
          <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-slate-100 text-slate-600 font-medium">
            <span className="h-1.5 w-1.5 rounded-full bg-slate-400" />
            Paused
          </span>
        ) : (
          <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-emerald-50 text-emerald-700 font-medium">
            <span className="h-1.5 w-1.5 rounded-full bg-emerald-500 animate-pulse" />
            LIVE
          </span>
        )}
        <span>
          {lastUpdatedIso ? formatRelativeTime(lastUpdatedIso, nowMs, 'Updated') : 'Syncing...'}
        </span>
      </div>

      <div className="font-mono text-slate-500">{formatClockTime(nowMs)}</div>
    </div>
  );
}
