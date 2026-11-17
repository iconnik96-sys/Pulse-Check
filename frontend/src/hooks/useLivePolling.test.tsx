import { act, renderHook } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { useLivePolling } from './useLivePolling';

describe('useLivePolling', () => {
  beforeEach(() => {
    vi.useFakeTimers();
    Object.defineProperty(document, 'visibilityState', {
      configurable: true,
      get: () => 'visible',
    });
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('polls on interval and cleans up on unmount', async () => {
    const fetcher = vi.fn().mockResolvedValue({ count: 1 });
    const { result, unmount } = renderHook(() =>
      useLivePolling(fetcher, { intervalMs: 5000 })
    );

    await act(async () => {
      await Promise.resolve();
    });
    expect(fetcher).toHaveBeenCalledTimes(1);
    expect(result.current.data).toEqual({ count: 1 });

    await act(async () => {
      vi.advanceTimersByTime(5000);
      await Promise.resolve();
    });
    expect(fetcher).toHaveBeenCalledTimes(2);

    unmount();
    await act(async () => {
      vi.advanceTimersByTime(10000);
      await Promise.resolve();
    });
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it('prevents overlapping requests when previous fetch is still in flight', async () => {
    let resolveFirst: ((val: string) => void) | undefined;
    const fetcher = vi.fn(
      () =>
        new Promise<string>((resolve) => {
          resolveFirst = resolve;
        })
    );

    renderHook(() => useLivePolling(fetcher, { intervalMs: 5000 }));
    expect(fetcher).toHaveBeenCalledTimes(1);

    await act(async () => {
      vi.advanceTimersByTime(5000);
    });
    // Still 1 because first request has not resolved yet
    expect(fetcher).toHaveBeenCalledTimes(1);

    await act(async () => {
      resolveFirst?.('done');
      await Promise.resolve();
    });

    await act(async () => {
      vi.advanceTimersByTime(5000);
      await Promise.resolve();
    });
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it('pauses when tab is hidden and refreshes immediately when visible again', async () => {
    let visibleState: DocumentVisibilityState = 'visible';
    Object.defineProperty(document, 'visibilityState', {
      configurable: true,
      get: () => visibleState,
    });

    const fetcher = vi.fn().mockResolvedValue('ok');
    renderHook(() => useLivePolling(fetcher, { intervalMs: 5000 }));

    await act(async () => {
      await Promise.resolve();
    });
    expect(fetcher).toHaveBeenCalledTimes(1);

    // Hide tab
    visibleState = 'hidden';
    await act(async () => {
      document.dispatchEvent(new Event('visibilitychange'));
      vi.advanceTimersByTime(15000);
      await Promise.resolve();
    });
    expect(fetcher).toHaveBeenCalledTimes(1);

    // Show tab -> triggers immediate refresh
    visibleState = 'visible';
    await act(async () => {
      document.dispatchEvent(new Event('visibilitychange'));
      await Promise.resolve();
    });
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it('retains last successfully fetched data when an error occurs', async () => {
    const fetcher = vi
      .fn()
      .mockResolvedValueOnce({ status: 'UP' })
      .mockRejectedValueOnce(new Error('Network offline'));

    const { result } = renderHook(() => useLivePolling(fetcher, { intervalMs: 5000 }));

    await act(async () => {
      await Promise.resolve();
    });
    expect(result.current.data).toEqual({ status: 'UP' });
    expect(result.current.error).toBeNull();

    await act(async () => {
      vi.advanceTimersByTime(5000);
      await Promise.resolve();
    });
    expect(result.current.data).toEqual({ status: 'UP' });
    expect(result.current.error).toBe('Network offline');
  });
});
