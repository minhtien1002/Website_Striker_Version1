<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router' // Bổ sung useRouter
import { customerAPI } from '@/api/customerAPI'
import authService from '@/services/authService.js'
import { useModalBehavior } from '@/composables/useModalBehavior.js'

const route = useRoute()
const router = useRouter() // Khởi tạo router để chuyển trang

const loading = ref(false)
const error = ref('')
const orders = ref([])
const selectedStatus = ref(null)
const searchCode = ref('')

// --- BIẾN CHO CHỨC NĂNG MUA LẠI ---
const isLoadingMuaLai = ref(null) // Lưu ID đơn hàng đang xử lý để hiện loading trên nút
const toastMessage = ref({ text: '', type: '' }) // Quản lý thông báo (Toast)
const returnDialogOrder = ref(null)
useModalBehavior(computed(() => Boolean(returnDialogOrder.value)), () => { returnDialogOrder.value = null })
const returnOptions = ref(null)
const returnRequests = ref([])
const returnDrafts = ref({})
const returnType = ref('TRA_HANG')
const returnReason = ref('')
const returnRefundMethod = ref('CHUYEN_KHOAN')
const returnProofFiles = ref([])
const supplementDrafts = ref({})
const returnLoading = ref(false)
const returnBusy = ref(false)
const returnError = ref('')

const isAuthenticated = computed(() => authService.isAuthenticated())
const returnableLines = computed(() => returnOptions.value?.sanPham || [])
const selectedReturnCount = computed(() => Object.values(returnDrafts.value).filter(line => line?.selected).length)

const returnLineDraft = (id) => {
  if (!returnDrafts.value[id]) returnDrafts.value[id] = { selected: false, soLuong: 1, ctspMoiId: '' }
  return returnDrafts.value[id]
}

const supplementDraft = (id) => {
  if (!supplementDrafts.value[id]) supplementDrafts.value[id] = { ghiChu: '', files: [] }
  return supplementDrafts.value[id]
}

const onSupplementProofChange = (ticket, event) => {
  const files = Array.from(event.target.files || [])
  const remaining = Math.max(0, 5 - (ticket.anhMinhChung?.length || 0))
  if (files.length > remaining || files.some(file => file.size > 5 * 1024 * 1024 || !['image/png', 'image/jpeg'].includes(file.type))) {
    returnError.value = `Phiếu còn nhận tối đa ${remaining} ảnh PNG/JPEG, mỗi ảnh không quá 5 MB.`
    event.target.value = ''
    supplementDraft(ticket.id).files = []
    return
  }
  returnError.value = ''
  supplementDraft(ticket.id).files = files
}

const submitReturnSupplement = async (ticket) => {
  const draft = supplementDraft(ticket.id)
  if (draft.ghiChu.trim().length < 5 && draft.files.length === 0) {
    returnError.value = 'Hãy nhập ít nhất 5 ký tự hoặc chọn ảnh bổ sung.'
    return
  }
  returnBusy.value = true
  returnError.value = ''
  try {
    const anhMinhChung = draft.files.length ? await customerAPI.uploadReturnProof(draft.files) : []
    await customerAPI.supplementPartialReturnRequest(returnDialogOrder.value.ma, ticket.id, {
      ghiChu: draft.ghiChu.trim(), anhMinhChung
    })
    returnRequests.value = await customerAPI.getReturnRequests(returnDialogOrder.value.ma)
    returnOptions.value = await customerAPI.getReturnOptions(returnDialogOrder.value.ma)
    delete supplementDrafts.value[ticket.id]
    showToast('Đã bổ sung thông tin; yêu cầu được gửi lại cửa hàng kiểm tra.', 'success')
  } catch (submitError) {
    returnError.value = submitError.response?.data?.message || submitError.message || 'Không gửi được thông tin bổ sung.'
  } finally { returnBusy.value = false }
}

const openReturnDialog = async (order) => {
  returnDialogOrder.value = order
  returnOptions.value = null
  returnRequests.value = []
  returnDrafts.value = {}
  returnType.value = 'TRA_HANG'
  returnReason.value = ''
  returnRefundMethod.value = 'CHUYEN_KHOAN'
  returnProofFiles.value = []
  supplementDrafts.value = {}
  returnError.value = ''
  returnLoading.value = true
  try {
    const [options, requests] = await Promise.all([
      customerAPI.getReturnOptions(order.ma), customerAPI.getReturnRequests(order.ma)
    ])
    returnOptions.value = options
    returnRequests.value = Array.isArray(requests) ? requests : []
  } catch (loadError) {
    returnError.value = loadError.response?.data?.message || loadError.message || 'Không tải được điều kiện đổi/trả.'
  } finally { returnLoading.value = false }
}

const onReturnProofChange = (event) => {
  const files = Array.from(event.target.files || [])
  if (files.length > 5 || files.some(file => file.size > 5 * 1024 * 1024 || !['image/png', 'image/jpeg'].includes(file.type))) {
    returnError.value = 'Chọn tối đa 5 ảnh PNG/JPEG, mỗi ảnh không quá 5 MB.'
    event.target.value = ''
    returnProofFiles.value = []
    return
  }
  returnError.value = ''
  returnProofFiles.value = files
}

const submitReturnRequest = async () => {
  if (!returnOptions.value?.duDieuKien) return
  if (selectedReturnCount.value < 1) returnError.value = 'Chọn ít nhất một sản phẩm.'
  else if (returnReason.value.trim().length < 5) returnError.value = 'Lý do cần ít nhất 5 ký tự.'
  else {
    const chiTiet = Object.entries(returnDrafts.value).filter(([, line]) => line?.selected).map(([id, line]) => ({
      hoaDonChiTietId: Number(id), soLuong: Number(line.soLuong),
      ctspMoiId: returnType.value === 'DOI_HANG' ? Number(line.ctspMoiId) || null : null
    }))
    if (chiTiet.some(line => !line.soLuong || (returnType.value === 'DOI_HANG' && !line.ctspMoiId))) {
      returnError.value = 'Kiểm tra số lượng và chọn biến thể mới cho từng sản phẩm đổi.'
      return
    }
    returnBusy.value = true
    returnError.value = ''
    try {
      const anhMinhChung = returnProofFiles.value.length ? await customerAPI.uploadReturnProof(returnProofFiles.value) : []
      await customerAPI.createPartialReturnRequest(returnDialogOrder.value.ma, {
        loaiYeuCau: returnType.value, lyDo: returnReason.value.trim(),
        phuongThucHoanYeuCau: returnRefundMethod.value, chiTiet, anhMinhChung
      })
      returnRequests.value = await customerAPI.getReturnRequests(returnDialogOrder.value.ma)
      returnOptions.value = await customerAPI.getReturnOptions(returnDialogOrder.value.ma)
      returnDrafts.value = {}
      returnReason.value = ''
      returnProofFiles.value = []
      showToast('Đã gửi yêu cầu đổi/trả. Bạn có thể theo dõi tiến độ bên dưới.', 'success')
    } catch (submitError) {
      returnError.value = submitError.response?.data?.message || submitError.message || 'Không gửi được yêu cầu đổi/trả.'
    } finally { returnBusy.value = false }
  }
}

const cancelReturnRequest = async (ticket) => {
  returnBusy.value = true
  try {
    await customerAPI.cancelPartialReturnRequest(ticket.id)
    returnRequests.value = await customerAPI.getReturnRequests(returnDialogOrder.value.ma)
    returnOptions.value = await customerAPI.getReturnOptions(returnDialogOrder.value.ma)
    showToast('Đã hủy yêu cầu đang chờ duyệt.', 'success')
  } catch (cancelError) {
    returnError.value = cancelError.response?.data?.message || cancelError.message || 'Không thể hủy yêu cầu.'
  } finally { returnBusy.value = false }
}

const returnStatusLabel = (status) => ({ CHO_DUYET: 'Chờ duyệt', CAN_BO_SUNG: 'Cần bổ sung', DA_DUYET: 'Đã duyệt', HOAN_TAT: 'Hoàn tất', TU_CHOI: 'Từ chối', DA_HUY: 'Đã hủy' }[status] || status)
const returnActionLabel = (action) => ({
  TAO_YEU_CAU: 'Tạo yêu cầu', KIEM_TRA_HANG: 'Kiểm tra hàng', DUYET_YEU_CAU: 'Đã duyệt',
  YEU_CAU_BO_SUNG: 'Cửa hàng yêu cầu bổ sung', KHACH_BO_SUNG: 'Bạn đã gửi bổ sung', TU_CHOI_YEU_CAU: 'Từ chối yêu cầu',
  KHACH_HUY_YEU_CAU: 'Đã hủy yêu cầu', CAP_NHAT_BAN_GIAO: 'Hướng dẫn bàn giao',
  GHI_NHAN_QUYET_TOAN: 'Ghi nhận quyết toán', HOAN_TAT_YEU_CAU: 'Hoàn tất',
  'TRẠNG THÁI KHI TRIỂN KHAI NHẬT KÝ': 'Trạng thái ban đầu'
}[action] || String(action || '').replaceAll('_', ' '))

// Trạng thái đơn khớp với backend (HoaDonStatus).
const orderStatuses = [
  { id: null, name: 'Tất cả' },
  { id: 1, name: 'Chờ xác nhận' },
  { id: 2, name: 'Đã xác nhận' },
  { id: 3, name: 'Chờ vận chuyển' },
  { id: 4, name: 'Đang vận chuyển' },
  { id: 5, name: 'Đã hoàn thành' },
  { id: 6, name: 'Đã hủy' },
  { id: 9, name: 'Giao thất bại' }
]

const STATUS_TONE = {
  0: 'wait',
  1: 'wait',
  2: 'work',
  3: 'work',
  4: 'ship',
  5: 'done',
  6: 'stop',
  7: 'work',
  8: 'stop',
  9: 'stop',
  10: 'stop'
}

// Ảnh dự phòng khi ảnh áo bị lỗi
const FALLBACK_IMAGE =
  'data:image/svg+xml;charset=UTF-8,' +
  encodeURIComponent(`
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
      <rect width="120" height="120" fill="#eef1f5"/>
      <path d="M45 32 L34 38 L38 51 L44 49 L44 88 L76 88 L76 49 L82 51 L86 38 L75 32 L66 36 A10 7 0 0 1 54 36 Z"
            fill="none" stroke="#a8372a" stroke-width="3" stroke-linejoin="round"/>
    </svg>
  `)

const onImageError = (event) => {
  if (event.target.dataset.fallbackApplied) return
  event.target.dataset.fallbackApplied = 'true'
  event.target.src = FALLBACK_IMAGE
}

const formatCurrency = (amount) => {
  return new Intl.NumberFormat('vi-VN', {
    style: 'currency',
    currency: 'VND'
  }).format(amount || 0)
}

const formatDate = (dateString) => {
  if (!dateString) return 'N/A'
  try {
    return new Date(dateString).toLocaleDateString('vi-VN')
  } catch (err) {
    return 'N/A'
  }
}

const getStatusText = (statusId) => {
  const status = orderStatuses.find(s => s.id === statusId)
  if (status) return status.name
  if (statusId === 0) return 'Hóa đơn chờ'
  if (statusId === 7) return 'Đang xử lý'
  if (statusId === 8 || statusId === 10) return 'Đã kết thúc'
  return 'Không xác định'
}

const getStatusClass = (statusId) => `st-status--${STATUS_TONE[statusId] || 'wait'}`

const countByStatus = (statusId) => {
  if (statusId === null) return orders.value.length
  return orders.value.filter(order => order.trangThai === statusId).length
}

const filteredOrders = computed(() => {
  let list = [...orders.value]

  if (selectedStatus.value !== null) {
    list = list.filter(order => order.trangThai === selectedStatus.value)
  }

  const keyword = searchCode.value.trim().toLowerCase()
  if (keyword) {
    list = list.filter(order => (order.ma || '').toLowerCase().includes(keyword))
  }

  return list
})

const filterByStatus = (statusId) => {
  selectedStatus.value = statusId
}

const clearFilters = () => {
  selectedStatus.value = null
  searchCode.value = ''
}

const loadOrders = async () => {
  if (!isAuthenticated.value) {
    orders.value = []
    return
  }

  try {
    loading.value = true
    error.value = ''

    const response = await customerAPI.getOrderHistory(0, 50)

    let list = []
    if (response?.data?.data?.content) {
      list = response.data.data.content
    } else if (response?.data?.content) {
      list = response.data.content
    } else if (Array.isArray(response?.data)) {
      list = response.data
    }

    orders.value = list
      .filter(order => order.trangThai !== 0)
      .sort((a, b) => {
        const dateA = new Date(a.ngayTao)
        const dateB = new Date(b.ngayTao)
        if (dateB.getTime() === dateA.getTime()) {
          return (b.id || 0) - (a.id || 0)
        }
        return dateB - dateA
      })
  } catch (err) {
    console.error('Error loading orders:', err)
    error.value = 'Không tải được danh sách đơn hàng. Bấm Tải lại để thử lại.'
    orders.value = []
  } finally {
    loading.value = false
  }
}

// --- HÀM XỬ LÝ MUA LẠI VÀ TOAST ---
const showToast = (text, type = 'success') => {
  toastMessage.value = { text, type }
  setTimeout(() => { toastMessage.value = { text: '', type: '' } }, 3000)
}

const handleMuaLai = async (orderId) => {
  try {
    isLoadingMuaLai.value = orderId
    
    // Gọi API từ customerAPI đã cấu hình
    await customerAPI.muaLaiDonHang(orderId)
    
    showToast('Đã thêm các sản phẩm vào giỏ hàng!', 'success')
    
    // Đợi 1 giây để người dùng đọc thông báo rồi chuyển sang trang giỏ hàng
    setTimeout(() => {
      router.push('/gio-hang') // Đảm bảo route này khớp với router của bạn
    }, 1000)
    
  } catch (err) {
    console.error('Lỗi mua lại đơn hàng:', err)
    const errorMsg = err.response?.data?.message || err.message || 'Có lỗi xảy ra khi mua lại đơn hàng!'
    showToast(errorMsg, 'error')
  } finally {
    isLoadingMuaLai.value = null
  }
}

onMounted(() => {
  const orderCode = route.query.orderCode
  if (orderCode) {
    searchCode.value = String(orderCode)
  }
  loadOrders()
})
</script>

<template>
  <div class="st-page">
    <!-- TOAST THÔNG BÁO -->
    <Transition name="fade">
      <div v-if="toastMessage.text" :class="['st-toast', `st-toast--${toastMessage.type}`]">
        {{ toastMessage.text }}
      </div>
    </Transition>

    <!-- Header -->
    <header class="st-head">
      <span class="st-head__jersey" aria-hidden="true">02</span>
      <div class="st-container st-head__inner">
        <div>
          <div class="st-eyebrow">
            <span class="st-eyebrow__bar"></span>
            <span>Tài khoản STRIKER</span>
          </div>
          <h1 class="st-display">ĐƠN HÀNG</h1>
          <p class="st-lead">Theo dõi trạng thái các đơn áo bạn đã đặt.</p>
        </div>

        <button @click="loadOrders" :disabled="loading" class="st-refresh">
          {{ loading ? 'Đang tải' : 'Tải lại' }}
        </button>
      </div>
    </header>

    <div class="st-container st-body">
      <!-- Chưa đăng nhập -->
      <div v-if="!isAuthenticated" class="st-empty">
        <p class="st-empty__title">Đăng nhập để xem đơn hàng</p>
        <p class="st-empty__hint">Danh sách đơn gắn với tài khoản của bạn. Đăng nhập để theo dõi trạng thái giao hàng.</p>
        <div class="st-empty__actions">
          <router-link to="/login" class="st-btn st-btn--primary">Đăng nhập</router-link>
          <router-link to="/products" class="st-btn">Xem áo thể thao</router-link>
        </div>
      </div>

      <template v-else>
        <!-- Thanh tìm và lọc -->
        <div class="st-toolbar">
          <div class="st-field">
            <svg class="st-field__icon" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
                d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"></path>
            </svg>
            <input v-model="searchCode" class="st-input" type="text" placeholder="Tìm theo mã đơn hàng..." />
          </div>

          <div class="st-tabs">
            <button v-for="status in orderStatuses" :key="String(status.id)" @click="filterByStatus(status.id)"
              :class="['st-tab', { 'is-active': selectedStatus === status.id }]">
              {{ status.name }}
              <span class="st-tab__count">{{ countByStatus(status.id) }}</span>
            </button>
          </div>
        </div>

        <!-- Lỗi -->
        <div v-if="error" class="st-alert" role="alert">{{ error }}</div>

        <!-- Đang tải -->
        <div v-if="loading" class="st-loading">
          <span class="st-spinner" aria-hidden="true"></span>
          <p>Đang tải đơn hàng...</p>
        </div>

        <!-- Chưa có đơn nào -->
        <div v-else-if="orders.length === 0" class="st-empty">
          <p class="st-empty__title">Chưa có đơn hàng nào</p>
          <p class="st-empty__hint">Đơn đầu tiên của bạn sẽ hiện ở đây.</p>
          <router-link to="/products" class="st-btn st-btn--primary">Xem áo thể thao</router-link>
        </div>

        <!-- Lọc không ra kết quả -->
        <div v-else-if="filteredOrders.length === 0" class="st-empty">
          <p class="st-empty__title">Không có đơn nào khớp</p>
          <p class="st-empty__hint">Thử bỏ bớt điều kiện lọc hoặc kiểm tra lại mã đơn.</p>
          <button @click="clearFilters" class="st-btn st-btn--primary">Xóa bộ lọc</button>
        </div>

        <!-- Danh sách đơn -->
        <div v-else class="st-orders">
          <article v-for="order in filteredOrders" :key="order.id" class="st-order">
            <div class="st-order__top">
              <div>
                <p class="st-order__code">{{ order.ma || `#${order.id}` }}</p>
                <p class="st-order__date">Đặt ngày {{ formatDate(order.ngayTao) }}</p>
              </div>
              <span :class="['st-status', getStatusClass(order.trangThai)]">
                {{ getStatusText(order.trangThai) }}
              </span>
            </div>

            <!-- Sản phẩm trong đơn -->
            <ul v-if="order.items && order.items.length" class="st-items">
              <li v-for="item in order.items" :key="item.id" class="st-item">
                <img :src="item.anhSanPham || FALLBACK_IMAGE" :alt="item.tenSanPham" @error="onImageError" />
                <div class="st-item__info">
                  <p class="st-item__name">{{ item.tenSanPham }}</p>
                  <p class="st-item__variant">
                    <span v-if="item.kichCo">Size {{ item.kichCo }}</span>
                    <span v-if="item.kichCo && item.mauSac"> · </span>
                    <span v-if="item.mauSac">{{ item.mauSac }}</span>
                  </p>
                  <p class="st-item__qty">Số lượng: {{ item.soLuong }}</p>
                </div>
                <p class="st-item__price">{{ formatCurrency(item.thanhTien || item.giaBan) }}</p>
              </li>
            </ul>

            <div class="st-order__foot">
              <p class="st-order__addr">{{ order.diaChiKhachHang }}</p>
              <p class="st-order__total">
                <span>Tổng cộng</span>
                <strong>{{ formatCurrency(order.tongTienSauGiam || order.tongTien) }}</strong>
              </p>
            </div>

            <!-- NÚT HÀNH ĐỘNG BỔ SUNG (MUA LẠI / HỖ TRỢ) -->
            <div class="st-order__actions">
              <button 
                @click="handleMuaLai(order.id)" 
                :disabled="isLoadingMuaLai === order.id" 
                class="st-btn st-btn--primary st-btn--action"
              >
                <svg v-if="isLoadingMuaLai !== order.id" width="16" height="16" fill="none" stroke="currentColor" viewBox="0 0 24 24" style="margin-right: 6px;">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 3h2l.4 2M7 13h10l4-8H5.4M7 13L5.4 5M7 13l-2.293 2.293c-.63.63-.184 1.707.707 1.707H17m0 0a2 2 0 100 4 2 2 0 000-4zm-8 2a2 2 0 11-4 0 2 2 0 014 0z"></path>
                </svg>
                {{ isLoadingMuaLai === order.id ? 'ĐANG XỬ LÝ...' : 'MUA LẠI' }}
              </button>
              <button v-if="order.trangThai === 5 && !['tai quay', 'tai_quay', 'pos'].includes(String(order.loaiDon || '').toLowerCase())" class="st-btn st-btn--action st-btn--return" type="button" @click="openReturnDialog(order)">
                YÊU CẦU ĐỔI / TRẢ
              </button>
              <button class="st-btn st-btn--action st-btn--support">
                <svg width="16" height="16" fill="none" stroke="currentColor" viewBox="0 0 24 24" style="margin-right: 6px;">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z"></path>
                </svg>
                HỖ TRỢ
              </button>
            </div>

          </article>
        </div>
      </template>
    </div>

    <Transition name="store-modal">
    <div v-if="returnDialogOrder" class="return-modal-backdrop" @click.self="returnDialogOrder = null">
      <section class="return-modal" role="dialog" aria-modal="true" :aria-label="`Đổi trả đơn ${returnDialogOrder.ma}`">
        <header class="return-modal__head"><div><span>ĐỔI / TRẢ TỪNG MÓN</span><h2>Đơn {{ returnDialogOrder.ma }}</h2></div><button type="button" aria-label="Đóng" @click="returnDialogOrder = null">×</button></header>
        <div v-if="returnLoading" class="return-modal__state">Đang kiểm tra điều kiện đổi/trả…</div>
        <p v-else-if="returnError && !returnOptions" class="return-modal__error">{{ returnError }}</p>
        <template v-else-if="returnOptions">
          <p v-if="!returnOptions.duDieuKien" class="return-modal__warning">{{ returnOptions.lyDoKhongDuDieuKien }}</p>
          <p class="return-modal__hint">Hạn đổi/trả: {{ returnOptions.hanDoiTra ? formatDate(returnOptions.hanDoiTra) : 'Không xác định' }}. Không áp dụng cho đồ bơi và phụ kiện; phí vận chuyển không được hoàn.</p>
          <div class="return-modal__lines">
            <article v-for="item in returnableLines" :key="item.hoaDonChiTietId" class="return-modal__line">
              <label><input v-model="returnLineDraft(item.hoaDonChiTietId).selected" type="checkbox" :disabled="!returnOptions.duDieuKien || item.loaiTru || item.soLuongConDuocTra < 1"/><span>{{ item.tenSanPham }}<small>{{ item.mauSac }} / {{ item.kichCo }} · Còn có thể đổi/trả {{ item.soLuongConDuocTra }} / {{ item.soLuongMua }}</small></span></label>
              <div v-if="returnLineDraft(item.hoaDonChiTietId).selected" class="return-modal__line-fields">
                <label>Số lượng<input v-model.number="returnLineDraft(item.hoaDonChiTietId).soLuong" type="number" min="1" :max="item.soLuongConDuocTra"/></label>
                <label v-if="returnType === 'DOI_HANG'">Màu / size đổi<select v-model="returnLineDraft(item.hoaDonChiTietId).ctspMoiId"><option value="">Chọn biến thể</option><option v-for="variant in item.cacBienTheDoi" :key="variant.id" :value="variant.id" :disabled="Number(variant.tonKho) < Number(returnLineDraft(item.hoaDonChiTietId).soLuong)">{{ variant.mauSac }} / {{ variant.kichCo }} · còn {{ variant.tonKho }}</option></select></label>
              </div>
              <small v-if="item.loaiTru" class="return-modal__excluded">Không áp dụng đổi/trả</small>
            </article>
          </div>
          <div class="return-modal__form">
            <label>Hình thức<select v-model="returnType"><option value="TRA_HANG">Trả hàng · hoàn tiền</option><option value="DOI_HANG">Đổi màu / size</option></select></label>
            <label>Lý do<textarea v-model="returnReason" rows="2" placeholder="Nêu rõ lý do đổi/trả"></textarea></label>
            <label>Phương thức mong muốn nhận tiền hoàn<select v-model="returnRefundMethod"><option value="CHUYEN_KHOAN">Chuyển khoản</option><option value="TIEN_MAT">Tiền mặt tại cửa hàng</option><option value="THE">Thẻ</option><option value="VNPAY">VNPay</option></select><small>Đây là lựa chọn ưu tiên; cửa hàng sẽ xác nhận phương thức thực tế khi xử lý.</small></label>
            <label>Ảnh minh chứng · bắt buộc, PNG/JPEG, tối đa 5 ảnh · 5 MB/ảnh<input type="file" accept="image/png,image/jpeg" multiple @change="onReturnProofChange"/></label>
            <span v-if="returnProofFiles.length" class="return-modal__hint">Đã chọn {{ returnProofFiles.length }} ảnh.</span>
            <p v-if="returnError" class="return-modal__error">{{ returnError }}</p>
            <button type="button" class="st-btn st-btn--primary" :disabled="returnBusy || !returnOptions.duDieuKien || returnProofFiles.length === 0" @click="submitReturnRequest">{{ returnBusy ? 'ĐANG GỬI…' : `GỬI YÊU CẦU (${selectedReturnCount} món)` }}</button>
          </div>
          <section class="return-progress">
            <h3>Tiến độ yêu cầu</h3>
            <p v-if="returnRequests.length === 0" class="return-modal__hint">Chưa có phiếu đổi/trả nào cho đơn này.</p>
            <article v-for="ticket in returnRequests" :key="ticket.id" class="return-progress__ticket">
              <div class="return-progress__summary">
                <strong>{{ ticket.ma }} · {{ returnStatusLabel(ticket.trangThai) }}</strong>
                <small>{{ ticket.loaiYeuCau === 'DOI_HANG' ? 'Đổi hàng' : 'Trả hàng' }} · {{ formatDate(ticket.ngayTao) }} · {{ ticket.chiTiet?.length || 0 }} dòng</small>
                <small v-if="ticket.phuongThucHoanYeuCau">Ưu tiên nhận hoàn: {{ { CHUYEN_KHOAN: 'Chuyển khoản', TIEN_MAT: 'Tiền mặt', THE: 'Thẻ', VNPAY: 'VNPay' }[ticket.phuongThucHoanYeuCau] || ticket.phuongThucHoanYeuCau }}</small>
                <p v-if="ticket.huongDanBanGiao" class="return-progress__handoff"><strong>Hướng dẫn bàn giao:</strong> {{ ticket.huongDanBanGiao }}</p>
                <ol v-if="ticket.lichSu?.length" class="return-progress__timeline">
                  <li v-for="event in ticket.lichSu" :key="event.id"><span>{{ formatDate(event.thoiGian, true) }}</span><div><strong>{{ returnActionLabel(event.hanhDong) }}</strong><small>{{ event.noiDungKhachHang }}</small></div></li>
                </ol>
              </div>
              <div class="return-progress__actions">
                <button v-if="['CHO_DUYET', 'CAN_BO_SUNG'].includes(ticket.trangThai)" type="button" :disabled="returnBusy" @click="cancelReturnRequest(ticket)">Hủy yêu cầu</button>
                <section v-if="ticket.trangThai === 'CAN_BO_SUNG'" class="return-progress__supplement">
                  <strong>Cửa hàng cần bạn bổ sung thông tin</strong>
                  <textarea v-model="supplementDraft(ticket.id).ghiChu" rows="2" placeholder="Bổ sung mô tả (không bắt buộc nếu có ảnh)"></textarea>
                  <label>Ảnh bổ sung (còn tối đa {{ Math.max(0, 5 - (ticket.anhMinhChung?.length || 0)) }} ảnh)<input type="file" accept="image/png,image/jpeg" multiple :disabled="ticket.anhMinhChung?.length >= 5" @change="onSupplementProofChange(ticket, $event)"/></label>
                  <small v-if="supplementDraft(ticket.id).files.length">Đã chọn {{ supplementDraft(ticket.id).files.length }} ảnh.</small>
                  <button type="button" :disabled="returnBusy" @click="submitReturnSupplement(ticket)">Gửi bổ sung để cửa hàng kiểm tra</button>
                </section>
              </div>
            </article>
          </section>
        </template>
      </section>
    </div>
    </Transition>
  </div>
</template>

<style scoped>
.st-page {
  --ink: #1c1917;
  --strike: #a8372a;
  --cobalt: #a8372a;
  --chalk: #ffffff;
  --mist: #f5f5f4;
  --line: #e7e5e4;
  --steel: #78716c;
  --slate: #57534e;
  --done: #0f7a3d;
  --work: #b45309;
  --ship: #1b3bff;
  min-height: 100vh;
  background: var(--mist);
  position: relative; /* Cần thiết cho Toast absolute */
}

.st-container {
  width: 100%;
  max-width: 1100px;
  margin: 0 auto;
  padding: 0 1.25rem;
}

/* ===== Toast Thông Báo ===== */
.st-toast {
  position: fixed;
  top: 20px;
  right: 20px;
  padding: 12px 20px;
  border-radius: 4px;
  color: #fff;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 600;
  font-size: 0.95rem;
  z-index: 9999;
  box-shadow: 0 4px 12px rgba(0,0,0,0.15);
}
.st-toast--success { background-color: #0f7a3d; }
.st-toast--error { background-color: #a8372a; }

/* Hiệu ứng Toast */
.fade-enter-active, .fade-leave-active { transition: opacity 0.3s ease, transform 0.3s ease; }
.fade-enter-from, .fade-leave-to { opacity: 0; transform: translateY(-10px); }

/* ===== Header ===== */
.st-head {
  position: relative;
  overflow: hidden;
  background: var(--ink);
  background-image: repeating-linear-gradient(115deg, rgba(255, 255, 255, 0.022) 0 2px, transparent 2px 74px);
  padding: 3rem 0 2.5rem;
}

.st-head__jersey {
  position: absolute;
  top: 50%;
  right: 3rem;
  transform: translateY(-50%);
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: clamp(7rem, 16vw, 13rem);
  line-height: 0.8;
  color: transparent;
  -webkit-text-stroke: 2px rgba(255, 255, 255, 0.08);
  pointer-events: none;
  user-select: none;
}

.st-head__inner {
  position: relative;
  z-index: 1;
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 1.25rem;
}

.st-eyebrow {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 0.8rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.85rem;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: var(--strike);
}

.st-eyebrow__bar {
  width: 2.5rem;
  height: 3px;
  background: var(--strike);
}

.st-display {
  font-family: 'Playfair Display', Georgia, serif;
  font-weight: 600;
  font-size: clamp(2.25rem, 5vw, 3.5rem);
  line-height: 1.05;
  text-transform: uppercase;
  color: var(--chalk);
  margin: 0 0 0.6rem;
}

.st-lead {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 1rem;
  color: var(--steel);
  margin: 0;
}

.st-refresh {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.9rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--chalk);
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.25);
  border-radius: 2px;
  padding: 0.6rem 1.2rem;
  cursor: pointer;
  transition: all 0.2s ease;
}

.st-refresh:hover:not(:disabled) {
  background: var(--strike);
  border-color: var(--strike);
}

.st-refresh:disabled { opacity: 0.5; cursor: not-allowed; }

/* ===== Body ===== */
.st-body { padding: 2rem 1.25rem 4rem; }

/* Thanh công cụ */
.st-toolbar { margin-bottom: 1.75rem; }

.st-field {
  position: relative;
  display: flex;
  align-items: center;
  max-width: 22rem;
  margin-bottom: 1rem;
}

.st-field__icon {
  position: absolute;
  left: 0.8rem;
  width: 1.05rem;
  height: 1.05rem;
  color: var(--steel);
  pointer-events: none;
}

.st-input {
  width: 100%;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.92rem;
  color: var(--ink);
  background: var(--chalk);
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 0.7rem 0.8rem 0.7rem 2.5rem;
}

.st-input:focus {
  outline: none;
  border-color: var(--strike);
}

.st-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
}

.st-tab {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.88rem;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--slate);
  background: var(--chalk);
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 0.5rem 0.8rem;
  cursor: pointer;
  transition: all 0.2s ease;
}

.st-tab:hover { border-color: var(--ink); color: var(--ink); }

.st-tab.is-active {
  background: var(--ink);
  border-color: var(--ink);
  color: var(--chalk);
}

.st-tab__count {
  font-size: 0.78rem;
  color: var(--steel);
}

.st-tab.is-active .st-tab__count { color: var(--strike); }

/* Thông báo lỗi */
.st-alert {
  background: #f8efec;
  border-left: 4px solid var(--strike);
  padding: 0.9rem 1.1rem;
  margin-bottom: 1.25rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.92rem;
  color: #9a2410;
}

/* Đang tải */
.st-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1rem;
  padding: 4.5rem 1rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  color: var(--slate);
}

.st-spinner {
  width: 2.5rem;
  height: 2.5rem;
  border: 3px solid var(--line);
  border-top-color: var(--strike);
  border-radius: 50%;
  animation: st-spin 0.8s linear infinite;
}

@keyframes st-spin { to { transform: rotate(360deg); } }

.st-loading p { margin: 0; }

/* ===== Danh sách đơn ===== */
.st-orders {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.st-order {
  background: var(--chalk);
  border: 1px solid var(--line);
  border-left: 4px solid var(--ink);
  padding: 1.25rem;
}

.st-order__top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1rem;
  padding-bottom: 0.9rem;
  margin-bottom: 0.9rem;
  border-bottom: 1px solid var(--line);
}

.st-order__code {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.3rem;
  letter-spacing: 0.04em;
  color: var(--ink);
  margin: 0 0 0.15rem;
}

.st-order__date {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.85rem;
  color: var(--steel);
  margin: 0;
}

/* Nhãn trạng thái */
.st-status {
  display: inline-block;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.75rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  padding: 0.28rem 0.65rem;
  white-space: nowrap;
  color: var(--chalk);
  background: var(--steel);
}

.st-status--done { background: var(--done); }
.st-status--ship { background: var(--ship); }
.st-status--work { background: var(--work); }
.st-status--stop { background: var(--strike); }
.st-status--wait { background: var(--steel); }

/* Sản phẩm trong đơn */
.st-items {
  list-style: none;
  margin: 0 0 0.9rem;
  padding: 0;
}

.st-item {
  display: flex;
  align-items: center;
  gap: 0.8rem;
  padding: 0.6rem 0;
}

.st-item + .st-item { border-top: 1px dashed var(--line); }

.st-item img {
  width: 3.5rem;
  height: 3.5rem;
  object-fit: cover;
  border: 1px solid var(--line);
  flex-shrink: 0;
}

.st-item__info { flex: 1; min-width: 0; }

.st-item__name {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 600;
  font-size: 0.95rem;
  color: var(--ink);
  margin: 0 0 0.15rem;
}

.st-item__variant {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 600;
  font-size: 0.8rem;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--steel);
  margin: 0 0 0.1rem;
}

.st-item__qty {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.82rem;
  color: var(--slate);
  margin: 0;
}

.st-item__price {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.05rem;
  color: var(--ink);
  margin: 0;
  white-space: nowrap;
}

.st-order__foot {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 1rem;
  padding-top: 0.9rem;
  border-top: 2px solid var(--ink);
}

.st-order__addr {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.85rem;
  color: var(--slate);
  margin: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.st-order__total {
  display: flex;
  align-items: baseline;
  gap: 0.6rem;
  margin: 0;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.85rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--slate);
  white-space: nowrap;
}

.st-order__total strong {
  font-weight: 800;
  font-size: 1.4rem;
  letter-spacing: 0;
  color: var(--strike);
}

/* ===== Nút Hành Động (Mua lại / Hỗ trợ) ===== */
.st-order__actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.75rem;
  margin-top: 1rem;
  padding-top: 1rem;
  border-top: 1px dashed var(--line);
}

.st-btn--action {
  display: inline-flex;
  align-items: center;
  padding: 0.6rem 1.2rem;
  font-size: 0.85rem;
}

.st-btn--support {
  background: #fff;
  border: 1px solid var(--line);
  color: var(--ink);
}
.st-btn--return { border: 1px solid var(--strike); background: #fff; color: var(--strike); }
.return-modal-backdrop { position:fixed; inset:0; z-index:10000; display:grid; place-items:center; padding:20px; background:rgb(28 25 23 / 55%); }
.return-modal { width:min(760px,100%); max-height:min(90vh,900px); overflow:auto; padding:22px; border-radius:14px; background:#fff; color:#1c1917; box-shadow:0 24px 80px rgb(0 0 0 / 28%); }
.return-modal__head { display:flex; align-items:flex-start; justify-content:space-between; gap:16px; padding-bottom:14px; border-bottom:1px solid #e7e5e4; }
.return-modal__head span { color:#a8372a; font-size:.72rem; font-weight:800; letter-spacing:.14em; }
.return-modal__head h2 { margin:4px 0 0; font:600 1.45rem/1.2 'Playfair Display',Georgia,serif; }
.return-modal__head button { width:36px; height:36px; border:0; border-radius:50%; background:#f5f5f4; font-size:1.5rem; }
.return-modal__state,.return-modal__hint { color:#78716c; font-size:.88rem; }
.return-modal__warning,.return-modal__error { padding:10px 12px; border-radius:8px; background:#fff4f2; color:#a8372a; }
.return-modal__lines { display:grid; gap:8px; margin:14px 0; }
.return-modal__line { display:grid; gap:9px; padding:12px; border:1px solid #e7e5e4; border-radius:9px; }
.return-modal__line>label { display:flex; align-items:flex-start; gap:10px; }
.return-modal__line input[type=checkbox] { width:17px; height:17px; margin-top:3px; accent-color:#a8372a; }
.return-modal__line label span { display:grid; gap:4px; font-weight:650; }
.return-modal__line small { color:#78716c; font-weight:400; }
.return-modal__line-fields { display:flex; flex-wrap:wrap; gap:10px; padding-left:27px; }
.return-modal__line-fields label,.return-modal__form label { display:grid; gap:4px; color:#57534e; font-size:.82rem; }
.return-modal__line-fields input,.return-modal__line-fields select,.return-modal__form select,.return-modal__form textarea,.return-modal__form input[type=file] { min-width:0; padding:9px 10px; border:1px solid #d6d3d1; border-radius:7px; background:white; color:#292524; font:inherit; }
.return-modal__line-fields input { width:100px; }
.return-modal__excluded { margin-left:27px; color:#a8372a; }
.return-modal__form { display:grid; gap:10px; padding:14px; border-radius:10px; background:#faf9f7; }
.return-modal__form .st-btn { justify-self:end; }
.return-progress { margin-top:18px; }
.return-progress h3 { margin:0 0 9px; font:600 1.1rem/1.3 'Playfair Display',Georgia,serif; }
.return-progress__ticket { display:flex; align-items:center; justify-content:space-between; gap:12px; padding:11px 0; border-top:1px solid #e7e5e4; }
.return-progress__ticket>div { display:grid; gap:3px; }
.return-progress__ticket small { color:#78716c; }
.return-progress__ticket button { border:0; background:none; color:#a8372a; font-weight:700; }
.return-progress__summary { min-width:0; flex:1; }
.return-progress__handoff { margin:8px 0; padding:9px 11px; border-left:3px solid #a8372a; border-radius:5px; background:#faf4f2; color:#57534e; font-size:.88rem; }
.return-progress__timeline { display:grid; gap:8px; margin:8px 0; padding:0 0 0 10px; list-style:none; }
.return-progress__timeline li { display:grid; grid-template-columns:125px 1fr; gap:8px; color:#78716c; font-size:.78rem; }
.return-progress__timeline li>div { display:grid; gap:2px; }
.return-progress__timeline li strong { color:#292524; }
.return-progress__timeline li small { color:#57534e; line-height:1.45; }
.return-progress__actions { min-width:min(300px,100%); }
.return-progress__supplement { display:grid; gap:8px; margin-top:8px; padding:12px; border:1px solid #ead8ae; border-radius:9px; background:#fffaf0; }
.return-progress__supplement textarea,.return-progress__supplement input { width:100%; min-width:0; padding:9px 10px; border:1px solid #d6d3d1; border-radius:7px; background:#fff; font:inherit; }
.return-progress__supplement label { display:grid; gap:5px; color:#57534e; font-size:.82rem; }
.return-progress__supplement button { justify-self:start; padding:8px 10px; border-radius:7px; background:#1c1917; color:#fff; }
@media (max-width: 620px) {
  .return-modal-backdrop { padding:8px; }
  .return-modal { max-height:94vh; padding:16px; }
  .return-progress__ticket { align-items:flex-start; flex-direction:column; }
  .return-progress__actions { width:100%; }
  .return-progress__timeline li { grid-template-columns:1fr; gap:1px; }
}

.st-btn--support:hover {
  background: var(--mist);
  border-color: var(--steel);
}

/* ===== Trạng thái rỗng ===== */
.st-empty {
  text-align: center;
  background: var(--chalk);
  border: 1px dashed var(--line);
  padding: 4rem 1.5rem;
}

.st-empty__title {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.6rem;
  text-transform: uppercase;
  color: var(--ink);
  margin: 0 0 0.4rem;
}

.st-empty__hint {
  font-family: 'Be Vietnam Pro', sans-serif;
  color: var(--slate);
  margin: 0 0 1.5rem;
  max-width: 26rem;
  margin-left: auto;
  margin-right: auto;
}

.st-empty__actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 0.5rem;
}

/* ===== Nút chung ===== */
.st-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.95rem;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 0.65rem 1.4rem;
  cursor: pointer;
  text-decoration: none;
  background: var(--chalk);
  color: var(--ink);
  transition: all 0.2s ease;
}

.st-btn:hover { border-color: var(--ink); }

.st-btn--primary {
  background: var(--ink);
  border-color: var(--ink);
  color: var(--chalk);
}

.st-btn--primary:hover {
  background: var(--strike);
  border-color: var(--strike);
}

.st-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* ===== Focus bàn phím ===== */
.st-btn:focus-visible,
.st-tab:focus-visible,
.st-refresh:focus-visible,
.st-input:focus-visible {
  outline: 3px solid var(--cobalt);
  outline-offset: 2px;
}

/* ===== Responsive ===== */
@media (max-width: 640px) {
  .st-head__jersey { opacity: 0.5; }
  .st-order__top { flex-direction: column; }
  .st-order__foot { flex-direction: column; align-items: flex-start; gap: 0.5rem; }
  .st-item { flex-wrap: wrap; }
  .st-order__actions { flex-direction: column; }
  .st-order__actions .st-btn { width: 100%; }
}

/* ===== Giảm chuyển động ===== */
@media (prefers-reduced-motion: reduce) {
  .st-btn, .st-tab, .st-refresh { transition: none; }
  .st-spinner { animation: none; }
}
</style>
