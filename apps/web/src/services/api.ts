import axios from 'axios'

const API_BASE_URL = 'http://localhost:9191/api'

const apiClient = axios.create({
  baseURL: API_BASE_URL,
})

export const creditAPI = {
  apply: (data: any) => apiClient.post('/credit/apply', data),
  getApplication: (id: string) => apiClient.get(`/credit/${id}`),
  getStatus: (id: string) => apiClient.get(`/status/${id}`),
  approve: (id: string) => apiClient.post(`/operator/approve/${id}`),
  reject: (id: string, reason?: string) => apiClient.post(`/operator/reject/${id}`, {}, { params: { reason } }),
  requestDocs: (id: string) => apiClient.post(`/operator/request-docs/${id}`),
}
