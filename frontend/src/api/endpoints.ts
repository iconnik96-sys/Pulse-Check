import { apiRequest } from './client';
import type {
  DashboardSummary,
  DemoDashboardResponse,
  Incident,
  Monitor,
  MonitorRequest,
  MonitoringResult,
  PagedResponse,
  ResponseTimePoint,
  SettingsData,
  UpdateSettingsRequest,
  UptimeSummary,
  UserSummary,
} from '../types/api';

export function fetchCurrentUser() {
  return apiRequest<UserSummary>('/api/auth/me');
}

export function fetchDashboardSummary() {
  return apiRequest<DashboardSummary>('/api/dashboard/summary');
}

export function fetchMonitors() {
  return apiRequest<Monitor[]>('/api/monitors');
}

export function fetchMonitor(id: number) {
  return apiRequest<Monitor>(`/api/monitors/${id}`);
}

export function createMonitor(payload: MonitorRequest) {
  return apiRequest<Monitor>('/api/monitors', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function updateMonitor(id: number, payload: MonitorRequest) {
  return apiRequest<Monitor>(`/api/monitors/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function deleteMonitor(id: number) {
  return apiRequest<void>(`/api/monitors/${id}`, {
    method: 'DELETE',
  });
}

export function pauseMonitor(id: number) {
  return apiRequest<Monitor>(`/api/monitors/${id}/pause`, {
    method: 'POST',
  });
}

export function resumeMonitor(id: number) {
  return apiRequest<Monitor>(`/api/monitors/${id}/resume`, {
    method: 'POST',
  });
}

export function fetchMonitorHistory(id: number, page = 0, size = 20, range = '24h') {
  return apiRequest<PagedResponse<MonitoringResult>>(
    `/api/monitors/${id}/history?page=${page}&size=${size}&range=${encodeURIComponent(range)}`
  );
}

export function fetchMonitorUptime(id: number) {
  return apiRequest<UptimeSummary>(`/api/monitors/${id}/uptime`);
}

export function fetchMonitorResponseTimes(id: number, range = '24h') {
  return apiRequest<ResponseTimePoint[]>(
    `/api/monitors/${id}/response-times?range=${encodeURIComponent(range)}`
  );
}

export function fetchIncidents(page = 0, size = 20, status = 'ALL') {
  return apiRequest<PagedResponse<Incident>>(
    `/api/incidents?page=${page}&size=${size}&status=${encodeURIComponent(status)}`
  );
}

export function fetchSettings() {
  return apiRequest<SettingsData>('/api/settings');
}

export function updateSettings(payload: UpdateSettingsRequest) {
  return apiRequest<SettingsData>('/api/settings', {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function fetchDemoDashboard() {
  return apiRequest<DemoDashboardResponse>('/api/demo/dashboard');
}

export function fetchDemoMonitor(id: number) {
  return apiRequest<Monitor>(`/api/demo/monitors/${id}`);
}

export function fetchDemoMonitorUptime(id: number) {
  return apiRequest<UptimeSummary>(`/api/demo/monitors/${id}/uptime`);
}

export function fetchDemoMonitorResponseTimes(id: number, range = '24h') {
  return apiRequest<ResponseTimePoint[]>(
    `/api/demo/monitors/${id}/response-times?range=${encodeURIComponent(range)}`
  );
}

export function fetchDemoMonitorHistory(id: number, page = 0, size = 15, range = '24h') {
  return apiRequest<PagedResponse<MonitoringResult>>(
    `/api/demo/monitors/${id}/history?page=${page}&size=${size}&range=${encodeURIComponent(range)}`
  );
}
