import axios from 'axios'
import { API_BASE_URL } from '../config/api.js'

// Base URL lấy từ cấu hình dùng chung cho storefront.

const clearExpiredCustomerSession = () => {
  localStorage.removeItem('user_info')
  localStorage.removeItem('is_logged_in')
  localStorage.removeItem('remember_me')
  localStorage.removeItem('token')
  localStorage.removeItem('taiKhoanId')
  window.dispatchEvent(new Event('auth-state-changed'))
}

// Create axios instance with authentication
const createAuthenticatedAPI = () => {
  const token = localStorage.getItem('token')
  const api = axios.create({
    baseURL: API_BASE_URL,
    headers: {
      'Authorization': token ? `Bearer ${token}` : '',
      'Content-Type': 'application/json'
    }
  })

  api.interceptors.response.use(
    (response) => response,
    (error) => {
      const requestUrl = error.config?.url || ''
      if (error.response?.status === 401 && requestUrl.includes('/khach-hang-client/')) {
        clearExpiredCustomerSession()
      }
      const isAccountNotFound = error.response?.status === 404 &&
        error.response?.data?.message === 'Không tìm thấy tài khoản'
      if (isAccountNotFound) {
        clearExpiredCustomerSession()
        if (window.location.pathname.startsWith('/account')) {
          window.location.href = '/auth'
        }
      }
      return Promise.reject(error)
    }
  )

  return api
}

// Helper function to get taiKhoanId from authenticated user
const getTaiKhoanId = () => {
  const userInfo = localStorage.getItem('user_info')
  if (userInfo) {
    try {
      const user = JSON.parse(userInfo)
      const accountId = Number(user?.id ?? user?.taiKhoanId)
      if (Number.isInteger(accountId) && accountId > 0) return accountId
    } catch (error) {
      console.error('Error parsing user info:', error)
    }
  }
  const storedAccountId = Number(localStorage.getItem('taiKhoanId'))
  if (Number.isInteger(storedAccountId) && storedAccountId > 0) return storedAccountId
  throw new Error('Không xác định được tài khoản đăng nhập; vui lòng đăng nhập lại')
}

// Helper function to set taiKhoanId for testing
const setTaiKhoanId = (id) => {
  localStorage.setItem('taiKhoanId', id.toString())
}

export const customerAPI = {
  // Danh sách sản phẩm yêu thích gắn với phiên đăng nhập của khách hàng.
  getFavorites: async () => {
    const api = createAuthenticatedAPI()
    const response = await api.get('/khach-hang-client/favorites')
    return response.data
  },

  addFavorite: async (productId) => {
    const api = createAuthenticatedAPI()
    const response = await api.post(`/khach-hang-client/favorites/${productId}`)
    return response.data
  },

  removeFavorite: async (productId) => {
    const api = createAuthenticatedAPI()
    const response = await api.delete(`/khach-hang-client/favorites/${productId}`)
    return response.data
  },

  // Get customer profile
  getProfile: async (taiKhoanId = null) => {
    const api = createAuthenticatedAPI()
    const accountId = taiKhoanId || getTaiKhoanId()
    const response = await api.get('/khach-hang-client/profile', {
      params: { taiKhoanId: accountId }
    })
    return response.data
  },

  // Update the authenticated customer's real profile record.
  updateProfile: async (profileData) => {
    const api = createAuthenticatedAPI()
    const response = await api.put('/khach-hang-client/profile', profileData)
    return response.data
  },

  // Get customer overview/dashboard
  getOverview: async (taiKhoanId = null) => {
    const api = createAuthenticatedAPI()
    const accountId = taiKhoanId || getTaiKhoanId()
    const response = await api.get('/khach-hang-client/overview', {
      params: { taiKhoanId: accountId }
    })
    return response.data
  },

  // Get customer order history
  getOrderHistory: async (page = 0, size = 10) => {
    const api = createAuthenticatedAPI()
    const response = await api.get('/khach-hang-client/orders', {
      params: { page, size }
    })
    return response.data
  },

  // Get customer order details
  getOrderDetails: async (orderCode) => {
    const api = createAuthenticatedAPI()
    const response = await api.get(`/khach-hang-client/orders/${encodeURIComponent(orderCode)}`)
    return response.data
  },

  cancelPendingOrder: async (orderCode, lyDo) => {
    const api = createAuthenticatedAPI()
    if (!localStorage.getItem('token')) throw new Error('Vui lòng đăng nhập lại để hủy đơn hàng')
    const response = await api.post(`/khach-hang-client/orders/${encodeURIComponent(orderCode)}/huy`,
      { lyDo })
    return response.data
  },

  // Get customer addresses
  getAddresses: async (taiKhoanId = null) => {
    const api = createAuthenticatedAPI()
    const accountId = taiKhoanId || getTaiKhoanId()
    const response = await api.get('/khach-hang-client/addresses', {
      params: { taiKhoanId: accountId }
    })
    return response.data
  },

  // Add new address
  addAddress: async (addressData, taiKhoanId = null) => {
    const api = createAuthenticatedAPI()
    const accountId = taiKhoanId || getTaiKhoanId()
    const response = await api.post('/khach-hang-client/addresses', addressData, {
      params: { taiKhoanId: accountId }
    })
    return response.data
  },

  // Update address
  updateAddress: async (addressId, addressData, taiKhoanId = null) => {
    const api = createAuthenticatedAPI()
    const accountId = taiKhoanId || getTaiKhoanId()
    const response = await api.put(`/khach-hang-client/addresses/${addressId}`, addressData, {
      params: { taiKhoanId: accountId }
    })
    return response.data
  },

  // Delete address
  deleteAddress: async (addressId, taiKhoanId = null) => {
    const api = createAuthenticatedAPI()
    const accountId = taiKhoanId || getTaiKhoanId()
    const response = await api.delete(`/khach-hang-client/addresses/${addressId}`, {
      params: { taiKhoanId: accountId }
    })
    return response.data
  },

  // Set default address
  setDefaultAddress: async (addressId, taiKhoanId = null) => {
    const api = createAuthenticatedAPI()
    const accountId = taiKhoanId || getTaiKhoanId()
    const response = await api.put(`/khach-hang-client/addresses/${addressId}/set-default`, {}, {
      params: { taiKhoanId: accountId }
    })
    return response.data
  },

  // Search order by code (for guest users)
  searchOrderByCode: async (orderCode) => {
    const api = axios.create({ baseURL: API_BASE_URL })
    const response = await api.get('/ban-hang-client/tra-cuu-don-hang', {
      params: { ma: orderCode }
    })
    return {
      success: true,
      data: response.data
    }
  },

  // =========================================================================
  // API YÊU CẦU TRẢ HÀNG DÀNH RIÊNG CHO KHÁCH HÀNG ĐĂNG NHẬP
  // =========================================================================
  /**
   * Gửi yêu cầu trả hàng (Hoàn hàng)
   * Endpoint xác thực phiên khách hàng và quyền sở hữu đơn bằng mã đơn.
   */
  requestReturnOrder: async (orderCode, lyDo) => {
    const api = createAuthenticatedAPI()
    const response = await api.post(
      `/khach-hang-client/orders/${encodeURIComponent(orderCode)}/yeu-cau-hoan-hang`,
      { lyDo }
    )
    return response.data
  },

  // Partial return/exchange workflow. These endpoints always use the real backend
  // and are scoped to the authenticated customer session.
  getReturnOptions: async (orderCode) => {
    const api = createAuthenticatedAPI()
    const response = await api.get(`/khach-hang-client/orders/${encodeURIComponent(orderCode)}/return-options`)
    return response.data?.data ?? response.data
  },

  getReturnRequests: async (orderCode) => {
    const api = createAuthenticatedAPI()
    const response = await api.get(`/khach-hang-client/orders/${encodeURIComponent(orderCode)}/return-requests`)
    return response.data?.data ?? response.data
  },

  getCustomerReturnRequests: async () => {
    const api = createAuthenticatedAPI()
    const response = await api.get('/khach-hang-client/return-requests')
    return response.data?.data ?? response.data
  },

  uploadReturnProof: async (files) => {
    const api = createAuthenticatedAPI()
    const form = new FormData()
    files.forEach(file => form.append('files', file))
    const response = await api.post('/khach-hang-client/return-proof', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    return response.data?.data ?? response.data
  },

  createPartialReturnRequest: async (orderCode, request) => {
    const api = createAuthenticatedAPI()
    const response = await api.post(`/khach-hang-client/orders/${encodeURIComponent(orderCode)}/return-requests`, request)
    return response.data?.data ?? response.data
  },

  cancelPartialReturnRequest: async (ticketId) => {
    const api = createAuthenticatedAPI()
    const response = await api.post(`/khach-hang-client/return-requests/${ticketId}/cancel`)
    return response.data?.data ?? response.data
  },

  supplementPartialReturnRequest: async (orderCode, ticketId, request) => {
    const api = createAuthenticatedAPI()
    const response = await api.post(`/khach-hang-client/orders/${encodeURIComponent(orderCode)}/return-requests/${ticketId}/supplement`, request)
    return response.data?.data ?? response.data
  },

  confirmOrderReceived: async (orderCode) => {
    const api = createAuthenticatedAPI()
    const response = await api.post(
      `/khach-hang-client/orders/${encodeURIComponent(orderCode)}/xac-nhan-da-nhan`
    )
    return response.data
  },

  // =========================================================================
  // API MUA LẠI ĐƠN HÀNG
  // =========================================================================
  muaLaiDonHang: async (orderId, customerId = null) => {
    const api = createAuthenticatedAPI()
    
    let idKhachHang = customerId;
    if (!idKhachHang) {
      const user = customerAPI.getCurrentUser();
      idKhachHang = user?.khachHangId || user?.id; 
    }

    if (!idKhachHang) {
      throw new Error('Không tìm thấy ID khách hàng. Vui lòng đăng nhập lại!');
    }

    try {
      const response = await api.post(`/hoa-don/${orderId}/mua-lai`, null, {
        params: { idKhachHang: idKhachHang }
      })
      return response.data
    } catch (error) {
      if (error.response && error.response.data && error.response.data.message) {
        throw new Error(error.response.data.message);
      }
      throw new Error("Không thể thực hiện mua lại đơn hàng lúc này!");
    }
  },

  // Helper methods
  setTaiKhoanId: setTaiKhoanId,
  getTaiKhoanId: getTaiKhoanId,

  isAuthenticated: () => {
    const isLoggedIn = localStorage.getItem('is_logged_in') === 'true'
    const userInfo = localStorage.getItem('user_info')
    return isLoggedIn && userInfo
  },

  getCurrentUser: () => {
    const userInfo = localStorage.getItem('user_info')
    if (userInfo) {
      try {
        return JSON.parse(userInfo)
      } catch (error) {
        console.error('Error parsing user info:', error)
        return null
      }
    }
    return null
  }
}

export default customerAPI
