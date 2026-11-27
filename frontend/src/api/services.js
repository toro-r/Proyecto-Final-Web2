import api from './client.js';

const data = (p) => p.then((r) => r.data);

export const authApi = {
  login: (body) => data(api.post('/auth/login', body)),
  register: (body) => data(api.post('/auth/register', body)),
  logout: () => data(api.post('/auth/logout')),
  forgot: (body) => data(api.post('/auth/forgot-password', body)),
  reset: (body) => data(api.post('/auth/reset-password', body)),
};

export const userApi = {
  me: () => data(api.get('/users/me')),
  update: (body) => data(api.put('/users/me', body)),
  changePassword: (body) => data(api.put('/users/me/password', body)),
};

export const categoryApi = {
  list: (tipo) => data(api.get('/categories', { params: { tipo } })),
  create: (body) => data(api.post('/categories', body)),
  update: (id, body) => data(api.put(`/categories/${id}`, body)),
  remove: (id) => data(api.delete(`/categories/${id}`)),
};

export const transactionApi = {
  list: (params) => data(api.get('/transactions', { params })),
  get: (id) => data(api.get(`/transactions/${id}`)),
  create: (body) => data(api.post('/transactions', body)),
  update: (id, body) => data(api.put(`/transactions/${id}`, body)),
  remove: (id) => data(api.delete(`/transactions/${id}`)),
};

export const budgetApi = {
  list: (mes, anio) => data(api.get('/budgets', { params: { mes, anio } })),
  create: (body) => data(api.post('/budgets', body)),
  update: (id, body) => data(api.put(`/budgets/${id}`, body)),
  remove: (id) => data(api.delete(`/budgets/${id}`)),
  alerts: (mes, anio) => data(api.get('/alerts', { params: { mes, anio } })),
};

export const goalApi = {
  list: () => data(api.get('/goals')),
  create: (body) => data(api.post('/goals', body)),
  update: (id, body) => data(api.put(`/goals/${id}`, body)),
  remove: (id) => data(api.delete(`/goals/${id}`)),
  contributions: (id) => data(api.get(`/goals/${id}/contributions`)),
  addContribution: (id, body) => data(api.post(`/goals/${id}/contributions`, body)),
  removeContribution: (id, cId) => data(api.delete(`/goals/${id}/contributions/${cId}`)),
};

export const statsApi = {
  summary: (params) => data(api.get('/stats/summary', { params })),
  dashboard: () => data(api.get('/dashboard')),
};

export const challengeApi = {
  available: () => data(api.get('/challenges')),
  mine: () => data(api.get('/challenges/mine')),
  join: (id) => data(api.post(`/challenges/${id}/join`)),
  leave: (pid) => data(api.delete(`/challenges/participations/${pid}`)),
};

export const adminApi = {
  metrics: () => data(api.get('/admin/metrics')),
  categories: () => data(api.get('/admin/categories')),
  createCategory: (body) => data(api.post('/admin/categories', body)),
  updateCategory: (id, body) => data(api.put(`/admin/categories/${id}`, body)),
  removeCategory: (id) => data(api.delete(`/admin/categories/${id}`)),
  challenges: () => data(api.get('/admin/challenges')),
  createChallenge: (body) => data(api.post('/admin/challenges', body)),
  removeChallenge: (id) => data(api.delete(`/admin/challenges/${id}`)),
};
