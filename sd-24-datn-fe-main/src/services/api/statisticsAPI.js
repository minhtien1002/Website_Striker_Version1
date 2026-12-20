import axios from 'axios'

const API_BASE_URL = 'http://localhost:8085/api'

const statisticsAPI = {
  // Get dashboard statistics (default last 30 days)
  getDashboardStats() {
    return axios.get(`${API_BASE_URL}/statistics/dashboard`)
  },

  // Get dashboard statistics by date range
  getDashboardStatsByRange(startDate, endDate) {
    return axios.get(`${API_BASE_URL}/statistics/dashboard/range`, {
      params: {
        startDate,
        endDate
      }
    })
  },

  // Get revenue data by period (daily, weekly, monthly)
  getRevenueByPeriod(startDate, endDate, period = 'daily') {
    return axios.get(`${API_BASE_URL}/statistics/revenue/period`, {
      params: {
        startDate,
        endDate,
        period
      }
    })
  },

  /**
   * Bóc tách giá trị đơn theo nguồn Online/Tại quầy và phương thức thanh toán đại diện.
   * Tổng các nguồn bằng totalRevenue của dashboard cùng kỳ; chưa phải tiền thực thu.
   */
  getRevenueBreakdown(startDate, endDate) {
    return axios.get(`${API_BASE_URL}/statistics/revenue/breakdown`, {
      params: { startDate, endDate }
    })
  }
}

export default statisticsAPI
