import axios from 'axios'

export const api = axios.create({ baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080' })

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('memoryai_access')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('memoryai_access')
      localStorage.removeItem('memoryai_refresh')
      if (!window.location.pathname.includes('/login')) window.location.href = '/login'
    }
    throw error
  },
)
