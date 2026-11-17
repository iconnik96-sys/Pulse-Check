import type { IncidentStatus, MonitorStatus } from '../types/api';

type AnyStatus = MonitorStatus | IncidentStatus;

const STATUS_STYLES: Record<AnyStatus, { bg: string; text: string; dot: string; label: string }> = {
  UP: { bg: 'bg-emerald-50', text: 'text-emerald-700', dot: 'bg-emerald-500', label: 'UP' },
  DOWN: { bg: 'bg-red-50', text: 'text-red-700', dot: 'bg-red-500', label: 'DOWN' },
  SLOW: { bg: 'bg-amber-50', text: 'text-amber-700', dot: 'bg-amber-500', label: 'SLOW' },
  PAUSED: { bg: 'bg-slate-100', text: 'text-slate-600', dot: 'bg-slate-400', label: 'PAUSED' },
  PENDING: { bg: 'bg-slate-100', text: 'text-slate-600', dot: 'bg-slate-400', label: 'PENDING' },
  OPEN: { bg: 'bg-red-50', text: 'text-red-700', dot: 'bg-red-500', label: 'OPEN' },
  RESOLVED: { bg: 'bg-emerald-50', text: 'text-emerald-700', dot: 'bg-emerald-500', label: 'RESOLVED' },
};

export function StatusBadge({ status }: { status: AnyStatus }) {
  const style = STATUS_STYLES[status];
  return (
    <span
      className={`inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-medium ${style.bg} ${style.text}`}
    >
      <span className={`h-1.5 w-1.5 rounded-full ${style.dot}`} />
      {style.label}
    </span>
  );
}
