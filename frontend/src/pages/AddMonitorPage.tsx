import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import { AppShell } from '../components/AppShell';
import { ApiError } from '../api/client';
import { createMonitor, fetchMonitor, updateMonitor } from '../api/endpoints';

export function AddMonitorPage() {
  const { id } = useParams();
  const isEditing = Boolean(id);
  const navigate = useNavigate();

  const [name, setName] = useState('');
  const [url, setUrl] = useState('https://');
  const [intervalSeconds, setIntervalSeconds] = useState(300);
  const [loading, setLoading] = useState(isEditing);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    if (!id) return;
    fetchMonitor(Number(id))
      .then((m) => {
        setName(m.name);
        setUrl(m.url);
        setIntervalSeconds(m.intervalSeconds);
      })
      .catch((err) => {
        setError(err instanceof Error ? err.message : 'Unable to load monitor.');
      })
      .finally(() => setLoading(false));
  }, [id]);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setFieldErrors({});
    setSubmitting(true);

    try {
      if (isEditing && id) {
        await updateMonitor(Number(id), { name, url, intervalSeconds });
        navigate(`/monitors/${id}`);
      } else {
        const created = await createMonitor({ name, url, intervalSeconds });
        navigate(`/monitors/${created.id}`);
      }
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
        if (err.fieldErrors) setFieldErrors(err.fieldErrors);
      } else {
        setError('Unable to save monitor.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AppShell title={isEditing ? 'Edit Monitor' : 'Add Monitor'}>
      <div className="max-w-xl">
        <Link
          to={isEditing && id ? `/monitors/${id}` : '/monitors'}
          className="inline-flex items-center gap-1.5 text-sm text-slate-600 hover:text-slate-900 mb-4"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>Back</span>
        </Link>

        <div className="bg-white border border-slate-200 rounded-lg p-6">
          {loading ? (
            <div className="text-sm text-slate-500">Loading monitor settings...</div>
          ) : (
            <form onSubmit={handleSubmit} className="space-y-4">
              {error && (
                <div className="p-3 rounded-md bg-red-50 border border-red-200 text-sm text-red-700">
                  {error}
                </div>
              )}

              <div>
                <label htmlFor="monitor-name" className="block text-sm font-medium text-slate-700">
                  Friendly name
                </label>
                <input
                  id="monitor-name"
                  type="text"
                  required
                  minLength={2}
                  maxLength={120}
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Production API"
                  className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-slate-900 focus:outline-none"
                />
                {fieldErrors.name && <p className="mt-1 text-xs text-red-600">{fieldErrors.name}</p>}
              </div>

              <div>
                <label htmlFor="monitor-url" className="block text-sm font-medium text-slate-700">
                  Target URL (HTTP or HTTPS)
                </label>
                <input
                  id="monitor-url"
                  type="url"
                  required
                  value={url}
                  onChange={(e) => setUrl(e.target.value)}
                  placeholder="https://api.example.com/health"
                  className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2 text-sm font-mono focus:border-slate-900 focus:outline-none"
                />
                <p className="mt-1 text-xs text-slate-500">
                  Private IPs, localhost, and internal addresses are blocked for security.
                </p>
                {fieldErrors.url && <p className="mt-1 text-xs text-red-600">{fieldErrors.url}</p>}
              </div>

              <div>
                <label htmlFor="monitor-interval" className="block text-sm font-medium text-slate-700">
                  Check interval
                </label>
                <select
                  id="monitor-interval"
                  value={intervalSeconds}
                  onChange={(e) => setIntervalSeconds(Number(e.target.value))}
                  className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2 text-sm bg-white focus:border-slate-900 focus:outline-none"
                >
                  <option value={300}>Every 5 minutes (default)</option>
                  <option value={60}>Every 1 minute</option>
                </select>
              </div>

              <div className="pt-2 flex items-center gap-3">
                <button
                  type="submit"
                  disabled={submitting}
                  className="px-4 py-2 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800 disabled:opacity-60"
                >
                  {submitting ? 'Saving...' : isEditing ? 'Save changes' : 'Create monitor'}
                </button>
                <Link
                  to={isEditing && id ? `/monitors/${id}` : '/monitors'}
                  className="px-4 py-2 rounded-md border border-slate-300 text-sm text-slate-700 hover:bg-slate-50"
                >
                  Cancel
                </Link>
              </div>
            </form>
          )}
        </div>
      </div>
    </AppShell>
  );
}
