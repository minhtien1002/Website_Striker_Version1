import { customerAPI } from '@/api/customerAPI'
import { productAPI } from '@/services/productAPI.js'
import { cartService } from '@/services/cartAPI.js'

const unwrap = (response) => response?.data?.data ?? response?.data ?? response

/** Rebuild an order using stable variant IDs and current product data/stock. */
export const reorderCustomerOrder = async (orderCode) => {
  if (!orderCode) throw new Error('Thiếu mã hóa đơn để mua lại.')

  const detailResponse = await customerAPI.getOrderDetails(orderCode)
  if (detailResponse?.success === false) {
    throw new Error(detailResponse.message || 'Không tải được chi tiết đơn hàng.')
  }

  const orderDetails = unwrap(detailResponse)
  const items = Array.isArray(orderDetails?.items)
    ? orderDetails.items
    : Array.isArray(orderDetails?.order?.items) ? orderDetails.order.items : []
  if (items.length === 0) throw new Error('Đơn hàng không có sản phẩm để mua lại.')

  const requestedByVariant = new Map()
  for (const item of items) {
    const variantId = Number(item.idChiTietSanPham)
    const quantity = Number(item.soLuong)
    if (!Number.isInteger(variantId) || variantId <= 0) {
      throw new Error('Đơn hàng thiếu mã biến thể sản phẩm; không thể mua lại an toàn.')
    }
    if (!Number.isInteger(quantity) || quantity <= 0) {
      throw new Error(`Số lượng “${item.tenSanPham || 'sản phẩm'}” không hợp lệ.`)
    }
    const previous = requestedByVariant.get(variantId)
    requestedByVariant.set(variantId, {
      quantity: quantity + (previous?.quantity || 0),
      itemName: item.tenSanPham || previous?.itemName || 'sản phẩm'
    })
  }

  const response = await productAPI.getAllProductDetailsWithDiscount()
  const variants = Array.isArray(response) ? response : response?.content || response?.data || []
  const validatedItems = []

  for (const [variantId, request] of requestedByVariant) {
    const variant = variants.find((candidate) => Number(candidate.id) === variantId)
    if (!variant) {
      throw new Error(`Biến thể “${request.itemName}” đã ngừng kinh doanh hoặc không còn khả dụng.`)
    }

    const stock = Number(variant.soLuongTonKho)
    if (!Number.isFinite(stock) || stock < request.quantity) {
      throw new Error(`“${variant.tenSanPham || request.itemName}” chỉ còn ${Number.isFinite(stock) ? Math.max(0, stock) : 0} sản phẩm; cần ${request.quantity}.`)
    }

    const regularPrice = Number(variant.giaBan)
    const salePrice = Number(variant.giaGiamGia)
    const currentPrice = Number.isFinite(salePrice) && salePrice > 0 && salePrice < regularPrice
      ? salePrice
      : regularPrice
    if (!Number.isFinite(currentPrice) || currentPrice <= 0) {
      throw new Error(`Không xác định được giá hiện tại của “${variant.tenSanPham || request.itemName}”.`)
    }
    validatedItems.push({ variantId, quantity: request.quantity, currentPrice })
  }

  // Validate every line before writing to the cart; the cart API rechecks stock per write.
  for (const item of validatedItems) {
    await cartService.addToCart(item.variantId, item.quantity, item.currentPrice)
  }
  return { itemCount: validatedItems.length }
}
