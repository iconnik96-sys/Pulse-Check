export type MonitorStatus = 'PENDING' | 'UP' | 'DOWN' | 'SLOW' | 'PAUSED';
export type IncidentStatus = 'OPEN' | 'RESOLVED';

export interface UserSummary {
  id: number;
  name: string;
  email: string;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  user: UserSummary;
}

export interface Monitor {
  id: number;
  name: string;
  url: string;
  intervalSeconds: number;
  currentStatus: MonitorStatus;
  lastCheckedAt: string | null;
  nextCheckAt: string;
  lastResponseTimeMs: number | null;
  createdAt: string;
  updatedAt: string;
}

export interface MonitorRequest {
  name: string;
  url: string;
  intervalSeconds: number;
}

export interface MonitoringResult {
  id: number;
  checkedAt: string;
  status: MonitorStatus;
  responseTimeMs: number | null;
  httpStatusCode: number | null;
  errorMessage: string | null;
}

export interface UptimeSummary {
  monitorId: number;
  uptime24h: number | null;
  uptime7d: number | null;
  uptime30d: number | null;
  totalChecks24h: number;
  totalChecks7d: number;
  totalChecks30d: number;
}

export interface ResponseTimePoint {
  checkedAt: string;
  responseTimeMs: number | null;
  status: MonitorStatus;
}

export interface DashboardSummary {
  totalMonitors: number;
  upCount: number;
  downCount: number;
  slowCount: number;
  pausedCount: number;
  overallUptime24h: number | null;
}

export interface Incident {
  id: number;
  monitorId: number;
  monitorName: string;
  monitorUrl: string;
  status: IncidentStatus;
  startedAt: string;
  resolvedAt: string | null;
  durationSeconds: number | null;
  errorDetails: string | null;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface SettingsData {
  name: string;
  email: string;
  emailEnabled: boolean;
  alertOnDown: boolean;
  alertOnRecovery: boolean;
  alertEmail: string;
  mailConfigured: boolean;
}

export interface UpdateSettingsRequest {
  name: string;
  emailEnabled: boolean;
  alertOnDown: boolean;
  alertOnRecovery: boolean;
  alertEmail: string;
}

export interface DemoDashboardResponse {
  configured: boolean;
  summary: DashboardSummary | null;
  monitors: Monitor[];
  recentIncidents: Incident[];
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}
