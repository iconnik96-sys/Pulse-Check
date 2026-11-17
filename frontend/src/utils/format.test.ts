import { describe, expect, it } from 'vitest';
import { formatRelativeTime, mergeChartPoints } from './format';
import type { ResponseTimePoint } from '../types/api';

describe('formatRelativeTime', () => {
  it('formats seconds, minutes, and null timestamps accurately', () => {
    const now = new Date('2026-12-02T12:00:30Z').getTime();

    expect(formatRelativeTime(null, now)).toBe('Never checked');
    expect(formatRelativeTime('2026-12-02T12:00:28Z', now)).toBe('Checked just now');
    expect(formatRelativeTime('2026-12-02T12:00:18Z', now)).toBe('Checked 12s ago');
    expect(formatRelativeTime('2026-12-02T11:57:30Z', now)).toBe('Checked 3m ago');
  });
});

describe('mergeChartPoints', () => {
  it('appends only new points without duplicating existing timestamps', () => {
    const existing: ResponseTimePoint[] = [
      { checkedAt: '2026-12-02T12:00:00Z', responseTimeMs: 110, status: 'UP' },
      { checkedAt: '2026-12-02T12:01:00Z', responseTimeMs: 120, status: 'UP' },
    ];
    const incoming: ResponseTimePoint[] = [
      { checkedAt: '2026-12-02T12:01:00Z', responseTimeMs: 120, status: 'UP' }, // duplicate
      { checkedAt: '2026-12-02T12:02:00Z', responseTimeMs: 140, status: 'UP' }, // new
    ];

    const merged = mergeChartPoints(existing, incoming);
    expect(merged).toHaveLength(3);
    expect(merged.map((p) => p.checkedAt)).toEqual([
      '2026-12-02T12:00:00Z',
      '2026-12-02T12:01:00Z',
      '2026-12-02T12:02:00Z',
    ]);
  });

  it('returns the exact same array reference when no new points exist', () => {
    const existing: ResponseTimePoint[] = [
      { checkedAt: '2026-12-02T12:00:00Z', responseTimeMs: 110, status: 'UP' },
    ];
    const merged = mergeChartPoints(existing, [...existing]);
    expect(merged).toBe(existing);
  });
});
