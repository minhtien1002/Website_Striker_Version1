import axios from 'axios'
import authService from './authService.js'
import { API_BASE_URL } from '../config/api.js'

// Create axios instance with default config
const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  }
})

// Cart API endpoints
export const cartAPI = {
  // 1. Tạo hóa đơn chờ (Create pending invoice)
  createPendingInvoice: async (customerId = null) => {
    try {
      const url = '/ban-hang-client/hoa-don-cho'
      const params = customerId ? { khachHangId: customerId } : {}
      
      const response = await apiClient.post(url, null, { params })
      return response.data
    } catch (error) {
      console.error('Error creating pending invoice:', error)
      throw new Error(error.response?.data || 'Không thể tạo hóa đơn chờ')
    }
  },

  // 2. Lấy hóa đơn chờ của khách hàng (Get pending invoices by customer)
  getPendingInvoicesByCustomer: async (customerId) => {
    try {
      const response = await apiClient.get(`/ban-hang-client/hoa-don-cho/khach-hang/${customerId}`)
      return response.data
    } catch (error) {
      console.error('Error fetching pending invoices:', error)
      throw new Error(error.response?.data || 'Không thể lấy danh sách hóa đơn chờ')
    }
  },

  // 3. Thêm sản phẩm vào giỏ hàng (Add product to cart)
  addToCart: async (invoiceId, productData) => {
    try {
      const requestBody = {
        idChiTietSanPham: productData.idChiTietSanPham,
        soLuong: productData.soLuong,
        gia: productData.gia
      }

      const response = await apiClient.post(
        `/ban-hang-client/gio-hang/${invoiceId}/them-san-pham`,
        requestBody
      )
      return response.data
    } catch (error) {
      console.error('Error adding to cart:', error)
      // Giữ AxiosError để CartService có thể nhận diện invoice cũ (400/404),
      // tạo hóa đơn chờ mới rồi thử thêm lại thay vì mắc kẹt ở hóa đơn đã hủy.
      throw error
    }
  },

  // 4. Lấy giỏ hàng (Get cart)
  getCart: async (invoiceId) => {
    try {
      console.log('Getting cart for invoiceId:', invoiceId)
      const response = await apiClient.get(`/ban-hang-client/gio-hang/${invoiceId}`)
      console.log('Cart API full response:', response)
      console.log('Cart API response data:', response.data)
      console.log('Cart API response structure:', {
        id: response.data?.id,
        items: response.data?.items,
        itemsLength: response.data?.items?.length,
        totalItems: response.data?.totalItems,
        tongTien: response.data?.tongTien
      })
      return response.data
    } catch (error) {
      if (error.response?.status === 404) {
        console.log('Cart not found (404) - this is normal for empty cart')
        return null // Giỏ hàng trống - không phải lỗi
      }
      console.error('Error fetching cart:', error)
      throw error
    }
  },

  // 5. Cập nhật số lượng sản phẩm trong giỏ (Update cart item quantity)
  updateCartItem: async (invoiceId, cartItemId, quantity) => {
    try {
      const requestBody = {
        soLuong: quantity
      }

      const response = await apiClient.put(
        `/ban-hang-client/gio-hang/${invoiceId}/san-pham/${cartItemId}`,
        requestBody
      )
      return response.data
    } catch (error) {
      console.error('Error updating cart item:', error)
      throw new Error(error.response?.data || 'Không thể cập nhật số lượng sản phẩm')
    }
  },

  // 6. Xóa sản phẩm khỏi giỏ hàng (Remove item from cart)
  removeFromCart: async (invoiceId, cartItemId) => {
    try {
      const response = await apiClient.delete(
        `/ban-hang-client/gio-hang/${invoiceId}/san-pham/${cartItemId}`
      )
      return response.data
    } catch (error) {
      console.error('Error removing from cart:', error)
      throw new Error(error.response?.data || 'Không thể xóa sản phẩm khỏi giỏ hàng')
    }
  },

  // 7. Xóa toàn bộ giỏ hàng (Clear entire cart)
  clearCart: async (invoiceId) => {
    try {
      const response = await apiClient.delete(`/ban-hang-client/gio-hang/${invoiceId}/xoa-tat-ca`)
      return response.data
    } catch (error) {
      console.error('Error clearing cart:', error)
      throw new Error(error.response?.data || 'Không thể xóa toàn bộ giỏ hàng')
    }
  },

  // 8. Thanh toán (Process payment)
  processPayment: async (invoiceId, paymentData) => {
    try {
      const requestBody = {
        phuongThucThanhToan: paymentData.phuongThucThanhToan || 'Tiền mặt',
        tienKhachDua: paymentData.tienKhachDua || 0,
        ghiChu: paymentData.ghiChu || ''
      }

      const response = await apiClient.post(
        `/ban-hang-client/thanh-toan/${invoiceId}`,
        requestBody
      )
      return response.data
    } catch (error) {
      console.error('Error processing payment:', error)
      throw new Error(error.response?.data || 'Không thể xử lý thanh toán')
    }
  },

  // 9. Lấy chi tiết đơn hàng (Get order details)
  getOrderDetails: async (invoiceId) => {
    try {
      const response = await apiClient.get(`/ban-hang-client/don-hang/${invoiceId}`)
      return response.data
    } catch (error) {
      console.error('Error getting order details:', error)
      // Fallback: try to get invoice details from admin API
      try {
        const fallbackResponse = await apiClient.get(`/hoa-don/${invoiceId}`)
        return fallbackResponse.data
      } catch (fallbackError) {
        console.error('Fallback API also failed:', fallbackError)
        throw new Error('Không thể tải thông tin đơn hàng')
      }
    }
  }
}

// Cart Service - Business logic layer
export class CartService {
  constructor() {
    // Don't cache these values, always get from localStorage
  }
  
  get currentInvoiceId() {
    return localStorage.getItem('currentInvoiceId')
  }
  
  get customerId() {
    // Khách đã đăng nhập với vai trò khách hàng: dùng đúng customerId của họ.
    // KHÔNG fallback về 1 (khách lẻ) khi đã đăng nhập — làm vậy sẽ gộp nhầm
    // giỏ hàng của họ vào giỏ hàng dùng chung của "khách lẻ" mặc định.
    if (authService.isAuthenticated()) {
      const user = authService.getUser()
      if (user?.customerId) {
        return user.customerId
      }
      if (authService.isCustomer()) {
        throw new Error('Tài khoản khách hàng chưa có mã hồ sơ. Vui lòng đăng xuất rồi đăng nhập lại.')
      }
    }

    // Khách chưa đăng nhập (guest): trả về null để backend tự tạo một hóa đơn
    // chờ RIÊNG cho phiên này, thay vì gộp chung mọi khách vãng lai vào 1 giỏ.
    return null
  }

  get currentInvoiceOwner() {
    const customerId = this.customerId
    return customerId ? `customer:${customerId}` : 'guest'
  }

  setCurrentInvoice(invoiceId) {
    if (!invoiceId) return
    localStorage.setItem('currentInvoiceId', invoiceId)
    localStorage.setItem('currentInvoiceOwner', this.currentInvoiceOwner)
  }

  clearCurrentInvoice() {
    localStorage.removeItem('currentInvoiceId')
    localStorage.removeItem('currentInvoiceOwner')
  }

  ensureCurrentInvoiceOwner() {
    if (!this.currentInvoiceId) return false
    const storedOwner = localStorage.getItem('currentInvoiceOwner')
    if (!storedOwner) return null // Giỏ cũ: cần xác minh với API trước khi quyết định.
    if (storedOwner === this.currentInvoiceOwner) return true

    // Phiên bản cũ không lưu chủ giỏ hàng, nên không thể tái sử dụng an toàn
    // ID còn sót từ phiên khách/phiên đăng nhập khác.
    this.clearCurrentInvoice()
    return false
  }

  cartBelongsToCurrentUser(cart) {
    const expectedCustomerId = this.customerId
    const actualCustomerId = cart?.idKhachHang
    if (expectedCustomerId == null) {
      const isGuestCart = actualCustomerId == null ||
        String(cart?.tenKhachHang || '').trim().toLocaleLowerCase('vi') === 'khách lẻ'
      return isGuestCart
    }
    return Number(actualCustomerId) === Number(expectedCustomerId)
  }

  isDraftCart(cart) {
    // Backend cũ chưa trả trạng thái; khi có trường này, chỉ nhận hóa đơn chờ (0).
    return cart?.trangThaiHoaDon == null || Number(cart.trangThaiHoaDon) === 0
  }

  // Lấy hoặc tạo hóa đơn chờ
  async getOrCreatePendingInvoice() {
    try {
      const ownerState = this.ensureCurrentInvoiceOwner()
      if (this.currentInvoiceId && ownerState !== false) {
        const currentId = this.currentInvoiceId
        let cart = null
        try {
          cart = await cartAPI.getCart(currentId)
        } catch (error) {
          if (![400, 404].includes(error.response?.status)) throw error
        }
        if (cart && this.cartBelongsToCurrentUser(cart) && this.isDraftCart(cart)) {
          // Lưu dấu chủ sở hữu cho các lần tải tiếp theo; tương thích giỏ tạo trước bản vá.
          this.setCurrentInvoice(currentId)
          return { id: currentId }
        }
      }

      // Không tái sử dụng hóa đơn đã thanh toán, đã hủy, không còn tồn tại,
      // hoặc thuộc khách hàng/phiên khác.
      this.clearCurrentInvoice()
      const invoiceData = await cartAPI.createPendingInvoice(this.customerId)
      this.setCurrentInvoice(invoiceData.id)
      return invoiceData
    } catch (error) {
      console.error('Error getting or creating pending invoice:', error)
      throw error
    }
  }

  // Thêm sản phẩm vào giỏ hàng
  async addToCart(productDetailId, quantity, price) {
    try {
      // Đảm bảo có hóa đơn chờ
      await this.getOrCreatePendingInvoice()

      const productData = {
        idChiTietSanPham: productDetailId,
        soLuong: quantity,
        gia: price
      }

      const cartData = await cartAPI.addToCart(this.currentInvoiceId, productData)
      return cartData
    } catch (error) {
      console.error('Error adding to cart:', error)
      
      const responseMessage = error.response?.data?.message || error.response?.data || ''
      const staleInvoice = error.response?.status === 404 || (
        error.response?.status === 400 &&
        /hóa đơn này không phải hóa đơn chờ|không tìm thấy hóa đơn/i.test(String(responseMessage))
      )
      // Chỉ tạo hóa đơn mới khi invoice cũ không còn là bản nháp; lỗi tồn kho
      // hoặc sản phẩm ngừng bán phải giữ nguyên giỏ hiện tại.
      if (staleInvoice) {
        console.log('Invoice may be invalid, recreating and retrying...')
        this.clearCurrentInvoice()
        await this.getOrCreatePendingInvoice()
        
        const productData = {
          idChiTietSanPham: productDetailId,
          soLuong: quantity,
          gia: price
        }
        
        const cartData = await cartAPI.addToCart(this.currentInvoiceId, productData)
        return cartData
      }
      
      throw error
    }
  }

  // Lấy giỏ hàng hiện tại
  async getCart() {
    try {
      if (!this.currentInvoiceId) {
        console.log('No currentInvoiceId found - cart is empty')
        return null
      }

      const ownerState = this.ensureCurrentInvoiceOwner()
      if (ownerState === false) return null

      console.log('CartService getting cart with invoiceId:', this.currentInvoiceId)
      console.log('CartService calling API endpoint:', `/ban-hang-client/gio-hang/${this.currentInvoiceId}`)
      const cart = await cartAPI.getCart(this.currentInvoiceId)
      if (!cart) return null
      if (!this.cartBelongsToCurrentUser(cart)) {
        this.clearCurrentInvoice()
        return null
      }
      if (!this.isDraftCart(cart)) {
        this.clearCurrentInvoice()
        return null
      }
      if (ownerState === null) this.setCurrentInvoice(this.currentInvoiceId)
      console.log('CartService received cart data:', cart)
      console.log('CartService cart.items:', cart?.items)
      console.log('CartService cart.totalItems:', cart?.totalItems)
      
      // If cart is null, it means empty cart (not an error)
      if (!cart) {
        console.log('Cart is empty (API returned null)')
      }
      
      return cart
    } catch (error) {
      // Only log as error if it's a real API error, not empty cart
      if (error.message && !error.message.includes('404')) {
        console.error('Real error getting cart:', error)
        throw error
      }
      console.log('Cart not found (likely empty):', error.message)
      return null
    }
  }

  // Cập nhật số lượng sản phẩm
  async updateQuantity(cartItemId, quantity) {
    try {
      if (!this.currentInvoiceId) {
        throw new Error('Giỏ hàng trống. Vui lòng thêm sản phẩm trước khi cập nhật.')
      }

      console.log('Updating quantity:', { invoiceId: this.currentInvoiceId, cartItemId, quantity })
      const cartData = await cartAPI.updateCartItem(this.currentInvoiceId, cartItemId, quantity)
      console.log('Update quantity result:', cartData)
      return cartData
    } catch (error) {
      console.error('Error updating quantity:', error)
      throw error
    }
  }

  // Xóa sản phẩm khỏi giỏ hàng
  async removeItem(cartItemId) {
    try {
      if (!this.currentInvoiceId) {
        throw new Error('Giỏ hàng trống. Không có sản phẩm để xóa.')
      }

      console.log('Removing item:', { invoiceId: this.currentInvoiceId, cartItemId })
      const cartData = await cartAPI.removeFromCart(this.currentInvoiceId, cartItemId)
      console.log('Remove item result:', cartData)
      return cartData
    } catch (error) {
      console.error('Error removing item:', error)
      throw error
    }
  }

  // Xóa toàn bộ giỏ hàng
  async clearCart() {
    try {
      if (!this.currentInvoiceId) {
        return
      }

      await cartAPI.clearCart(this.currentInvoiceId)
      
      // Reset local storage
      this.clearCurrentInvoice()
    } catch (error) {
      console.error('Error clearing cart:', error)
      throw error
    }
  }

  // Thanh toán
  async processPayment(paymentData) {
    try {
      if (!this.currentInvoiceId) {
        throw new Error('Giỏ hàng trống. Vui lòng thêm sản phẩm trước khi thanh toán.')
      }

      const result = await cartAPI.processPayment(this.currentInvoiceId, paymentData)
      
      // Reset giỏ hàng sau khi thanh toán thành công
      this.clearCurrentInvoice()
      
      return result
    } catch (error) {
      console.error('Error processing payment:', error)
      throw error
    }
  }

  // Lấy số lượng items trong giỏ hàng
  async getCartItemCount() {
    try {
      const cart = await this.getCart()
      return cart?.totalItems || 0
    } catch (error) {
      console.error('Error getting cart item count:', error)
      return 0
    }
  }

  // Set customer ID khi user đăng nhập
  setCustomerId(customerId) {
    this.customerId = customerId
    localStorage.setItem('customerId', customerId)
  }

  // Clear customer ID khi user đăng xuất
  clearCustomerId() {
    this.customerId = null
    localStorage.removeItem('customerId')
  }
}

// Export singleton instance
export const cartService = new CartService()

export default cartAPI
