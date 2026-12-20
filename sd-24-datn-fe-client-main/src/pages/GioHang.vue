<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useToast } from 'vue-toastification'
import axios from 'axios'
import { cartService } from '@/services/cartAPI.js'
import { customerAPI } from '@/api/customerAPI.js'
import authService from '@/services/authService.js'
import { imageUrl } from '@/services/productAPI.js'
import { useConfirm } from '@/composables/useConfirm.js'
import { API_BASE_URL } from '@/config/api.js'

/**
 * Giỏ hàng + thanh toán trên MỘT màn:
 *  - tích chọn sản phẩm muốn thanh toán (phần không chọn được giữ lại trong giỏ),
 *  - thông tin khách / địa chỉ mặc định hiện sẵn, đổi được ngay tại chỗ,
 *  - phí vận chuyển lấy từ API theo địa chỉ, phiếu giảm giá tốt nhất được chọn tự động,
 *  - chỉ thao tác rủi ro (xóa/chốt đơn) mới hỏi xác nhận.
 */
const API = API_BASE_URL
// Cập nhật sang API v2 (2 cấp: Tỉnh/Thành phố -> Phường/Xã)
const PROVINCE_API = 'https://provinces.open-api.vn/api/v2' 
const router = useRouter()
const toast = useToast()
const { confirm } = useConfirm()

const user = authService.getUser?.() || JSON.parse(localStorage.getItem('user_info') || 'null')
const isLoggedIn = !!(user && localStorage.getItem('is_logged_in') === 'true')

const money = (v) => new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(v || 0)
const errMsg = (e, fb = 'Có lỗi xảy ra, vui lòng thử lại') => {
  const d = e?.response?.data
  return typeof d === 'string' && d ? d : d?.message || e?.message || fb
}
const onCartImageError = (event) => {
  if (event.target.dataset.fallbackApplied) return
  event.target.dataset.fallbackApplied = 'true'
  event.target.src = '/placeholder-product.svg'
}

// ---------------- Giỏ hàng ----------------
const loading = ref(true)
const busy = ref(false)
const items = ref([])
const selected = ref([])

const loadCart = async () => {
  try {
    const cart = await cartService.getCart()
    items.value = cart?.items || []
    // Mặc định chọn tất cả, giữ lựa chọn cũ nếu đã có
    const ids = items.value.map((i) => i.id)
    selected.value = selected.value.length ? selected.value.filter((id) => ids.includes(id)) : ids
  } catch (e) {
    items.value = []
  } finally {
    loading.value = false
  }
}

const selectedItems = computed(() => items.value.filter((i) => selected.value.includes(i.id)))
const allChecked = computed(() => items.value.length > 0 && selected.value.length === items.value.length)
const toggleAll = (on) => { selected.value = on ? items.value.map((i) => i.id) : [] }
const regularSubtotal = computed(() => selectedItems.value.reduce((s, i) => s + Number(i.giaBanGoc ?? i.gia ?? 0) * i.soLuong, 0))
const campaignSubtotal = computed(() => selectedItems.value.reduce((s, i) => s + Number(i.giaSauDotGiam ?? i.gia ?? 0) * i.soLuong, 0))
const campaignSavings = computed(() => Math.max(0, regularSubtotal.value - campaignSubtotal.value))
const totalQty = computed(() => selectedItems.value.reduce((s, i) => s + i.soLuong, 0))

const changeQty = async (item, qty, ev) => {
  if (!Number.isInteger(qty) || qty < 1) { toast.error('Số lượng phải lớn hơn 0'); if (ev) ev.target.value = item.soLuong; return }
  if (qty > item.soLuongTonKho) { toast.error(`Chỉ còn ${item.soLuongTonKho} sản phẩm`); if (ev) ev.target.value = item.soLuong; return }
  busy.value = true
  try { await cartService.updateQuantity(item.id, qty); await loadCart() }
  catch (e) { toast.error(errMsg(e)); if (ev) ev.target.value = item.soLuong }
  finally { busy.value = false }
}

const removeItem = async (item) => {
  const ok = await confirm({ title: 'Xóa sản phẩm khỏi giỏ hàng?', details: [`${item.tenSanPham} (${item.tenMauSac} / ${item.tenKichCo}) × ${item.soLuong}`], confirmText: 'Xóa', tone: 'danger' })
  if (!ok) return
  busy.value = true
  try { await cartService.removeItem(item.id); await loadCart(); toast.info('Đã xóa sản phẩm khỏi giỏ hàng') }
  catch (e) { toast.error(errMsg(e)) }
  finally { busy.value = false }
}

// ---------------- Thông tin nhận hàng ----------------
const form = reactive({ ten: '', soDienThoai: '', email: '', ghiChu: '' })
const errors = reactive({})
const addresses = ref([])
const addressMode = ref('saved') // saved | new
const selectedAddressId = ref(null)
const newAddr = reactive({ tinh: '', phuong: '', chiTiet: '' })
const provinces = ref([])
const wards = ref([])

const savedAddress = computed(() => addresses.value.find((a) => a.id === selectedAddressId.value) || null)
const fullAddress = computed(() => {
  if (addressMode.value === 'saved' && savedAddress.value) {
    const a = savedAddress.value
    return [a.diaChiCuThe, a.phuong, a.quan, a.thanhPho].filter(Boolean).join(', ')
  }
  if (newAddr.chiTiet.trim() && newAddr.phuong && newAddr.tinh) {
    return `${newAddr.chiTiet.trim()}, ${newAddr.phuong}, ${newAddr.tinh}`
  }
  return ''
})

const loadProfile = async () => {
  if (!isLoggedIn) { addressMode.value = 'new'; return }
  let profile = null
  try {
    const response = await customerAPI.getProfile()
    profile = response?.data || response
    form.ten = profile?.ten || user?.ten || user?.fullName || user?.name || ''
    form.soDienThoai = profile?.soDienThoai || user?.soDienThoai || user?.phoneNumber || ''
    form.email = profile?.email || user?.email || ''
  } catch { /* vẫn cho nhập tay */ }
  try {
    const response = await customerAPI.getAddresses()
    addresses.value = (Array.isArray(response?.data) ? response.data : Array.isArray(response) ? response : [])
      .filter((address) => address && address.deleted !== true)
      .map((address) => ({
        ...address,
        tenNguoiNhan: address.tenNguoiNhan || address.tenKhachHang || '',
        soDienThoai: address.soDienThoai || address.soDienThoaiKhachHang || ''
      }))

    // Hồ sơ có địa chỉ mặc định nhưng endpoint danh sách địa chỉ chưa trả được
    // thì vẫn điền được thông tin đã lưu, không bắt khách nhập lại mỗi lần mua.
    if (!addresses.value.length && profile?.defaultAddressId && (profile.diaChiCuThe || profile.phuong || profile.thanhPho)) {
      addresses.value = [{
        id: profile.defaultAddressId,
        tenNguoiNhan: profile.ten || form.ten,
        soDienThoai: profile.soDienThoai || form.soDienThoai,
        thanhPho: profile.thanhPho,
        quan: profile.quan,
        phuong: profile.phuong,
        diaChiCuThe: profile.diaChiCuThe,
        macDinh: true
      }]
    }

    const macDinh = addresses.value.find((a) => a.macDinh) || addresses.value[0]
    if (macDinh) {
      selectedAddressId.value = macDinh.id
      form.ten = macDinh.tenNguoiNhan || form.ten
      form.soDienThoai = macDinh.soDienThoai || form.soDienThoai
    }
    else addressMode.value = 'new'
  } catch { addressMode.value = 'new' }
}

watch([selectedAddressId, addressMode], () => {
  if (addressMode.value !== 'saved' || !savedAddress.value) return
  form.ten = savedAddress.value.tenNguoiNhan || form.ten
  form.soDienThoai = savedAddress.value.soDienThoai || form.soDienThoai
})

const loadProvinces = async () => {
  try { 
    provinces.value = (await axios.get(`${PROVINCE_API}/p/`)).data 
  } catch { provinces.value = [] }
}

watch(() => newAddr.tinh, async (name) => {
  newAddr.phuong = ''; wards.value = []
  const p = provinces.value.find((x) => x.name === name)
  if (p) {
    try { 
      const res = await axios.get(`${PROVINCE_API}/p/${p.code}?depth=2`)
      wards.value = res.data.wards || [] 
    } catch { /* bỏ qua */ }
  }
})

// ---------------- Phí vận chuyển (API) ----------------
const shipping = reactive({ fee: null, loading: false, error: '', source: '' })
let shipTimer = null
watch([fullAddress, totalQty], () => {
  clearTimeout(shipTimer)
  shipping.fee = null; shipping.error = ''
  if (!fullAddress.value || !totalQty.value) return
  shipping.loading = true
  shipTimer = setTimeout(async () => {
    try {
      const { data } = await axios.get(`${API}/ban-hang-client/phi-van-chuyen`, { params: { diaChi: fullAddress.value, soLuong: totalQty.value } })
      shipping.fee = Number(data.phiVanChuyen); shipping.source = data.nguon
    } catch (e) { shipping.error = errMsg(e, 'Không tính được phí vận chuyển') }
    finally { shipping.loading = false }
  }, 350)
})

// ---------------- Phiếu giảm giá ----------------
const vouchers = ref([])
const productVoucherId = ref(null)
const shippingVoucherId = ref(null)
const manualProductVoucher = ref(false)
const manualShippingVoucher = ref(false)
const voucherCode = ref('')
const voucherCodeMessage = ref('')
const vouchersError = ref('')
const isShippingVoucher = (voucher) => String(voucher?.loaiApDung || 'DON_HANG').toUpperCase() === 'PHI_VAN_CHUYEN'
const productVouchers = computed(() => vouchers.value.filter((voucher) => !isShippingVoucher(voucher)))
const shippingVouchers = computed(() => vouchers.value.filter(isShippingVoucher))
const selectedProductVoucher = computed(() => productVouchers.value.find((v) => v.id === productVoucherId.value && v.hopLe) || null)
const selectedShippingVoucher = computed(() => shippingVouchers.value.find((v) => v.id === shippingVoucherId.value && v.hopLe) || null)
const productVoucherAmount = computed(() => Number(selectedProductVoucher.value?.soTienGiam || 0))
// Đợt giảm và voucher tiền hàng không cộng dồn. Khi bằng nhau, giữ đợt giảm để
// khách không phải tiêu voucher; voucher phí vận chuyển vẫn độc lập.
const useProductVoucher = computed(() => Boolean(selectedProductVoucher.value) && productVoucherAmount.value > campaignSavings.value)
const productDiscount = computed(() => useProductVoucher.value ? productVoucherAmount.value : 0)
const appliedCampaignDiscount = computed(() => useProductVoucher.value ? 0 : campaignSavings.value)
const appliedProductSavings = computed(() => Math.max(productDiscount.value, appliedCampaignDiscount.value))
const shippingDiscount = computed(() => Number(selectedShippingVoucher.value?.soTienGiam || 0))
const discount = computed(() => appliedProductSavings.value + shippingDiscount.value)
const campaignNames = computed(() => [...new Set(selectedItems.value.map((item) => item.tenDotGiamGia).filter(Boolean))])
const appliedProductOfferLabel = computed(() => {
  if (useProductVoucher.value) return `Voucher tiền hàng · ${selectedProductVoucher.value?.ma || ''}`.trim()
  if (campaignSavings.value > 0) return `Đợt giảm giá${campaignNames.value.length ? ` · ${campaignNames.value.join(', ')}` : ''}`
  return 'Ưu đãi tiền hàng'
})
const displayUnitPrice = (item) => {
  const original = Number(item.giaBanGoc ?? item.gia ?? 0)
  const campaign = Number(item.giaSauDotGiam ?? item.gia ?? 0)
  const itemSelected = selected.value.includes(item.id)
  return itemSelected && useProductVoucher.value ? original : Math.min(original, campaign)
}
const displayCampaignPrice = (item) => displayUnitPrice(item) < Number(item.giaBanGoc ?? item.gia ?? 0)
const fetchAvailableVouchers = async () => {
  const token = isLoggedIn ? localStorage.getItem('token') : null
  if (isLoggedIn && !token) throw new Error('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại để kiểm tra voucher cá nhân.')
  const { data } = await axios.get(`${API}/vouchers/checkout-available`, {
    params: { orderAmount: regularSubtotal.value, phiVanChuyen: shipping.fee || 0 },
    headers: token ? { Authorization: `Bearer ${token}` } : {}
  })
  return Array.isArray(data) ? data : []
}

const reconcileVoucherAfterCheckoutFailure = async (error) => {
  const chosen = [
    { scope: 'product', id: productVoucherId.value, voucher: selectedProductVoucher.value },
    { scope: 'shipping', id: shippingVoucherId.value, voucher: selectedShippingVoucher.value }
  ].filter((selection) => selection.id != null)
  if (!chosen.length) return false

  try {
    const fresh = await fetchAvailableVouchers()
    const responseText = errMsg(error, '').toLocaleLowerCase('vi-VN')
    const invalidReason = /hết lượt|hết hạn|hết hiệu lực|không còn hoạt động|đã dùng hết|không đủ điều kiện|không được sử dụng|không tìm thấy phiếu|phiếu giảm giá/.test(responseText)
    const removed = []

    for (const selection of chosen) {
      const current = fresh.find((voucher) => String(voucher.id) === String(selection.id))
      const namedByServer = selection.voucher?.ma
        && responseText.includes(String(selection.voucher.ma).toLocaleLowerCase('vi-VN'))
        && invalidReason
      if (!current || !current.hopLe || namedByServer) {
        if (selection.scope === 'product') {
          productVoucherId.value = null
          manualProductVoucher.value = true
        } else {
          shippingVoucherId.value = null
          manualShippingVoucher.value = true
        }
        removed.push(selection.voucher?.ma || String(selection.id))
      }
    }

    if (!removed.length) return false
    vouchers.value = fresh
    if (removed.some((code) => voucherCode.value.trim().toLocaleUpperCase('vi-VN') === String(code).toLocaleUpperCase('vi-VN'))) {
      voucherCode.value = ''
      voucherCodeMessage.value = ''
    }
    toast.info(`Voucher ${removed.join(', ')} vừa hết hiệu lực/hết lượt hoặc không còn đủ điều kiện. Đã gỡ voucher và tính lại tổng tiền; vui lòng kiểm tra rồi đặt hàng lại.`)
    return true
  } catch {
    // Không xóa voucher chỉ vì không thể tải lại danh sách; giữ nguyên thông tin để tránh mất lựa chọn.
    return false
  }
}
let vTimer = null
watch([regularSubtotal, () => shipping.fee], () => {
  clearTimeout(vTimer)
  vTimer = setTimeout(async () => {
    if (!regularSubtotal.value) {
      vouchers.value = []
      productVoucherId.value = null
      shippingVoucherId.value = null
      manualProductVoucher.value = false
      manualShippingVoucher.value = false
      return
    }
    try {
      vouchersError.value = ''
      const available = await fetchAvailableVouchers()
      vouchers.value = available
      if (!manualProductVoucher.value || !productVouchers.value.find((v) => v.id === productVoucherId.value && v.hopLe)) {
        productVoucherId.value = productVouchers.value.find((v) => v.hopLe)?.id ?? null
        manualProductVoucher.value = false
      }
      if (!manualShippingVoucher.value || !shippingVouchers.value.find((v) => v.id === shippingVoucherId.value && v.hopLe)) {
        shippingVoucherId.value = shippingVouchers.value.find((v) => v.hopLe)?.id ?? null
        manualShippingVoucher.value = false
      }
    } catch (e) {
      vouchers.value = []
      productVoucherId.value = null
      shippingVoucherId.value = null
      vouchersError.value = errMsg(e, 'Không tải được danh sách mã giảm giá')
    }
  }, 300)
}, { immediate: true })

const applyVoucherCode = () => {
  const code = voucherCode.value.trim().toUpperCase()
  voucherCodeMessage.value = ''
  if (!code) { voucherCodeMessage.value = 'Vui lòng nhập mã phiếu giảm giá'; return }
  const voucher = vouchers.value.find((v) => String(v.ma || '').trim().toUpperCase() === code)
  if (!voucher) { voucherCodeMessage.value = 'Mã không tồn tại hoặc không dành cho tài khoản này'; return }
  if (!voucher.hopLe) { voucherCodeMessage.value = voucher.lyDo || 'Đơn hàng chưa đủ điều kiện áp dụng'; return }
  if (isShippingVoucher(voucher)) {
    shippingVoucherId.value = voucher.id
    manualShippingVoucher.value = true
  } else {
    productVoucherId.value = voucher.id
    manualProductVoucher.value = true
  }
  voucherCode.value = voucher.ma
  const scope = isShippingVoucher(voucher) ? 'phí vận chuyển' : 'tiền hàng'
  if (!isShippingVoucher(voucher) && Number(voucher.soTienGiam || 0) <= campaignSavings.value) {
    voucherCodeMessage.value = `Đã chọn ${voucher.ma}, nhưng đợt giảm đang có lợi hơn. Voucher tiền hàng sẽ chưa bị sử dụng.`
  } else {
    voucherCodeMessage.value = `Đã chọn ${voucher.ma} cho ${scope}, mức giảm ${money(voucher.soTienGiam)} sẽ được kiểm tra lại khi đặt hàng.`
  }
}

// ---------------- Thanh toán ----------------
const paymentMethod = ref('COD')
const total = computed(() => Math.max(0, regularSubtotal.value + (shipping.fee || 0) - discount.value))

const validate = () => {
  Object.keys(errors).forEach((k) => delete errors[k])
  const ten = form.ten.trim().replace(/\s+/g, ' ')
  if (ten.length < 2 || !/^[\p{L} ]+$/u.test(ten)) errors.ten = 'Họ tên tối thiểu 2 ký tự, chỉ gồm chữ cái'
  if (!/^0(3|5|7|8|9)\d{8}$/.test(form.soDienThoai.trim())) errors.soDienThoai = 'Số điện thoại 10 số, bắt đầu bằng 03/05/07/08/09'
  if (form.email.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(form.email.trim())) errors.email = 'Email không đúng định dạng'
  if (!isLoggedIn && !form.email.trim()) errors.email = 'Vui lòng nhập email để nhận thông tin đơn hàng'
  if (!fullAddress.value) errors.diaChi = 'Vui lòng chọn hoặc nhập đầy đủ địa chỉ giao hàng'
  else if (addressMode.value === 'new' && newAddr.chiTiet.trim().length < 5) errors.diaChi = 'Địa chỉ cụ thể tối thiểu 5 ký tự'
  if (!selectedItems.value.length) errors.items = 'Vui lòng tích chọn ít nhất một sản phẩm'
  const vuot = selectedItems.value.find((i) => i.soLuong > i.soLuongTonKho)
  if (vuot) errors.items = `"${vuot.tenSanPham}" chỉ còn ${vuot.soLuongTonKho} sản phẩm`
  return Object.keys(errors).length === 0
}

const placeOrder = async () => {
  if (!validate()) { toast.error(Object.values(errors)[0]); return }
  if (shipping.loading || shipping.fee === null) { toast.error(shipping.error || 'Đang tính phí vận chuyển, vui lòng đợi'); return }
  const ok = await confirm({
    title: 'Xác nhận đặt hàng?',
    message: paymentMethod.value === 'VNPAY' ? 'Bạn sẽ được chuyển sang VNPay để thanh toán.' : 'Bạn thanh toán khi nhận hàng (COD).',
    details: [
      `Người nhận: ${form.ten.trim()} - ${form.soDienThoai.trim()}`,
      `Địa chỉ: ${fullAddress.value}`,
      `Sản phẩm: ${totalQty.value} (${selectedItems.value.length} loại)`,
      `Tiền hàng theo giá niêm yết: ${money(regularSubtotal.value)}`,
      ...(appliedProductSavings.value > 0 ? [`${appliedProductOfferLabel.value}: - ${money(appliedProductSavings.value)}`] : []),
      `Phí vận chuyển: ${money(shipping.fee)}`,
      ...(selectedProductVoucher.value && !useProductVoucher.value ? [`Voucher tiền hàng ${selectedProductVoucher.value.ma} chưa dùng vì đợt giảm có lợi hơn.`] : []),
      ...(selectedShippingVoucher.value ? [`Phiếu phí ship ${selectedShippingVoucher.value.ma}: - ${money(shippingDiscount.value)}`] : []),
      `Tổng thanh toán: ${money(total.value)}`
    ],
    confirmText: paymentMethod.value === 'VNPAY' ? 'Thanh toán VNPay' : 'Đặt hàng'
  })
  if (!ok) return

  const token = localStorage.getItem('token')
  if (isLoggedIn && !token) {
    toast.error('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại trước khi đặt hàng.')
    router.push({ path: '/auth', query: { redirect: '/cart' } })
    return
  }
  const checkoutAuth = token ? { headers: { Authorization: `Bearer ${token}` } } : {}

  busy.value = true
  const invoiceId = localStorage.getItem('currentInvoiceId')
  let remainderId = null
  try {
    // SỬA LỖI TẠI ĐÂY: Đường dẫn API tách giỏ hàng
    if (selectedItems.value.length < items.value.length) {
      const { data } = await axios.post(`${API}/ban-hang-client/gio-hang/${invoiceId}/tach`, { cartItemIds: selected.value })
      remainderId = data.hoaDonConLai
    }
    const body = {
      tenKhachHang: form.ten.trim().replace(/\s+/g, ' '),
      soDienThoai: form.soDienThoai.trim(),
      email: form.email.trim() || null,
      diaChi: fullAddress.value,
      phuongThucThanhToan: paymentMethod.value,
      ghiChu: form.ghiChu.trim() || '',
      productVoucherId: useProductVoucher.value ? selectedProductVoucher.value?.id ?? null : null,
      shippingVoucherId: selectedShippingVoucher.value?.id ?? null,
      voucherSelectionProvided: true
    }
    if (paymentMethod.value === 'VNPAY') {
      if (remainderId) localStorage.setItem('pendingRemainderInvoiceId', remainderId)
      const { data } = await axios.post(`${API}/client-payment/vnpay/create/${invoiceId}`, body, checkoutAuth)
      if (!data.paymentUrl) throw new Error('Không tạo được liên kết thanh toán VNPay')
      window.location.href = data.paymentUrl
      return
    }
    const { data: order } = await axios.post(`${API}/ban-hang-client/thanh-toan/${invoiceId}`, body, checkoutAuth)
    if (remainderId) localStorage.setItem('currentInvoiceId', remainderId)
    else cartService.clearCurrentInvoice()
    toast.success(`Đặt hàng thành công! Mã đơn ${order.maHoaDon || order.ma || ''}`)
    router.push(isLoggedIn
      ? { path: '/account/purchase-history' }
      : { path: '/orders', query: { orderCode: order.maHoaDon || order.ma, autoSearch: 'true' } })
  } catch (e) {
    // SỬA LỖI TẠI ĐÂY: Đường dẫn API gộp lại giỏ hàng nếu đặt hàng thất bại
    if (remainderId) {
      try { await axios.post(`${API}/ban-hang-client/gio-hang/${remainderId}/gop-vao/${invoiceId}`) } catch { /* bỏ qua */ }
      localStorage.removeItem('pendingRemainderInvoiceId')
    }
    const voucherRemoved = await reconcileVoucherAfterCheckoutFailure(e)
    if (!voucherRemoved) toast.error(errMsg(e, 'Đặt hàng chưa thành công'))
    await loadCart()
  } finally {
    busy.value = false
  }
}

onMounted(async () => {
  const q = router.currentRoute.value.query
  if (q.payment === 'vnpay' && q.status && q.status !== 'success') {
    toast.error('Thanh toán VNPay chưa thành công. Sản phẩm vẫn được giữ trong giỏ hàng, bạn có thể thử lại.')
    await new Promise((r) => setTimeout(r, 400))
  }
  await Promise.all([loadCart(), loadProfile(), loadProvinces()])
})
</script>

<template>
  <div class="cx-page cx-cart-page">
    <div v-if="loading" class="cx-panel cx-empty">Đang tải giỏ hàng...</div>
    <div v-else-if="!items.length" class="cx-panel cx-empty">
      <h1 class="cx-empty-title">Giỏ hàng đang trống</h1>
      <p>Chọn một vài món đồ thể thao để bắt đầu đơn hàng của bạn.</p>
      <router-link to="/products" class="cx-btn primary">Xem sản phẩm</router-link>
    </div>

    <div v-else class="cx-checkout-layout">
      <div class="cx-checkout-main">
        <section class="cx-panel cx-step-card" aria-labelledby="cart-products-title">
          <header class="cx-step-head">
            <span class="cx-step-number">1</span>
            <div class="cx-step-heading">
              <h2 id="cart-products-title">Sản phẩm trong giỏ</h2>
              <p>{{ selectedItems.length }} / {{ items.length }} sản phẩm được chọn</p>
            </div>
            <label class="cx-select-all"><input type="checkbox" :checked="allChecked" @change="toggleAll($event.target.checked)" /> Chọn tất cả</label>
          </header>

          <div class="cx-cart-items">
            <article v-for="it in items" :key="it.id" class="cx-cart-item" :class="{ 'is-unselected': !selected.includes(it.id) }">
              <input class="cx-cart-item__check" type="checkbox" :value="it.id" v-model="selected" :aria-label="`Chọn ${it.tenSanPham}`" />
              <img :src="imageUrl(it.urlAnhSanPham)" class="cx-cart-item__image" :alt="it.tenSanPham" @error="onCartImageError" />
              <div class="cx-cart-item__details">
                <strong class="cx-cart-item__name">{{ it.tenSanPham }}</strong>
                <span class="cx-cart-item__variant">{{ it.tenMauSac }} <i></i> Size {{ it.tenKichCo }}</span>
                <span class="cx-cart-item__sku">Mã {{ it.maSanPham }}</span>
                <span v-if="it.soLuong > it.soLuongTonKho" class="cx-error">Chỉ còn {{ it.soLuongTonKho }} sản phẩm</span>
                <strong class="cx-cart-item__mobile-price">{{ money(displayUnitPrice(it)) }}</strong>
                <small v-if="displayCampaignPrice(it)" class="cx-cart-item__price-note">{{ it.tenDotGiamGia || 'Giá ưu đãi theo đợt' }}</small>
                <small v-else-if="selected.includes(it.id) && useProductVoucher" class="cx-cart-item__price-note">Voucher tiền hàng áp dụng ở tổng đơn</small>
              </div>
              <div class="cx-cart-item__unit">
                <small>Đơn giá</small>
                <strong>{{ money(displayUnitPrice(it)) }}</strong>
                <del v-if="displayCampaignPrice(it)">{{ money(it.giaBanGoc) }}</del>
                <small v-if="displayCampaignPrice(it)" class="cx-cart-item__price-note">{{ it.tenDotGiamGia || 'Giá ưu đãi theo đợt' }}</small>
                <small v-else-if="selected.includes(it.id) && useProductVoucher" class="cx-cart-item__price-note">Voucher áp dụng ở tổng đơn</small>
              </div>
              <div class="cx-cart-item__quantity">
                <small>Số lượng</small>
                <div class="cx-quantity-control">
                  <button type="button" :aria-label="`Giảm số lượng ${it.tenSanPham}`" :disabled="it.soLuong <= 1 || busy" @click="changeQty(it, it.soLuong - 1)">−</button>
                  <input :value="it.soLuong" type="number" min="1" :max="it.soLuongTonKho" :aria-label="`Số lượng ${it.tenSanPham}`" @change="changeQty(it, Number($event.target.value), $event)" />
                  <button type="button" :aria-label="`Tăng số lượng ${it.tenSanPham}`" :disabled="it.soLuong >= it.soLuongTonKho || busy" @click="changeQty(it, it.soLuong + 1)">+</button>
                </div>
              </div>
              <div class="cx-cart-item__total"><small>Thành tiền</small><strong>{{ money(displayUnitPrice(it) * it.soLuong) }}</strong></div>
              <button class="cx-cart-item__remove" type="button" title="Xóa khỏi giỏ" :aria-label="`Xóa ${it.tenSanPham} khỏi giỏ`" :disabled="busy" @click="removeItem(it)">
                <iconify-icon icon="solar:trash-bin-minimalistic-linear"></iconify-icon>
              </button>
            </article>
          </div>
          <p v-if="errors.items" class="cx-error cx-cart-error">{{ errors.items }}</p>
          <router-link to="/products" class="cx-continue-link">‹ <span>Tiếp tục mua sắm</span></router-link>
        </section>

        <section class="cx-panel cx-step-card" aria-labelledby="cart-vouchers-title">
          <header class="cx-step-head">
            <span class="cx-step-number">2</span>
            <div class="cx-step-heading">
              <h2 id="cart-vouchers-title">Phiếu giảm giá</h2>
              <p>Chọn riêng ưu đãi tiền hàng và ưu đãi phí vận chuyển</p>
            </div>
          </header>

          <form class="cx-voucher-code" @submit.prevent="applyVoucherCode">
            <input v-model="voucherCode" class="cx-input" placeholder="Nhập mã giảm giá" aria-label="Nhập mã giảm giá" />
            <button class="cx-btn primary" type="submit">Áp dụng</button>
          </form>
          <p v-if="voucherCodeMessage" class="cx-voucher-message" role="status">{{ voucherCodeMessage }}</p>
          <p v-if="vouchersError" class="cx-error">{{ vouchersError }}</p>

          <div class="cx-voucher-scopes">
            <div class="cx-voucher-scope">
              <div class="cx-voucher-scope__head"><strong>Voucher tiền hàng</strong><span>Tối đa 1 mã</span></div>
              <button type="button" class="cx-voucher-option cx-voucher-clear" :class="{ 'is-selected': productVoucherId == null }" @click="productVoucherId = null; manualProductVoucher = true">
                <span><strong>Không dùng voucher tiền hàng</strong><small>Giữ nguyên giá trị sản phẩm</small></span><span class="cx-voucher-radio"></span>
              </button>
              <button v-for="v in productVouchers" :key="v.id" type="button" class="cx-voucher-option" :class="{ 'is-selected': productVoucherId === v.id, 'is-unavailable': !v.hopLe }" :disabled="!v.hopLe" @click="productVoucherId = v.id; manualProductVoucher = true">
                <span class="cx-voucher-ticket">{{ v.soTienGiam ? `−${money(v.soTienGiam)}` : 'ƯU ĐÃI' }}</span>
                <span class="cx-voucher-copy"><strong>{{ v.ma }}</strong><small>{{ v.moTa || v.tenPhieuGiamGia || v.tenPhieu || (v.hopLe ? 'Áp dụng cho tiền hàng' : v.lyDo) }}</small><small v-if="!v.hopLe" class="cx-voucher-reason">{{ v.lyDo }}</small></span>
                <span class="cx-voucher-radio"></span>
              </button>
              <p v-if="!productVouchers.length" class="cx-voucher-empty">Chưa có voucher tiền hàng phù hợp.</p>
            </div>

            <div class="cx-voucher-scope">
              <div class="cx-voucher-scope__head"><strong>Voucher phí vận chuyển</strong><span>Tối đa 1 mã</span></div>
              <button type="button" class="cx-voucher-option cx-voucher-clear" :class="{ 'is-selected': shippingVoucherId == null }" @click="shippingVoucherId = null; manualShippingVoucher = true">
                <span><strong>Không dùng voucher phí vận chuyển</strong><small>Áp dụng phí ship theo địa chỉ</small></span><span class="cx-voucher-radio"></span>
              </button>
              <button v-for="v in shippingVouchers" :key="v.id" type="button" class="cx-voucher-option" :class="{ 'is-selected': shippingVoucherId === v.id, 'is-unavailable': !v.hopLe }" :disabled="!v.hopLe" @click="shippingVoucherId = v.id; manualShippingVoucher = true">
                <span class="cx-voucher-ticket">{{ v.soTienGiam ? `−${money(v.soTienGiam)}` : 'FREESHIP' }}</span>
                <span class="cx-voucher-copy"><strong>{{ v.ma }}</strong><small>{{ v.moTa || v.tenPhieuGiamGia || v.tenPhieu || (v.hopLe ? 'Áp dụng cho phí vận chuyển' : v.lyDo) }}</small><small v-if="!v.hopLe" class="cx-voucher-reason">{{ v.lyDo }}</small></span>
                <span class="cx-voucher-radio"></span>
              </button>
              <p v-if="!shippingVouchers.length" class="cx-voucher-empty">Chưa có voucher phí vận chuyển phù hợp.</p>
            </div>
          </div>
          <p class="cx-voucher-note">Mỗi phạm vi chỉ dùng một mã. Voucher tiền hàng không cộng dồn với đợt giảm: hệ thống chọn mức lợi nhất; voucher vận chuyển được tính riêng khi thanh toán.</p>
        </section>

        <section class="cx-panel cx-step-card" aria-labelledby="cart-address-title">
          <header class="cx-step-head">
            <span class="cx-step-number">3</span>
            <div class="cx-step-heading"><h2 id="cart-address-title">Địa chỉ giao hàng</h2><p>Thông tin người nhận cho đơn hàng này</p></div>
            <button v-if="addresses.length" type="button" class="cx-text-action" @click="addressMode = addressMode === 'new' ? 'saved' : 'new'">
              {{ addressMode === 'new' ? 'Chọn địa chỉ đã lưu' : '+ Nhập địa chỉ khác' }}
            </button>
          </header>

          <div class="cx-row cx-recipient-row">
            <div class="cx-field">
              <label>Họ tên người nhận <span class="req">*</span></label>
              <input v-model="form.ten" class="cx-input" :class="{ invalid: errors.ten }" maxlength="100" autocomplete="name" />
              <span v-if="errors.ten" class="cx-error">{{ errors.ten }}</span>
            </div>
            <div class="cx-field">
              <label>Số điện thoại <span class="req">*</span></label>
              <input v-model="form.soDienThoai" class="cx-input" :class="{ invalid: errors.soDienThoai }" maxlength="10" autocomplete="tel" />
              <span v-if="errors.soDienThoai" class="cx-error">{{ errors.soDienThoai }}</span>
            </div>
          </div>
          <div class="cx-field cx-recipient-email">
            <label>Email <span v-if="!isLoggedIn" class="req">*</span></label>
            <input v-model="form.email" class="cx-input" :class="{ invalid: errors.email }" maxlength="100" autocomplete="email" placeholder="Nhận thông tin đơn hàng qua email" />
            <span v-if="errors.email" class="cx-error">{{ errors.email }}</span>
          </div>

          <div v-if="addressMode === 'saved' && addresses.length" class="cx-address-list">
            <label v-for="a in addresses" :key="a.id" class="cx-address-option" :class="{ 'is-selected': selectedAddressId === a.id }">
              <input type="radio" :value="a.id" v-model="selectedAddressId" />
              <span class="cx-address-copy">
                <span class="cx-address-top"><strong>{{ a.tenNguoiNhan || form.ten || 'Người nhận' }}</strong><span>{{ a.soDienThoai || form.soDienThoai }}</span><em>{{ a.loaiDiaChi || a.tenLoaiDiaChi || 'Địa chỉ đã lưu' }}</em><em v-if="a.macDinh">Mặc định</em></span>
                <span class="cx-address-line">{{ [a.diaChiCuThe, a.phuong, a.quan, a.thanhPho].filter(Boolean).join(', ') }}</span>
              </span>
            </label>
          </div>
          <div v-else class="cx-new-address">
            <div class="cx-row">
              <div class="cx-field">
                <label>Tỉnh / Thành phố <span class="req">*</span></label>
                <select v-model="newAddr.tinh" class="cx-select">
                  <option value="">Chọn tỉnh / thành phố</option>
                  <option v-for="p in provinces" :key="p.code" :value="p.name">{{ p.name }}</option>
                </select>
              </div>
              <div class="cx-field">
                <label>Phường / Xã <span class="req">*</span></label>
                <select v-model="newAddr.phuong" class="cx-select" :disabled="!newAddr.tinh">
                  <option value="">Chọn phường / xã</option>
                  <option v-for="w in wards" :key="w.code" :value="w.name">{{ w.name }}</option>
                </select>
              </div>
            </div>
            <div class="cx-field">
              <label>Địa chỉ chi tiết <span class="req">*</span></label>
              <input v-model="newAddr.chiTiet" class="cx-input" :class="{ invalid: errors.diaChi }" maxlength="200" autocomplete="street-address" placeholder="Số nhà, tên đường" />
            </div>
            <span v-if="errors.diaChi" class="cx-error">{{ errors.diaChi }}</span>
          </div>
          <div v-if="addressMode === 'saved' && addresses.length && errors.diaChi" class="cx-error">{{ errors.diaChi }}</div>
          <div class="cx-field cx-note-field">
            <label>Ghi chú cho đơn hàng</label>
            <textarea v-model="form.ghiChu" class="cx-textarea" rows="2" maxlength="255" placeholder="Ví dụ: giao giờ hành chính"></textarea>
          </div>
        </section>

        <section class="cx-panel cx-step-card" aria-labelledby="cart-payment-title">
          <header class="cx-step-head">
            <span class="cx-step-number">4</span>
            <div class="cx-step-heading"><h2 id="cart-payment-title">Phương thức thanh toán</h2><p>Chọn cách thanh toán phù hợp</p></div>
          </header>
          <div class="cx-payment-options">
            <button type="button" class="cx-payment-option" :class="{ 'is-selected': paymentMethod === 'COD' }" @click="paymentMethod = 'COD'">
              <span class="cx-payment-icon"><iconify-icon icon="solar:wallet-money-linear"></iconify-icon></span>
              <span><strong>Thanh toán khi nhận hàng (COD)</strong><small>Kiểm tra hàng rồi thanh toán cho shipper</small></span>
            </button>
            <button type="button" class="cx-payment-option" :class="{ 'is-selected': paymentMethod === 'VNPAY' }" @click="paymentMethod = 'VNPAY'">
              <span class="cx-payment-icon"><iconify-icon icon="solar:card-linear"></iconify-icon></span>
              <span><strong>Ví / Thẻ qua VNPay</strong><small>Quét QR hoặc thanh toán bằng thẻ</small></span>
            </button>
          </div>
          <p class="cx-voucher-note">Giá đợt giảm đã được tính trực tiếp vào tiền hàng. Nếu voucher tiền hàng giảm nhiều hơn, voucher sẽ được trừ khi chốt đơn; voucher phí vận chuyển được áp dụng riêng. Tổng cuối cùng sẽ được máy chủ kiểm tra lại trước khi đặt hàng.</p>
        </section>
      </div>

      <aside class="cx-order-summary">
        <div class="cx-panel cx-summary-card">
          <h2>Tóm tắt đơn hàng</h2>
          <p class="cx-summary-recipient"><strong>{{ form.ten || 'Chưa có tên người nhận' }}</strong><span>{{ form.soDienThoai || 'Chưa có SĐT' }}</span></p>
          <p class="cx-summary-address">{{ fullAddress || 'Chọn hoặc nhập địa chỉ giao hàng' }}</p>
          <div class="cx-summary-lines">
            <div><span>Tạm tính theo giá niêm yết ({{ totalQty }} sản phẩm)</span><strong>{{ money(regularSubtotal) }}</strong></div>
            <div v-if="campaignSavings > 0"><span>Đợt giảm giá{{ campaignNames.length ? ` · ${campaignNames.join(', ')}` : '' }}</span><strong :class="{ 'cx-summary-discount': appliedCampaignDiscount > 0 }">{{ appliedCampaignDiscount ? `−${money(appliedCampaignDiscount)}` : 'Không áp dụng — voucher tốt hơn' }}</strong></div>
            <div><span>Phí vận chuyển</span><strong v-if="shipping.loading" class="cx-summary-muted">Đang tính...</strong><strong v-else-if="shipping.error" class="cx-error">Chưa tính được</strong><strong v-else-if="shipping.fee !== null">{{ money(shipping.fee) }}</strong><strong v-else class="cx-summary-muted">Chọn địa chỉ</strong></div>
            <div><span>Voucher tiền hàng</span><strong :class="{ 'cx-summary-discount': productDiscount > 0 }">{{ productDiscount ? `−${money(productDiscount)}` : (selectedProductVoucher && campaignSavings > 0 ? 'Không dùng — đợt giảm tốt hơn' : '—') }}</strong></div>
            <div><span>Voucher phí vận chuyển</span><strong :class="{ 'cx-summary-discount': shippingDiscount > 0 }">{{ shippingDiscount ? `−${money(shippingDiscount)}` : '—' }}</strong></div>
          </div>
          <div class="cx-summary-total"><strong>Tổng thanh toán</strong><strong>{{ money(total) }}</strong></div>
          <p class="cx-summary-vat">Đã bao gồm VAT (nếu có)</p>
          <p v-if="shipping.error" class="cx-error cx-summary-error">{{ shipping.error }}</p>
          <p v-if="shipping.source" class="cx-summary-source">Phí vận chuyển: {{ shipping.source }}</p>
          <button class="cx-btn primary block cx-place-order" :disabled="busy || !selectedItems.length" @click="placeOrder">
            {{ paymentMethod === 'VNPAY' ? 'Thanh toán qua VNPay' : 'Đặt hàng · Thanh toán khi nhận' }}
          </button>
          <p class="cx-summary-assurance"><iconify-icon icon="solar:shield-check-linear"></iconify-icon> Thanh toán an toàn · Đổi trả trong 7 ngày</p>
        </div>
      </aside>
    </div>
  </div>
</template>
