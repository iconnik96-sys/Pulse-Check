import { useEffect, useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { fetchSettings, updateSettings } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';

export function SettingsPage() {
  const { logout, updatePassword, refreshUser } = useAuth();
  const navigate = useNavigate();

  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [emailEnabled, setEmailEnabled] = useState(true);
  const [alertOnDown, setAlertOnDown] = useState(true);
  const [alertOnRecovery, setAlertOnRecovery] = useState(true);
  const [alertEmail, setAlertEmail] = useState('');
  const [mailConfigured, setMailConfigured] = useState(false);

  const [newPassword, setNewPassword] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [updatingPwd, setUpdatingPwd] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchSettings()
      .then((s) => {
        setName(s.name);
        setEmail(s.email);
        setEmailEnabled(s.emailEnabled);
        setAlertOnDown(s.alertOnDown);
        setAlertOnRecovery(s.alertOnRecovery);
        setAlertEmail(s.alertEmail || s.email);
        setMailConfigured(s.mailConfigured);
      })
      .catch((err) => setError(err instanceof Error ? err.message : 'Unable to load settings.'))
      .finally(() => setLoading(false));
  }, []);

  const handleSaveSettings = async (e: FormEvent) => {
    e.preventDefault();
    setNotice(null);
    setError(null);
    setSaving(true);
    try {
      const updated = await updateSettings({
        name,
        emailEnabled,
        alertOnDown,
        alertOnRecovery,
        alertEmail,
      });
      setMailConfigured(updated.mailConfigured);
      await refreshUser();
      setNotice('Profile and notification preferences saved.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save settings.');
    } finally {
      setSaving(false);
    }
  };

  const handlePasswordUpdate = async (e: FormEvent) => {
    e.preventDefault();
    setNotice(null);
    setError(null);
    setUpdatingPwd(true);
    try {
      await updatePassword(newPassword);
      setNewPassword('');
      setNotice('Password updated via Supabase Auth.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to update password.');
    } finally {
      setUpdatingPwd(false);
    }
  };

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <AppShell title="Settings">
      {loading ? (
        <div className="text-sm text-slate-500 py-12 text-center">Loading settings...</div>
      ) : (
        <div className="max-w-2xl space-y-6">
          {error && (
            <div className="p-3 rounded-md bg-red-50 border border-red-200 text-sm text-red-700">{error}</div>
          )}
          {notice && (
            <div className="p-3 rounded-md bg-emerald-50 border border-emerald-200 text-sm text-emerald-700">
              {notice}
            </div>
          )}

          {!mailConfigured && (
            <div className="p-4 rounded-md bg-amber-50 border border-amber-200 text-xs text-amber-800">
              Email delivery (SMTP) is not configured on the backend server. Monitoring and incident
              tracking continue normally, but alert emails will not be sent until{' '}
              <code className="font-mono">MAIL_HOST</code> credentials are configured.
            </div>
          )}

          <form onSubmit={handleSaveSettings} className="bg-white border border-slate-200 rounded-lg p-6 space-y-4">
            <h2 className="text-base font-semibold text-slate-900">Profile &amp; Email Alerts</h2>

            <div>
              <label htmlFor="settings-name" className="block text-sm font-medium text-slate-700">
                Display name
              </label>
              <input
                id="settings-name"
                type="text"
                required
                minLength={2}
                value={name}
                onChange={(e) => setName(e.target.value)}
                className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">Account email</label>
              <input
                type="email"
                disabled
                value={email}
                className="mt-1 block w-full rounded-md border border-slate-200 bg-slate-50 px-3 py-2 text-sm text-slate-500"
              />
            </div>

            <div>
              <label htmlFor="alert-email" className="block text-sm font-medium text-slate-700">
                Alert recipient email
              </label>
              <input
                id="alert-email"
                type="email"
                value={alertEmail}
                onChange={(e) => setAlertEmail(e.target.value)}
                className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <div className="space-y-2 pt-2">
              <label className="flex items-center gap-2 text-sm text-slate-700">
                <input
                  type="checkbox"
                  checked={emailEnabled}
                  onChange={(e) => setEmailEnabled(e.target.checked)}
                />
                <span>Enable email notifications</span>
              </label>
              <label className="flex items-center gap-2 text-sm text-slate-700">
                <input
                  type="checkbox"
                  checked={alertOnDown}
                  onChange={(e) => setAlertOnDown(e.target.checked)}
                />
                <span>Alert when a monitor goes DOWN</span>
              </label>
              <label className="flex items-center gap-2 text-sm text-slate-700">
                <input
                  type="checkbox"
                  checked={alertOnRecovery}
                  onChange={(e) => setAlertOnRecovery(e.target.checked)}
                />
                <span>Alert when a monitor recovers</span>
              </label>
            </div>

            <button
              type="submit"
              disabled={saving}
              className="px-4 py-2 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800 disabled:opacity-60"
            >
              {saving ? 'Saving...' : 'Save preferences'}
            </button>
          </form>

          <form onSubmit={handlePasswordUpdate} className="bg-white border border-slate-200 rounded-lg p-6 space-y-4">
            <h2 className="text-base font-semibold text-slate-900">Change Password</h2>
            <div>
              <label htmlFor="new-password" className="block text-sm font-medium text-slate-700">
                New password (min 8 characters)
              </label>
              <input
                id="new-password"
                type="password"
                required
                minLength={8}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <button
              type="submit"
              disabled={updatingPwd}
              className="px-4 py-2 rounded-md border border-slate-300 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60"
            >
              {updatingPwd ? 'Updating...' : 'Update password'}
            </button>
          </form>

          <div className="bg-white border border-slate-200 rounded-lg p-6 flex items-center justify-between">
            <div>
              <h2 className="text-sm font-semibold text-slate-900">Session</h2>
              <p className="text-xs text-slate-500">Sign out of PulseCheck on this browser.</p>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              className="px-4 py-2 rounded-md border border-red-200 text-sm font-medium text-red-600 hover:bg-red-50"
            >
              Log out
            </button>
          </div>
        </div>
      )}
    </AppShell>
  );
}
