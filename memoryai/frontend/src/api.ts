import axios from 'axios'

export const api = axios.create({ baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8083' })

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('memoryai_access')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    if (error.response?.status === 401) {
      const refreshToken = localStorage.getItem('memoryai_refresh')
      if (refreshToken && !error.config?.url?.includes('/auth/refresh')) {
        try {
          const { data } = await axios.post(
            `${import.meta.env.VITE_API_URL || 'http://localhost:8083'}/api/v1/auth/refresh`,
            { refreshToken },
          )
          localStorage.setItem('memoryai_access', data.accessToken)
          localStorage.setItem('memoryai_refresh', data.refreshToken)
          error.config.headers.Authorization = `Bearer ${data.accessToken}`
          return api.request(error.config)
        } catch {
          localStorage.removeItem('memoryai_access')
          localStorage.removeItem('memoryai_refresh')
        }
      } else {
        localStorage.removeItem('memoryai_access')
        localStorage.removeItem('memoryai_refresh')
      }
      if (!window.location.pathname.includes('/login')) window.location.href = '/login'
    }
    throw error
  },
)
