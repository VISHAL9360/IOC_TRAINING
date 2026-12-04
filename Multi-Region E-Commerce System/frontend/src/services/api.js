import axios from 'axios';

const API_BASE = import.meta.env.VITE_API_URL || '/api';

const api = axios.create({
  baseURL: API_BASE,
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('gc_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export const authApi = {
  login: (data) => api.post('/auth/login', data).then((r) => r.data),
  register: (data) => api.post('/auth/register', data).then((r) => r.data),
  me: () => api.get('/auth/me').then((r) => r.data),
  updateRegion: (preferredRegionCode) =>
    api.patch('/auth/me/region', { preferredRegionCode }).then((r) => r.data),
};

export const regionApi = {
  list: (activeOnly = true) => api.get('/regions', { params: { activeOnly } }).then((r) => r.data),
  create: (data) => api.post('/regions', data).then((r) => r.data),
  update: (id, data) => api.put(`/regions/${id}`, data).then((r) => r.data),
};

export const catalogApi = {
  listCategories: () => api.get('/categories').then((r) => r.data),
  createCategory: (data) => api.post('/categories', data).then((r) => r.data),
  listProducts: (params) => api.get('/products', { params }).then((r) => r.data),
  getProduct: (id, regionCode) =>
    api.get(`/products/${id}`, { params: { regionCode } }).then((r) => r.data),
  createProduct: (data) => api.post('/products', data).then((r) => r.data),
  updateProduct: (id, data) => api.put(`/products/${id}`, data).then((r) => r.data),
};

export const inventoryApi = {
  list: (params) => api.get('/inventory', { params }).then((r) => r.data),
  update: (id, data) => api.put(`/inventory/${id}`, data).then((r) => r.data),
};

export const cartApi = {
  get: (regionCode) => api.get('/cart', { params: { regionCode } }).then((r) => r.data),
  addItem: (data) => api.post('/cart/items', data).then((r) => r.data),
  updateItem: (id, quantity) => api.put(`/cart/items/${id}`, { quantity }).then((r) => r.data),
  removeItem: (id) => api.delete(`/cart/items/${id}`).then((r) => r.data),
};

export const orderApi = {
  checkout: (data) => api.post('/orders/checkout', data).then((r) => r.data),
  myOrders: () => api.get('/orders/my').then((r) => r.data),
  allOrders: (params) => api.get('/orders', { params }).then((r) => r.data),
  updateStatus: (id, data) => api.patch(`/orders/${id}/status`, data).then((r) => r.data),
  cancelMyOrder: (id) => api.post(`/orders/${id}/cancel`).then((r) => r.data),
};

export const analyticsApi = {
  dashboard: () => api.get('/analytics/dashboard').then((r) => r.data),
  auditLogs: (limit = 20) => api.get('/audit-logs', { params: { limit } }).then((r) => r.data),
};

export default api;
