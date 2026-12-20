import axios from 'axios'
import { attachAuthToken } from '@/services/authHttp.js'

const api = axios.create({
  baseURL: 'http://localhost:8085/api',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' }
})
attachAuthToken(api)

const payload = (response) => response.data?.data ?? response.data

export const phieuDoiTraAPI = {
  async preview(invoiceCode) {
    return payload(await api.get('/doi-tra/hoa-don/preview', { params: { maHoaDon: invoiceCode } }))
  },
  async list(status = '') {
    return payload(await api.get('/doi-tra/tickets', { params: { status: status || undefined, page: 0, size: 100 } }))
  },
  async create(data) { return payload(await api.post('/doi-tra/tickets', data)) },
  async inspect(id, data) { return payload(await api.patch(`/doi-tra/tickets/${id}/inspection`, data)) },
  async approve(id) { return payload(await api.post(`/doi-tra/tickets/${id}/approve`)) },
  async reject(id, lyDo) { return payload(await api.post(`/doi-tra/tickets/${id}/reject`, { lyDo })) },
  async requestEvidence(id, noiDung) { return payload(await api.post(`/doi-tra/tickets/${id}/request-evidence`, { noiDung })) },
  async updateHandoff(id, huongDanBanGiao) { return payload(await api.patch(`/doi-tra/tickets/${id}/handoff`, { huongDanBanGiao })) },
  async settle(id, data) { return payload(await api.post(`/doi-tra/tickets/${id}/settlement`, data)) },
  async complete(id, ghiChu = '') { return payload(await api.post(`/doi-tra/tickets/${id}/complete`, { ghiChu })) }
}

export default phieuDoiTraAPI
