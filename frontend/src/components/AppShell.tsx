import { useState, type ReactNode } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  Activity,
  AlertTriangle,
  Eye,
  LayoutDashboard,
  LogOut,
  Menu,
  Plus,
  Server,
  Settings,
  X,
  type LucideIcon,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

interface NavItem {
  to: string;
  label: string;
  icon: LucideIcon;
  end?: boolean;
}

const APP_NAV_ITEMS: NavItem[] = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/monitors', label: 'Monitors', icon: Server },
  { to: '/incidents', label: 'Incidents', icon: AlertTriangle },
  { to: '/settings', label: 'Settings', icon: Settings },
];

const DEMO_NAV_ITEMS: NavItem[] = [
  { to: '/demo', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/demo/monitors', label: 'Monitors', icon: Server },
  { to: '/demo/incidents', label: 'Incidents', icon: AlertTriangle },
];

interface AppShellProps {
  title: string;
  mode?: 'app' | 'demo';
  children: ReactNode;
}

export function AppShell({ title, mode = 'app', children }: AppShellProps) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);

  const isDemo = mode === 'demo';
  const navItems = isDemo ? DEMO_NAV_ITEMS : APP_NAV_ITEMS;

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const sidebarContent = (
    <div className="flex flex-col h-full bg-slate-900 text-slate-200 w-64">
      <div className="h-16 px-5 flex items-center justify-between border-b border-slate-800">
        <Link
          to={isDemo ? '/demo' : '/dashboard'}
          className="flex items-center gap-2.5 text-white font-semibold tracking-tight"
        >
          <Activity className="h-5 w-5 text-emerald-400" />
          <span>PulseCheck</span>
        </Link>
        <button
          type="button"
          onClick={() => setMobileOpen(false)}
          className="lg:hidden text-slate-400 hover:text-white p-1"
          aria-label="Close navigation"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <nav className="flex-1 px-3 py-4 space-y-1">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              onClick={() => setMobileOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2 rounded-md text-sm font-medium transition-colors ${
                  isActive
                    ? 'bg-slate-800 text-white'
                    : 'text-slate-400 hover:text-white hover:bg-slate-800/60'
                }`
              }
            >
              <Icon className="h-4 w-4" />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>

      <div className="p-4 border-t border-slate-800">
        {isDemo ? (
          <div className="space-y-2">
            <div className="inline-flex items-center gap-1.5 text-xs text-emerald-400 font-medium">
              <Eye className="h-3.5 w-3.5" />
              <span>Recruiter Demo Mode</span>
            </div>
            <p className="text-xs text-slate-400">Read-only live preview of PulseCheck.</p>
            <Link
              to="/register"
              className="mt-2 block w-full text-center px-3 py-2 rounded-md bg-emerald-600 text-white text-xs font-medium hover:bg-emerald-700 transition-colors"
            >
              Create Free Account
            </Link>
            <Link
              to="/login"
              className="block w-full text-center px-3 py-1.5 rounded-md text-xs text-slate-300 hover:bg-slate-800 hover:text-white transition-colors"
            >
              Sign in
            </Link>
          </div>
        ) : (
          <>
            <div className="text-xs text-slate-400 truncate">{user?.name}</div>
            <div className="text-xs text-slate-500 truncate mb-3">{user?.email}</div>
            <button
              type="button"
              onClick={handleLogout}
              className="w-full flex items-center gap-2 px-3 py-2 rounded-md text-sm text-slate-300 hover:bg-slate-800 hover:text-white transition-colors"
            >
              <LogOut className="h-4 w-4" />
              <span>Log out</span>
            </button>
          </>
        )}
      </div>
    </div>
  );

  return (
    <div className="min-h-screen flex bg-slate-50">
      <aside className="hidden lg:block shrink-0">{sidebarContent}</aside>

      {mobileOpen && (
        <div className="fixed inset-0 z-40 flex lg:hidden">
          <div
            className="fixed inset-0 bg-slate-900/60"
            onClick={() => setMobileOpen(false)}
          />
          <div className="relative z-50">{sidebarContent}</div>
        </div>
      )}

      <div className="flex-1 flex flex-col min-w-0">
        <header className="h-16 bg-white border-b border-slate-200 px-4 sm:px-6 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="lg:hidden p-2 -ml-2 text-slate-600 hover:text-slate-900 rounded-md"
              aria-label="Open navigation"
            >
              <Menu className="h-5 w-5" />
            </button>
            <h1 className="text-lg font-semibold text-slate-900 truncate">{title}</h1>
            {isDemo && (
              <span className="hidden sm:inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-slate-100 text-slate-700 text-xs font-medium">
                <Eye className="h-3 w-3" />
                Read-Only Demo
              </span>
            )}
          </div>

          {isDemo ? (
            <Link
              to="/register"
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800 transition-colors shrink-0"
            >
              <Plus className="h-4 w-4" />
              <span>Sign up to Add</span>
            </Link>
          ) : (
            <Link
              to="/monitors/new"
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-md bg-slate-900 text-white text-sm font-medium hover:bg-slate-800 transition-colors shrink-0"
            >
              <Plus className="h-4 w-4" />
              <span>Add Monitor</span>
            </Link>
          )}
        </header>

        <main className="flex-1 p-4 sm:p-6 max-w-6xl w-full mx-auto">
          {isDemo && (
            <div className="mb-4 px-4 py-3 rounded-lg bg-slate-100 border border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs text-slate-700">
              <span>
                <strong>Read-Only Demo:</strong> You are viewing live data from a showcase account.
                To add, edit, or test your own monitors, please log in or create a free account.
              </span>
              <div className="flex items-center gap-3 shrink-0 font-medium">
                <Link to="/login" className="text-slate-900 underline hover:text-slate-700">
                  Login
                </Link>
                <Link to="/register" className="text-emerald-700 underline hover:text-emerald-800">
                  Create Account
                </Link>
              </div>
            </div>
          )}
          {children}
        </main>
      </div>
    </div>
  );
}
