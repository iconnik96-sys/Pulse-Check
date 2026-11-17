import { useCallback, useEffect, useRef, useState } from 'react';

export interface UseLivePollingOptions {
  intervalMs?: number;
  enabled?: boolean;
}

export interface UseLivePollingResult<T> {
  data: T | null;
  setData: React.Dispatch<React.SetStateAction<T | null>>;
  loading: boolean;
  error: string | null;
  lastUpdatedAt: number | null;
  isTabVisible: boolean;
  refresh: () => Promise<void>;
}

/**
 * Lightweight polling hook using setInterval:
 * - Prevents overlapping requests with an in-flight guard
 * - Pauses polling while the browser tab is hidden and refreshes immediately on return
 * - Retains last successfully fetched data when a polling request fails
 * - Cleans up timers and event listeners on unmount
 */
export function useLivePolling<T>(
  fetcher: () => Promise<T>,
  options: UseLivePollingOptions = {}
): UseLivePollingResult<T> {
  const { intervalMs = 5000, enabled = true } = options;

  const [data, setData] = useState<T | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [lastUpdatedAt, setLastUpdatedAt] = useState<number | null>(null);
  const [isTabVisible, setIsTabVisible] = useState<boolean>(() =>
    typeof document === 'undefined' ? true : document.visibilityState !== 'hidden'
  );

  const fetcherRef = useRef(fetcher);
  fetcherRef.current = fetcher;

  const inFlightRef = useRef(false);
  const mountedRef = useRef(true);

  const executeFetch = useCallback(async () => {
    if (!enabled || inFlightRef.current) {
      return;
    }

    inFlightRef.current = true;
    try {
      const next = await fetcherRef.current();
      if (!mountedRef.current) return;
      setData(next);
      setError(null);
      setLastUpdatedAt(Date.now());
    } catch (err) {
      if (!mountedRef.current) return;
      setError(err instanceof Error ? err.message : 'Unable to refresh live data.');
    } finally {
      inFlightRef.current = false;
      if (mountedRef.current) {
        setLoading(false);
      }
    }
  }, [enabled]);

  useEffect(() => {
    mountedRef.current = true;
    if (!enabled) {
      setLoading(false);
      return () => {
        mountedRef.current = false;
      };
    }

    void executeFetch();

    const intervalId = window.setInterval(() => {
      if (typeof document !== 'undefined' && document.visibilityState === 'hidden') {
        return;
      }
      void executeFetch();
    }, intervalMs);

    const handleVisibilityChange = () => {
      const visible = document.visibilityState !== 'hidden';
      if (!mountedRef.current) return;
      setIsTabVisible(visible);
      if (visible) {
        void executeFetch();
      }
    };

    document.addEventListener('visibilitychange', handleVisibilityChange);

    return () => {
      mountedRef.current = false;
      window.clearInterval(intervalId);
      document.removeEventListener('visibilitychange', handleVisibilityChange);
    };
  }, [enabled, intervalMs, executeFetch]);

  return {
    data,
    setData,
    loading,
    error,
    lastUpdatedAt,
    isTabVisible,
    refresh: executeFetch,
  };
}
