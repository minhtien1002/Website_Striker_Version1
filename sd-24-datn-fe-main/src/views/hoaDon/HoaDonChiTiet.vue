<template>
  <div class="ui-page">
    <div v-if="loading" class="ui-panel ui-empty">Đang tải...</div>
    <div v-else-if="error" class="ui-panel ui-empty">{{ error }}</div>

    <template v-else-if="hd">
      <div class="ui-header">
        <div>
          <h1 class="ui-title">Hóa đơn <em>{{ hd.maHoaDon }}</em></h1>
          <p class="ui-sub">
            {{ isTaiQuay ? 'Bán tại quầy' : 'Đơn online' }} · Tạo lúc {{ formatDate(hd.ngayTao, true) }} ·
            <span class="ui-badge on invoice-status">{{ getStatusName(hd.trangThai) }}</span>
          </p>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap">
          <button class="ui-btn" @click="router.push('/hoa-don')"><iconify-icon icon="solar:arrow-left-linear"></iconify-icon> Danh sách</button>
          <button
            class="ui-btn"
            @click="printPdf"
            :disabled="Number(hd.trangThai) === 0"
            :title="Number(hd.trangThai) === 0 ? 'Hóa đơn đang chờ thanh toán, chưa thể in' : 'In hóa đơn'"
          ><iconify-icon icon="solar:printer-linear"></iconify-icon> In hóa đơn</button>
          <button v-if="isAdmin && nextStatus !== null && !isTaiQuay" class="ui-btn primary" :disabled="busy" @click="advance">
            Chuyển sang "{{ getStatusName(nextStatus) }}"
          </button>
          
          <!-- Nút Giao thất bại mở Modal mới -->
          <button v-if="isAdmin && canMarkDeliveryFailed(hd.trangThai)" class="ui-btn" :disabled="busy" @click="openFailDelivery">Giao thất bại</button>
          
          <button v-if="isAdmin && canCancelOrder(hd.trangThai) && !isTaiQuay" class="ui-btn danger" :disabled="busy" @click="cancel">Hủy đơn</button>
        </div>
      </div>

      <!-- Tiến trình -->
      <div class="ui-panel" v-if="!isTaiQuay">
        <h3 class="ui-panel-title">Trạng thái đơn hàng</h3>
        <div class="steps">
          <div v-for="s in steps" :key="s" class="step" :class="{ done: stepDone(s), current: Number(hd.trangThai) === s }">
            <div class="dot">{{ STATUS_FLOW.indexOf(s) + 1 }}</div>
            <div class="name">{{ getStatusName(s) }}</div>
          </div>
        </div>
        <p v-if="[6, 7, 8, 9, 10].includes(Number(hd.trangThai))" class="ui-hint" style="margin-top:10px">
          Đơn đang ở nhánh: <strong>{{ getStatusName(hd.trangThai) }}</strong>
          <span v-if="lyDoGanNhat"> · {{ lyDoGanNhat }}</span>
        </p>
      </div>

      <div class="ui-grid-2" style="align-items:start">
        <div class="ui-panel">
          <h3 class="ui-panel-title">Khách hàng</h3>
          <dl class="ui-dl">
            <dt>Tên khách hàng</dt><dd>{{ hd.tenKhachHang || 'Khách lẻ' }}</dd>
            <dt>Số điện thoại</dt><dd>{{ hd.soDienThoaiKhachHang || '—' }}</dd>
            <dt>Email</dt><dd>{{ hd.email || '—' }}</dd>
            <dt>Địa chỉ</dt><dd>{{ hd.diaChiKhachHang || '—' }}</dd>
            <dt>Ghi chú</dt><dd style="font-weight:500">{{ hd.ghiChu || '—' }}</dd>
          </dl>
        </div>
        <div class="ui-panel">
          <h3 class="ui-panel-title">Thanh toán</h3>
          <dl class="ui-dl">
            <dt>Nhân viên thanh toán</dt><dd>{{ hd.tenNhanVien ? `${hd.tenNhanVien} (${hd.maNhanVien})` : '—' }}</dd>
            <dt>Ngày thanh toán</dt><dd>{{ formatDate(hd.ngayThanhToan, true) }}</dd>
            <dt>Hình thức</dt>
            <dd>
              <div v-for="(t, i) in hd.thanhToanInfos" :key="i">{{ t.kieuThanhToan?.toUpperCase() === 'COD' ? 'COD' : `${t.kieuThanhToan}: ${formatMoney(Number(t.tienMat || 0) + Number(t.tienChuyenKhoan || 0))}` }}</div>
              <span v-if="!hd.thanhToanInfos?.length">—</span>
            </dd>
            <dt>Tổng tiền sản phẩm</dt><dd>{{ formatMoney(hd.tienSanPham) }}</dd>
            <dt>Phí vận chuyển</dt><dd>{{ formatMoney(hd.phiVanChuyen || 0) }}</dd>
            <dt>Giảm giá</dt><dd>{{ hd.tienGiam > 0 ? `- ${formatMoney(hd.tienGiam)}` : '—' }}<span v-if="hd.maGiamGia" class="ui-muted"> (tiền hàng: {{ hd.maGiamGia }})</span><span v-if="hd.maGiamGiaPhiShip" class="ui-muted"> (phí ship: {{ hd.maGiamGiaPhiShip }})</span></dd>
            <dt>Tổng thanh toán</dt><dd class="ui-accent" style="font-size:1.15rem">{{ formatMoney(hd.tongTienSauGiam) }}</dd>
          </dl>
        </div>
      </div>

      <div v-if="!isTaiQuay" class="ui-panel shipping-panel">
        <h3 class="ui-panel-title">Thông tin vận chuyển</h3>
        <dl class="ui-dl">
            <dt>Đơn vị vận chuyển</dt><dd>{{ shippingCarrierLabel(hd.donViVanChuyen) || 'Chưa cập nhật' }}</dd>
          <dt>Mã vận đơn</dt><dd>{{ hd.maVanDon || 'Chưa cập nhật' }}</dd>
          <dt>Người giao hàng</dt><dd>{{ hd.tenShipper || 'Chưa cập nhật' }}</dd>
          <dt>Số điện thoại shipper</dt><dd>{{ hd.sdtShipper || 'Chưa cập nhật' }}</dd>
          <dt>Ghi chú theo dõi</dt><dd>{{ Number(hd.trangThai) === 4 ? 'Cửa hàng cập nhật hành trình; chỉ khách hàng mới có thể xác nhận đã nhận hàng.' : hd.maVanDon ? 'Mã do cửa hàng nhập; trạng thái vẫn cần được cập nhật thủ công.' : 'Nhập hãng và mã vận đơn khi bàn giao hàng.' }}</dd>
        </dl>
      </div>

      <div class="ui-panel">
        <h3 class="ui-panel-title">Sản phẩm ({{ hd.sanPhamChiTietInfos?.length || 0 }})</h3>
        <div class="ui-table-wrap">
          <table class="ui-table">
            <thead>
              <tr><th style="width:60px">Ảnh</th><th>Mã sản phẩm</th><th>Mã chi tiết</th><th>Tên sản phẩm</th><th>Thương hiệu</th><th>Màu / Size</th><th class="num">SL</th><th class="num">Đơn giá</th><th class="num">Thành tiền</th></tr>
            </thead>
            <tbody>
              <tr v-for="p in hd.sanPhamChiTietInfos" :key="p.hoaDonChiTietId">
                <td><img v-if="p.duongDan" :src="imageUrl(p.duongDan)" class="ui-thumb" alt="" @error="onInvoiceImageError" /><div v-else class="ui-thumb"></div></td>
                <td>{{ p.maSanPham }}</td>
                <td><strong>{{ p.maChiTietSanPham }}</strong></td>
                <td>{{ p.tenSanPham }}<div class="ui-hint">{{ p.theLoai }} · {{ p.chatLieu }}</div></td>
                <td>{{ p.thuongHieu || '—' }}</td>
                <td>{{ p.mauSac }} / {{ p.kichCo }}</td>
                <td class="num">{{ p.soLuong }}</td>
                <td class="num">{{ formatMoney(p.giaBan) }}</td>
                <td class="num">{{ formatMoney(Number(p.giaBan) * Number(p.soLuong)) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div class="ui-panel">
        <h3 class="ui-panel-title">Lịch sử đơn hàng</h3>
        <table class="ui-table">
          <thead><tr><th style="width:160px">Thời gian</th><th>Thao tác</th><th>Ghi chú / lý do</th><th>Người thực hiện</th><th>Trạng thái sau</th></tr></thead>
          <tbody>
            <tr v-for="(h, i) in history" :key="i">
              <td>{{ formatDate(h.thoiGian, true) }}</td>
              <td>{{ h.hanhDong }}</td>
              <td class="ui-muted">{{ h.ghiChu || '—' }}</td>
              <td>{{ h.tenNhanVien ? `${h.tenNhanVien} (${h.maNhanVien})` : 'Hệ thống / khách hàng' }}</td>
              <td>{{ getStatusName(h.trangThai) }}</td>
            </tr>
            <tr v-if="!history.length"><td colspan="5" class="ui-empty">Chưa có lịch sử</td></tr>
          </tbody>
        </table>
      </div>
    </template>

    <!-- ==================================================== -->
    <!-- MODAL: GHI NHẬN VẬN ĐƠN                             -->
    <!-- ==================================================== -->
    <div v-if="showShippingModal" class="ui-modal-overlay">
      <form class="ui-modal" @submit.prevent="submitShipping">
        <div class="ui-modal-header">
          <h3>Chọn hình thức giao hàng</h3>
          <button type="button" class="ui-modal-close" @click="showShippingModal = false">&times;</button>
        </div>
        <div class="ui-modal-body">
          <p class="ui-hint" style="margin-bottom:16px">Phí vận chuyển đã chốt khi thanh toán và không đổi khi chọn hãng. Với hãng ngoài, nhân viên cần tạo đơn gửi trực tiếp với hãng trước rồi nhập mã vận đơn vào đây. Hệ thống hiện chưa kết nối API điều phối hoặc tra cứu hành trình; khách hàng vẫn cần xác nhận đã nhận hàng để hoàn tất đơn.</p>
          <div class="ui-field">
            <label class="ui-label" for="shipping-carrier">Hình thức / đơn vị giao hàng <span class="req">*</span></label>
            <select id="shipping-carrier" v-model="shippingCarrier" class="ui-select" required @change="handleShippingCarrierChange">
              <option value="" disabled>Chọn hình thức giao hàng</option>
              <option v-for="carrier in carrierOptions" :key="carrier.code" :value="carrier.code">{{ carrier.name }}</option>
            </select>
          </div>
          <div v-if="shippingCarrier === 'KHAC'" class="ui-field" style="margin-top:14px">
            <label class="ui-label" for="shipping-other-carrier">Tên hãng / đơn vị vận chuyển <span class="req">*</span></label>
            <input id="shipping-other-carrier" v-model="shippingOtherCarrier" class="ui-input" maxlength="100" autocomplete="organization" placeholder="Ví dụ: Ninja Van, BEST Express..." required />
          </div>
          <p v-if="shippingCarrier === 'NOI_BO'" class="ui-hint" style="margin-top:12px">Giao nội bộ chỉ phù hợp đơn gần/trong tuyến cửa hàng; cần phân công người giao cụ thể.</p>
          <p v-else-if="shippingCarrier" class="ui-hint" style="margin-top:12px">Dùng cho đơn ngoại thành hoặc ngoài tuyến giao gần: chọn hãng nhận gửi hàng và nhập mã vận đơn do hãng cấp. Không cần biết trước tài xế cụ thể nếu hãng chưa cung cấp thông tin.</p>
          <div class="ui-field" style="margin-top:14px">
            <label class="ui-label" for="shipping-tracking">Mã vận đơn <span class="req">*</span></label>
            <div style="display:flex;gap:8px;align-items:center">
              <input id="shipping-tracking" v-model="shippingTrackingCode" class="ui-input" maxlength="100" autocomplete="off" :placeholder="shippingCarrier === 'NOI_BO' ? 'Mã nội bộ (có thể tạo tự động)' : 'Nhập mã do đơn vị vận chuyển cung cấp'" required />
              <button v-if="shippingCarrier === 'NOI_BO'" type="button" class="ui-btn" :disabled="busy" @click="generateInternalTrackingCode">Tạo mã tự động</button>
            </div>
          </div>
          <div class="ui-field" style="margin-top:14px">
            <label class="ui-label" for="shipping-shipper-name">{{ shippingCarrier === 'NOI_BO' ? 'Tên shipper nội bộ' : 'Tên người giao hàng (nếu hãng cung cấp)' }} <span v-if="shippingCarrier === 'NOI_BO'" class="req">*</span></label>
            <input id="shipping-shipper-name" v-model="shippingShipperName" class="ui-input" maxlength="100" autocomplete="name" :placeholder="shippingCarrier === 'NOI_BO' ? 'Nhập người được phân công giao đơn' : 'Không bắt buộc với đơn vị vận chuyển ngoài'" :required="shippingCarrier === 'NOI_BO'" />
          </div>
          <div class="ui-field" style="margin-top:14px">
            <label class="ui-label" for="shipping-shipper-phone">{{ shippingCarrier === 'NOI_BO' ? 'Số điện thoại shipper nội bộ' : 'Số điện thoại người giao hàng (nếu có)' }} <span v-if="shippingCarrier === 'NOI_BO'" class="req">*</span></label>
            <input id="shipping-shipper-phone" v-model="shippingShipperPhone" class="ui-input" maxlength="30" inputmode="tel" autocomplete="tel" :placeholder="shippingCarrier === 'NOI_BO' ? 'Nhập số điện thoại liên hệ' : 'Không bắt buộc với đơn vị vận chuyển ngoài'" :required="shippingCarrier === 'NOI_BO'" />
          </div>
        </div>
        <div class="ui-modal-footer">
          <button type="button" class="ui-btn" @click="showShippingModal = false" :disabled="busy">Để sau</button>
          <button type="submit" class="ui-btn primary" :disabled="busy">Lưu và chuyển trạng thái</button>
        </div>
      </form>
    </div>

    <!-- ==================================================== -->
    <!-- MODAL 1: GIAO HÀNG THẤT BẠI                          -->
    <!-- ==================================================== -->
    <div v-if="showFailModal" class="ui-modal-overlay">
      <div class="ui-modal">
        <div class="ui-modal-header">
          <h3>Giao hàng thất bại?</h3>
          <button class="ui-modal-close" @click="showFailModal = false">&times;</button>
        </div>
        <div class="ui-modal-body">
          <p class="ui-hint" style="margin-bottom: 16px;">
            Luồng tiếp nhận hàng hoàn đang tạm ẩn. Nếu ghi nhận giao thất bại, tồn kho chưa được cộng lại; chỉ tiếp tục nếu đơn sẽ được giao lại.
          </p>
          
          <div class="ui-field">
            <label class="ui-label">Lý do giao thất bại <span class="req">*</span></label>
            <select v-model="failReasonOption" class="ui-select">
              <option value="" disabled>-- Vui lòng chọn lý do --</option>
              <option value="Khách hàng không nghe máy">Khách hàng không nghe máy</option>
              <option value="Khách hàng hẹn giao lại">Khách hàng hẹn giao lại</option>
              <option value="Sai địa chỉ / Không tìm thấy địa chỉ">Sai địa chỉ / Không tìm thấy địa chỉ</option>
              <option value="Khách từ chối nhận hàng">Khách từ chối nhận hàng</option>
              <option value="Khách không có ở nhà">Khách không có ở nhà</option>
              <option value="Lý do khác">Lý do khác...</option>
            </select>
          </div>

          <div v-if="failReasonOption === 'Lý do khác'" class="ui-field" style="margin-top: 12px;">
            <label class="ui-label">Chi tiết lý do <span class="req">*</span></label>
            <textarea v-model="failReasonCustom" class="ui-textarea" rows="3" placeholder="Nhập chi tiết lý do (ít nhất 5 ký tự)..."></textarea>
          </div>
        </div>
        <div class="ui-modal-footer">
          <button class="ui-btn" @click="showFailModal = false" :disabled="busy">Hủy bỏ</button>
          <button class="ui-btn danger" @click="submitFailDelivery" :disabled="busy">Xác nhận giao thất bại</button>
        </div>
      </div>
    </div>

  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useToast } from 'vue-toastification'
import authService from '@/services/authService.js'
import { useConfirm } from '@/composables/useConfirm.js'
import {
  getHoaDonDetail, updateHoaDonStatus, cancelHoaDon, markDeliveryFailed
} from '@/services/api/APIHoaDon/HoaDonChiTietAPI.js'
import { downloadInvoicePDF } from '@/services/api/APIHoaDon/HoaDonAPI.js'
import {
  STATUS_FLOW, getStatusName, getNextStatus, isStockDeducted, normalizeLoaiDon,
  canCancelOrder, canMarkDeliveryFailed
} from '@/services/hoaDonService/hoaDonStatus.js'
import { errorMessage, formatDate, formatMoney, imageUrl } from '@/services/api/productAPI.js'
import { getShippingCarrierLabel } from '@/utils/shippingCarrier.js'

const carrierOptions = [
  { code: 'GHN', name: 'Giao Hàng Nhanh (GHN)' },
  { code: 'GHTK', name: 'Giao Hàng Tiết Kiệm (GHTK)' },
  { code: 'VIETTEL_POST', name: 'Viettel Post' },
  { code: 'SPX', name: 'SPX Express' },
  { code: 'NOI_BO', name: 'Giao hàng nội bộ (gần / trong tuyến)' },
  { code: 'KHAC', name: 'Hãng vận chuyển khác...' }
]
const shippingCarrierLabel = getShippingCarrierLabel
const normalizeCarrierCode = (value) => {
  const key = String(value || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[đĐ]/g, 'd').toUpperCase().replace(/[^A-Z0-9]+/g, '_').replace(/^_|_$/g, '')
  const aliases = {
    GIAO_HANG_NHANH: 'GHN',
    GIAO_HANG_TIET_KIEM: 'GHTK',
    VIETTEL_POST: 'VIETTEL_POST',
    SPX_EXPRESS: 'SPX',
    GIAO_HANG_NOI_BO: 'NOI_BO'
  }
  const code = aliases[key] || key
  if (carrierOptions.some((carrier) => carrier.code === code)) return code
  return String(value || '').trim() ? 'KHAC' : ''
}

const route = useRoute()
const router = useRouter()
const toast = useToast()
const { confirm } = useConfirm()
const nhanVienId = authService.getNhanVienId()
const isAdmin = authService.isAdmin()

const hd = ref(null)
const loading = ref(true)
const error = ref('')
const busy = ref(false)
const showShippingModal = ref(false)
const shippingCarrier = ref('')
const previousShippingCarrier = ref('')
const shippingOtherCarrier = ref('')
const shippingTrackingCode = ref('')
const shippingShipperName = ref('')
const shippingShipperPhone = ref('')
const generatedInternalTrackingCode = ref('')
const shippingTargetStatus = ref(null)

const isTaiQuay = computed(() => normalizeLoaiDon(hd.value?.loaiDon) === 'Tại quầy')
const nextStatus = computed(() => getNextStatus(hd.value?.trangThai))
const steps = STATUS_FLOW
const history = computed(() => [...(hd.value?.lichSuHoaDonInfos || [])].sort((a, b) => new Date(a.thoiGian) - new Date(b.thoiGian)))
const lyDoGanNhat = computed(() => [...history.value].reverse().find((h) => h.ghiChu)?.ghiChu || '')

const onInvoiceImageError = (event) => {
  const fallback = '/placeholder-product.svg'
  if (event.target.getAttribute('src') !== fallback) event.target.src = fallback
}

const stepDone = (s) => {
  const cur = Number(hd.value.trangThai)
  if (cur === 9 || cur === 10) return STATUS_FLOW.indexOf(s) <= STATUS_FLOW.indexOf(4)
  if (cur === 7 || cur === 8) return true
  const i = STATUS_FLOW.indexOf(cur)
  return i >= 0 && STATUS_FLOW.indexOf(s) <= i
}

const load = async () => {
  try {
    hd.value = await getHoaDonDetail(route.params.id)
  } catch (e) {
    error.value = errorMessage(e, 'Không tìm thấy hóa đơn')
  } finally {
    loading.value = false
  }
}

const run = async (fn, okMsg) => {
  busy.value = true
  try { await fn(); toast.success(okMsg); await load() }
  catch (e) { toast.error(errorMessage(e)) }
  finally { busy.value = false }
}

const advance = async () => {
  const to = nextStatus.value
  const truKho = !isStockDeducted(hd.value.trangThai) && isStockDeducted(to)
  const ok = await confirm({
    title: `Chuyển đơn sang "${getStatusName(to)}"?`,
    message: truKho ? 'Tồn kho của các sản phẩm trong đơn sẽ bị trừ ngay sau bước này.' : 'Trạng thái không thể lùi lại sau khi chuyển.',
    details: [`Hóa đơn ${hd.value.maHoaDon}`, `${getStatusName(hd.value.trangThai)} → ${getStatusName(to)}`],
    confirmText: 'Xác nhận'
  })
  if (!ok) return
  if (Number(to) === 4) {
    const savedCarrier = String(hd.value.donViVanChuyen || '').trim()
    shippingCarrier.value = normalizeCarrierCode(savedCarrier)
    previousShippingCarrier.value = shippingCarrier.value
    shippingOtherCarrier.value = shippingCarrier.value === 'KHAC' && savedCarrier.toUpperCase() !== 'KHAC' ? savedCarrier : ''
    shippingTrackingCode.value = hd.value.maVanDon || ''
    generatedInternalTrackingCode.value = ''
    shippingShipperName.value = hd.value.tenShipper || ''
    shippingShipperPhone.value = hd.value.sdtShipper || ''
    if (shippingCarrier.value === 'NOI_BO' && !shippingTrackingCode.value) generateInternalTrackingCode()
    shippingTargetStatus.value = to
    showShippingModal.value = true
    return
  }
  run(() => updateHoaDonStatus(hd.value.id, to, nhanVienId), `Đã chuyển sang "${getStatusName(to)}"`)
}

const generateInternalTrackingCode = () => {
  const invoiceReference = String(hd.value?.maHoaDon || `HD${String(hd.value?.id || '').padStart(6, '0')}`)
    .replace(/[^A-Za-z0-9]/g, '')
    .toUpperCase()
  const code = `NB-${invoiceReference}`
  shippingTrackingCode.value = code
  generatedInternalTrackingCode.value = code
}

const handleShippingCarrierChange = () => {
  if (previousShippingCarrier.value !== shippingCarrier.value) {
    // A tracking code belongs to one carrier; don't accidentally reuse it after changing providers.
    shippingTrackingCode.value = ''
    generatedInternalTrackingCode.value = ''
  }
  if (shippingCarrier.value === 'NOI_BO') {
    generateInternalTrackingCode()
  }
  previousShippingCarrier.value = shippingCarrier.value
}

const submitShipping = async () => {
  const carrier = shippingCarrier.value === 'KHAC'
    ? shippingOtherCarrier.value.trim().replace(/\s+/g, ' ')
    : shippingCarrier.value.trim()
  const trackingCode = shippingTrackingCode.value.trim()
  if (!carrier || !trackingCode) {
    toast.error(shippingCarrier.value === 'KHAC' && !carrier
      ? 'Vui lòng nhập tên đơn vị vận chuyển'
      : 'Vui lòng chọn đơn vị vận chuyển và nhập mã vận đơn')
    return
  }
  if (carrier.length > 100 || trackingCode.length > 100) {
    toast.error('Mã vận đơn không được vượt quá 100 ký tự')
    return
  }
  const shipperName = shippingShipperName.value.trim()
  const shipperPhone = shippingShipperPhone.value.trim()
  if (shippingCarrier.value === 'NOI_BO' && (!shipperName || !shipperPhone)) {
    toast.error('Giao hàng nội bộ cần có tên và số điện thoại shipper được phân công')
    return
  }
  if (shipperName.length > 100 || shipperPhone.length > 30) {
    toast.error('Tên shipper tối đa 100 ký tự, số điện thoại tối đa 30 ký tự')
    return
  }
  if (shipperPhone && !/^(?:0\d{9}|\+?84\d{9})$/.test(shipperPhone.replace(/[\s().-]/g, ''))) {
    toast.error('Số điện thoại shipper không hợp lệ')
    return
  }
  const to = shippingTargetStatus.value
  showShippingModal.value = false
  await run(
    () => updateHoaDonStatus(hd.value.id, to, nhanVienId, null, {
      donViVanChuyen: carrier,
      maVanDon: trackingCode,
      tenShipper: shipperName,
      sdtShipper: shipperPhone
    }),
    `Đã lưu vận đơn và chuyển sang "${getStatusName(to)}"`
  )
}

// ==========================================
// LOGIC XỬ LÝ MODAL GIAO HÀNG THẤT BẠI
// ==========================================
const showFailModal = ref(false)
const failReasonOption = ref('')
const failReasonCustom = ref('')

const openFailDelivery = () => {
  failReasonOption.value = ''
  failReasonCustom.value = ''
  showFailModal.value = true
}

const submitFailDelivery = async () => {
  if (!failReasonOption.value) {
    toast.error('Vui lòng chọn lý do giao thất bại')
    return
  }
  if (failReasonOption.value === 'Lý do khác' && failReasonCustom.value.trim().length < 5) {
    toast.error('Vui lòng nhập chi tiết lý do (ít nhất 5 ký tự)')
    return
  }

  let finalReason = failReasonOption.value
  if (failReasonOption.value === 'Lý do khác') {
    finalReason = `Khác: ${failReasonCustom.value.trim()}`
  }

  showFailModal.value = false
  busy.value = true
  try {
    await markDeliveryFailed(hd.value.id, nhanVienId, finalReason)
    toast.success('Đã chuyển sang Giao thất bại')
    await load()
  } catch (e) {
    toast.error(errorMessage(e))
  } finally {
    busy.value = false
  }
}

// ==========================================
// CÁC HÀM KHÁC
// ==========================================
const cancel = async () => {
  const lyDo = await confirm({
    title: 'Hủy đơn hàng?',
    message: isStockDeducted(hd.value.trangThai) ? 'Tồn kho sẽ được cộng lại. Thao tác không thể hoàn tác.' : 'Đơn chưa trừ kho nên tồn kho không đổi. Thao tác không thể hoàn tác.',
    requireReason: true, reasonLabel: 'Lý do hủy', confirmText: 'Hủy đơn', tone: 'danger'
  })
  if (!lyDo) return
  run(() => cancelHoaDon(hd.value.id, nhanVienId, lyDo), 'Đã hủy đơn hàng')
}

const printPdf = async () => {
  try {
    const blob = await downloadInvoicePDF(hd.value.id)
    const url = URL.createObjectURL(new Blob([blob], { type: 'application/pdf' }))
    window.open(url, '_blank')
  } catch (e) {
    toast.error(errorMessage(e, 'Không in được hóa đơn'))
  }
}

onMounted(load)
</script>

<style scoped>
.invoice-status.ui-badge.on { background: #2563eb; border-color: #2563eb; color: #fff; }
.steps { display: flex; gap: 0; }
.step { flex: 1; display: flex; flex-direction: column; align-items: flex-start; gap: 6px; padding-top: 8px; border-top: 3px solid var(--line); }
.step.done { border-top-color: var(--accent); }
.step .dot { width: 26px; height: 26px; display: flex; align-items: center; justify-content: center; background: var(--muted); border: 1px solid var(--line); font-weight: 700; font-size: .8rem; }
.step.done .dot { background: var(--accent); color: #fff; border-color: var(--accent); }
.step .name { font-size: .85rem; font-weight: 600; }
.step.current .name { color: var(--accent); }

/* ========================================= */
/* CSS CHO CÁC MODAL                          */
/* ========================================= */
.ui-modal-overlay {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
}

.ui-modal {
  background: #fff;
  border-radius: 8px;
  width: 100%;
  max-width: 500px;
  box-shadow: 0 4px 20px rgba(0,0,0,0.15);
  display: flex;
  flex-direction: column;
}

.ui-modal-header {
  padding: 16px 20px;
  border-bottom: 1px solid var(--line);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.ui-modal-header h3 {
  margin: 0;
  font-size: 1.2rem;
  font-weight: 700;
}

.ui-modal-close {
  background: none;
  border: none;
  font-size: 1.5rem;
  cursor: pointer;
  color: var(--muted);
}

.ui-modal-body {
  padding: 20px;
}

.ui-modal-footer {
  padding: 16px 20px;
  border-top: 1px solid var(--line);
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.ui-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.ui-label {
  font-weight: 600;
  font-size: 0.9rem;
}

.ui-label .req {
  color: red;
}

.ui-select, .ui-textarea, .ui-input {
  width: 100%;
  padding: 10px;
  border: 1px solid var(--line);
  border-radius: 4px;
  font-size: 0.95rem;
  outline: none;
  font-family: inherit;
}

.ui-select:focus, .ui-textarea:focus, .ui-input:focus {
  border-color: var(--accent);
}
.shipping-panel .ui-dl dd { overflow-wrap: anywhere; }
@media (max-width: 640px) {
  .ui-modal-overlay { padding: 12px; }
  .ui-modal { max-height: calc(100dvh - 24px); overflow-y: auto; }
  .ui-modal-footer { flex-wrap: wrap; }
}

.ui-btn.danger {
  background: #e53e3e;
  color: #fff;
  border: none;
}
.ui-btn.danger:hover {
  background: #c53030;
}

.ui-btn.warning {
  background: #ed8936;
  color: #fff;
  border: none;
}
.ui-btn.warning:hover {
  background: #dd6b20;
}
.ui-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
