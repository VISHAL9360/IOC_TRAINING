import api from '@/services/api';

export const requestApi = {
  list: (params) => api.get('/requests', { params }).then((r) => r.data),
  getById: (id) => api.get(`/requests/${id}`).then((r) => r.data),
  create: (payload) => api.post('/requests', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/requests/${id}`, payload).then((r) => r.data),
  archive: (id) => api.delete(`/requests/${id}`),
  updateStatus: (id, payload) => api.patch(`/requests/${id}/status`, payload).then((r) => r.data),
  assign: (id, payload) => api.patch(`/requests/${id}/assign`, payload).then((r) => r.data),
  updatePriority: (id, payload) => api.patch(`/requests/${id}/priority`, payload).then((r) => r.data),
  escalate: (id) => api.patch(`/requests/${id}/escalate`).then((r) => r.data),
  addComment: (id, payload) => api.post(`/requests/${id}/comments`, payload).then((r) => r.data),
  uploadAttachment: (id, file) => {
    const form = new FormData();
    form.append('file', file);
    return api.post(`/requests/${id}/attachments`, form).then((r) => r.data);
  },
  downloadAttachment: (requestId, attachmentId) =>
    api.get(`/requests/${requestId}/attachments/${attachmentId}`, { responseType: 'blob' }),
  resolve: (id, payload) => api.post(`/requests/${id}/resolve`, payload).then((r) => r.data),
  reopen: (id, payload) => api.post(`/requests/${id}/reopen`, payload).then((r) => r.data),
  submitFeedback: (id, payload) => api.post(`/requests/${id}/feedback`, payload).then((r) => r.data),
  exportCsv: (params) => api.get('/requests/export', { params, responseType: 'blob' }),
};

export const dashboardApi = {
  admin: (params) => api.get('/dashboard/admin', { params }).then((r) => r.data),
  agent: () => api.get('/dashboard/agent').then((r) => r.data),
  customer: () => api.get('/dashboard/customer').then((r) => r.data),
};

export const userApi = {
  list: (params) => api.get('/users', { params }).then((r) => r.data),
  getById: (id) => api.get(`/users/${id}`).then((r) => r.data),
  getActivity: (id, params) => api.get(`/users/${id}/activity`, { params }).then((r) => r.data),
  listAgents: () => api.get('/users/agents').then((r) => r.data),
  create: (payload) => api.post('/users', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/users/${id}`, payload).then((r) => r.data),
  updateStatus: (id, accountStatus) => api.patch(`/users/${id}/status`, { accountStatus }).then((r) => r.data),
};

export const categoryApi = {
  list: (includeInactive = false) =>
    api.get('/categories', { params: { includeInactive } }).then((r) => r.data),
  create: (payload) => api.post('/categories', payload).then((r) => r.data),
  update: (id, payload) => api.put(`/categories/${id}`, payload).then((r) => r.data),
  deactivate: (id) => api.delete(`/categories/${id}`).then((r) => r.data),
  addSubcategory: (categoryId, payload) =>
    api.post(`/categories/${categoryId}/subcategories`, payload).then((r) => r.data),
  listSlaPolicies: () => api.get('/sla-policies').then((r) => r.data),
  updateSlaPolicy: (id, payload) => api.put(`/sla-policies/${id}`, payload).then((r) => r.data),
};

export const notificationApi = {
  list: (params) => api.get('/notifications', { params }).then((r) => r.data),
  markRead: (id) => api.patch(`/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => api.patch('/notifications/read-all').then((r) => r.data),
};

export const reportApi = {
  requests: (params) => api.get('/reports/requests', { params }).then((r) => r.data),
  sla: (params) => api.get('/reports/sla', { params }).then((r) => r.data),
  agents: (params) => api.get('/reports/agents', { params }).then((r) => r.data),
  exportCsv: (params) => api.get('/reports/export', { params, responseType: 'blob' }),
  auditLogs: (params) => api.get('/audit-logs', { params }).then((r) => r.data),
};
