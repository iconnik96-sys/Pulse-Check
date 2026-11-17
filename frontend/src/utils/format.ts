import type { ResponseTimePoint } from '../types/api';

export function formatTimestamp(iso: string | null): string {
  if (!iso) return 'Never';
  const date = new Date(iso);
  return date.toLocaleString(undefined, {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
}

export function formatShortTime(iso: string): string {
  return new Date(iso).toLocaleTimeString(undefined, {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
}

export function formatClockTime(epochMs: number): string {
  return new Date(epochMs).toLocaleTimeString(undefined, {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
}

export function formatRelativeTime(iso: string | null, nowMs: number, prefix = 'Checked'): string {
  if (!iso) return 'Never checked';
  const diffSeconds = Math.max(0, Math.floor((nowMs - new Date(iso).getTime()) / 1000));
  if (diffSeconds < 5) return `${prefix} just now`;
  if (diffSeconds < 60) return `${prefix} ${diffSeconds}s ago`;
  const mins = Math.floor(diffSeconds / 60);
  if (mins < 60) return `${prefix} ${mins}m ago`;
  const hours = Math.floor(mins / 60);
  if (hours < 24) return `${prefix} ${hours}h ago`;
  const days = Math.floor(hours / 24);
  return `${prefix} ${days}d ago`;
}

export function formatDuration(seconds: number | null): string {
  if (seconds === null || seconds === undefined) return 'Ongoing';
  if (seconds < 60) return `${seconds}s`;
  const mins = Math.floor(seconds / 60);
  const remSec = seconds % 60;
  if (mins < 60) return remSec > 0 ? `${mins}m ${remSec}s` : `${mins}m`;
  const hours = Math.floor(mins / 60);
  const remMin = mins % 60;
  return `${hours}h ${remMin}m`;
}

export function formatUptime(value: number | null): string {
  if (value === null || value === undefined) return '--';
  return `${value.toFixed(2)}%`;
}

export function formatInterval(seconds: number): string {
  return seconds === 60 ? '1 min' : '5 min';
}

/**
 * Merges incoming response-time points into existing chart points without
 * duplicating timestamps, preserving historical data in chronological order.
 */
export function mergeChartPoints(
  existing: ResponseTimePoint[],
  incoming: ResponseTimePoint[]
): ResponseTimePoint[] {
  if (existing.length === 0) return incoming;
  if (incoming.length === 0) return existing;

  const seen = new Set(existing.map((p) => p.checkedAt));
  let added = false;
  const merged = [...existing];

  for (const point of incoming) {
    if (!seen.has(point.checkedAt)) {
      seen.add(point.checkedAt);
      merged.push(point);
      added = true;
    }
  }

  if (!added) {
    return existing;
  }

  merged.sort((a, b) => new Date(a.checkedAt).getTime() - new Date(b.checkedAt).getTime());
  return merged;
}
