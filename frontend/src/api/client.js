import axios from 'axios'
import { useAuthStore } from '../store/authStore.js'

const api = axios.create({
  baseURL: '/api',
  withCredentials: true, // for refresh token cookie
})

// Attach JWT to every request
api.interceptors.request.use((config) => {
  const token = useAuthStore.getState().getToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// Auto-refresh on 401
let isRefreshing = false
api.interceptors.response.use(
  (res) => res,
  async (error) => {
    const original = error.config
    if (error.response?.status === 401 && !original._retry) {
      original._retry = true
      if (!isRefreshing) {
        isRefreshing = true
        try {
          const { data } = await axios.post('/api/auth/refresh', {}, { withCredentials: true })
          const { accessToken } = data
          useAuthStore.getState().setAuth(accessToken, useAuthStore.getState().user)
          original.headers.Authorization = `Bearer ${accessToken}`
          isRefreshing = false
          return api(original)
        } catch {
          isRefreshing = false
          useAuthStore.getState().logout()
          window.location.href = '/'
        }
      }
    }
    return Promise.reject(error)
  }
)

// ─── AUTH ──────────────────────────────────────────────────────────────────
export const authAPI = {
  register: (email, password, fullName) =>
    api.post('/auth/register', { email, password, fullName }),
  login: (email, password) => api.post('/auth/login', { email, password }),
  logout: () => api.post('/auth/logout'),
  refresh: () => api.post('/auth/refresh'),
  me: () => api.get('/auth/me'),
}

// ─── RESUMES ───────────────────────────────────────────────────────────────
export const resumeAPI = {
  upload: (file) => {
    const form = new FormData()
    form.append('file', file)
    return api.post('/resumes/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
  getActive: () => api.get('/resumes/active'),
  getById: (id) => api.get(`/resumes/${id}`),
  getVersions: () => api.get('/resumes/versions'),
  update: (id, content) => api.put(`/resumes/${id}`, { content }),
  getDownloadUrl: (id) => api.get(`/resumes/${id}/download`),
}

// ─── JOBS ──────────────────────────────────────────────────────────────────
export const jobAPI = {
  list: (params = {}) => api.get('/jobs', { params }),
  getById: (id) => api.get(`/jobs/${id}`),
  apply: (id) => api.post(`/jobs/${id}/apply`),
}

// ─── AI ────────────────────────────────────────────────────────────────────
export const aiAPI = {
  getMatches: (params = {}) => api.get('/ai/matches', { params }),
  getImprovement: (resumeId, jobId) =>
    api.get(`/ai/improvement/${resumeId}/${jobId}`),
  rescore: (resumeText, jobId) =>
    api.post('/ai/rescore', { resumeText, jobId }),
}

export default api
