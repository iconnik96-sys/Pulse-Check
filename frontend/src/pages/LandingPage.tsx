import { Link } from 'react-router-dom';
import {
  Activity,
  ArrowRight,
  Bell,
  Clock,
  Lock,
  ShieldCheck,
  TrendingUp,
} from 'lucide-react';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';

const PREVIEW_ROWS = [
  { name: 'Checkout API', url: 'https://api.example.com/v1/health', status: 'UP' as const, latency: '84 ms', interval: '1 min' },
  { name: 'Customer Portal', url: 'https://app.example.com', status: 'UP' as const, latency: '142 ms', interval: '5 min' },
  { name: 'Webhook Worker', url: 'https://hooks.example.com/ping', status: 'SLOW' as const, latency: '2,310 ms', interval: '1 min' },
];

export function LandingPage() {
  const { user } = useAuth();

  return (
    <div className="min-h-screen bg-white text-slate-900">
      {/* Navigation */}
      <header className="border-b border-slate-200 bg-white/95 sticky top-0 z-30">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
          <Link to="/" className="flex items-center gap-2 font-semibold text-slate-900 tracking-tight">
            <Activity className="h-5 w-5 text-emerald-600" />
            <span>PulseCheck</span>
          </Link>

          <nav className="hidden md:flex items-center gap-6 text-sm text-slate-600">
            <a href="#features" className="hover:text-slate-900">Features</a>
            <a href="#how-it-works" className="hover:text-slate-900">How It Works</a>
            <a href="#benefits" className="hover:text-slate-900">Benefits</a>
          </nav>

          <div className="flex items-center gap-3">
            {user ? (
              <Link
                to="/dashboard"
                className="px-4 py-2 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800"
              >
                Open Dashboard
              </Link>
            ) : (
              <>
                <Link
                  to="/login"
                  className="px-3.5 py-2 text-sm font-medium text-slate-700 hover:text-slate-900"
                >
                  Login
                </Link>
                <Link
                  to="/register"
                  className="px-4 py-2 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800"
                >
                  Get Started
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      {/* Hero */}
      <section className="max-w-6xl mx-auto px-4 sm:px-6 pt-16 pb-14">
        <div className="max-w-3xl">
          <p className="text-xs font-semibold uppercase tracking-wider text-emerald-700 mb-3">
            Website &amp; API Uptime Monitoring
          </p>
          <h1 className="text-4xl sm:text-5xl font-bold tracking-tight text-slate-900 leading-tight">
            Know when your websites or APIs slow down or go offline.
          </h1>
          <p className="mt-5 text-lg text-slate-600 leading-relaxed">
            PulseCheck runs scheduled HTTP and HTTPS checks, measures response latency,
            tracks uptime across 24-hour, 7-day, and 30-day windows, and logs incidents
            with email alerts when your services need attention.
          </p>

          <div className="mt-8 flex flex-wrap items-center gap-3">
            <Link
              to="/demo"
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-md bg-emerald-600 text-white text-sm font-medium hover:bg-emerald-700"
            >
              <span>View Live Demo</span>
              <ArrowRight className="h-4 w-4" />
            </Link>
            <Link
              to="/register"
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800"
            >
              <span>Get Started</span>
            </Link>
            <Link
              to="/login"
              className="px-5 py-2.5 rounded-md border border-slate-300 text-slate-700 text-sm font-medium hover:bg-slate-50"
            >
              Login
            </Link>
            <a
              href="#features"
              className="px-4 py-2.5 text-sm font-medium text-slate-600 hover:text-slate-900"
            >
              Explore Features
            </a>
          </div>
        </div>

        {/* UI Preview */}
        <div className="mt-12 border border-slate-200 rounded-lg bg-slate-50 p-4 sm:p-6">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h2 className="text-sm font-semibold text-slate-900">Monitor Workspace Preview</h2>
              <p className="text-xs text-slate-500">
                Sample layout using PulseCheck&apos;s live status components (sign in to view your own monitors)
              </p>
            </div>
            <span className="text-xs font-mono text-slate-500">1 min / 5 min checks</span>
          </div>

          <div className="bg-white border border-slate-200 rounded-md overflow-hidden">
            <div className="divide-y divide-slate-100">
              {PREVIEW_ROWS.map((row) => (
                <div
                  key={row.name}
                  className="px-4 py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2"
                >
                  <div className="min-w-0">
                    <div className="text-sm font-medium text-slate-900">{row.name}</div>
                    <div className="text-xs font-mono text-slate-500 truncate">{row.url}</div>
                  </div>
                  <div className="flex items-center gap-4 shrink-0">
                    <span className="text-xs font-mono text-slate-600">{row.latency}</span>
                    <span className="text-xs text-slate-400">{row.interval}</span>
                    <StatusBadge status={row.status} />
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Feature Highlights */}
      <section id="features" className="border-t border-slate-200 bg-slate-50 py-16">
        <div className="max-w-6xl mx-auto px-4 sm:px-6">
          <h2 className="text-2xl font-bold text-slate-900">Focused monitoring essentials</h2>
          <p className="mt-2 text-sm text-slate-600 max-w-2xl">
            Built for developers, students, and small teams who need reliable visibility without bloated setup.
          </p>

          <div className="mt-10 grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="bg-white border border-slate-200 rounded-lg p-5">
              <Clock className="h-5 w-5 text-slate-700 mb-3" />
              <h3 className="text-base font-semibold text-slate-900">Automated Check Intervals</h3>
              <p className="mt-1.5 text-sm text-slate-600">
                Choose 1-minute or 5-minute intervals. Pause or resume individual monitors anytime without losing history.
              </p>
            </div>

            <div className="bg-white border border-slate-200 rounded-lg p-5">
              <TrendingUp className="h-5 w-5 text-slate-700 mb-3" />
              <h3 className="text-base font-semibold text-slate-900">Uptime &amp; Latency History</h3>
              <p className="mt-1.5 text-sm text-slate-600">
                Inspect 24h, 7d, and 30d uptime percentages alongside response-time charts and paginated check logs.
              </p>
            </div>

            <div className="bg-white border border-slate-200 rounded-lg p-5">
              <Bell className="h-5 w-5 text-slate-700 mb-3" />
              <h3 className="text-base font-semibold text-slate-900">Incident Tracking &amp; Alerts</h3>
              <p className="mt-1.5 text-sm text-slate-600">
                Outages open a single incident until recovery, calculate downtime duration, and send email notifications.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* How It Works */}
      <section id="how-it-works" className="py-16 max-w-6xl mx-auto px-4 sm:px-6">
        <h2 className="text-2xl font-bold text-slate-900">How PulseCheck works</h2>
        <div className="mt-8 grid grid-cols-1 md:grid-cols-3 gap-8">
          <div>
            <span className="text-xs font-mono font-semibold text-emerald-700">01</span>
            <h3 className="mt-1 text-base font-semibold text-slate-900">Register your endpoints</h3>
            <p className="mt-1.5 text-sm text-slate-600">
              Add any public HTTP or HTTPS URL. PulseCheck validates hostnames and IP addresses against SSRF rules.
            </p>
          </div>
          <div>
            <span className="text-xs font-mono font-semibold text-emerald-700">02</span>
            <h3 className="mt-1 text-base font-semibold text-slate-900">Scheduled background checks</h3>
            <p className="mt-1.5 text-sm text-slate-600">
              Our Spring Scheduler executes checks with safe timeouts, classifies UP, SLOW, or DOWN, and stores results.
            </p>
          </div>
          <div>
            <span className="text-xs font-mono font-semibold text-emerald-700">03</span>
            <h3 className="mt-1 text-base font-semibold text-slate-900">Review incidents &amp; recover</h3>
            <p className="mt-1.5 text-sm text-slate-600">
              Receive a single alert when a service drops, and a recovery notice with total downtime when it comes back.
            </p>
          </div>
        </div>
      </section>

      {/* Benefits */}
      <section id="benefits" className="border-t border-slate-200 bg-slate-50 py-14">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 grid grid-cols-1 md:grid-cols-2 gap-6">
          <div className="flex items-start gap-3">
            <ShieldCheck className="h-5 w-5 text-emerald-600 mt-0.5 shrink-0" />
            <div>
              <h3 className="text-sm font-semibold text-slate-900">SSRF &amp; Ownership Protection</h3>
              <p className="mt-1 text-sm text-slate-600">
                Internal networks and cloud metadata endpoints are blocked, and every monitor is scoped strictly to its owner.
              </p>
            </div>
          </div>
          <div className="flex items-start gap-3">
            <Lock className="h-5 w-5 text-emerald-600 mt-0.5 shrink-0" />
            <div>
              <h3 className="text-sm font-semibold text-slate-900">Truthful Metrics Only</h3>
              <p className="mt-1 text-sm text-slate-600">
                All uptime numbers, charts, and incident durations are computed directly from stored check records.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="border-t border-slate-200 bg-white py-8">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-slate-500">
          <div className="flex items-center gap-2 font-medium text-slate-700">
            <Activity className="h-4 w-4 text-emerald-600" />
            <span>PulseCheck</span>
          </div>
          <p>Website &amp; API Uptime Monitoring Platform</p>
        </div>
      </footer>
    </div>
  );
}
