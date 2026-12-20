<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { Icon } from '@iconify/vue'
import { useToast } from 'vue-toastification'
import Breadcrumb from '@/components/Breadcrumb.vue'
import QRScannerModal from '@/components/QRScannerModal.vue'
import { errorMessage, formatDate, formatMoney } from '@/services/api/productAPI.js'
import phieuDoiTraAPI from '@/services/api/phieuDoiTraAPI.js'

const toast = useToast()

const showQRScannerModal = ref(false)
const invoiceCode = ref('')
const preview = ref(null)
const previewLoading = ref(false)
const requestType = ref('TRA_HANG')
const requestReason = ref('')
const selectedLines = ref({})
const ticketStatus = ref('')
const tickets = ref([])
const ticketsLoading = ref(false)
const selectedTicketId = ref(null)
const ticketKind = ref('')
const ticketKeyword = ref('')
const showPosCreate = ref(false)
const ticketBusy = ref(false)
const rejectReason = ref('')
const evidenceRequestReason = ref('')
const handoffInstructions = ref('')
const refundMethod = ref('TIEN_MAT')
const extraPaymentMethod = ref('TIEN_MAT')

const selectedTicket = computed(() => tickets.value.find(ticket => ticket.id === selectedTicketId.value) || null)
watch(selectedTicket, (ticket) => {
  refundMethod.value = ticket?.phuongThucHoanYeuCau || ticket?.phuongThucHoan || 'TIEN_MAT'
  handoffInstructions.value = ticket?.huongDanBanGiao || ''
  evidenceRequestReason.value = ''
}, { immediate: true })
const filteredTickets = computed(() => {
  const needle = ticketKeyword.value.trim().toLocaleLowerCase('vi-VN')
  return tickets.value.filter(ticket => {
    if (ticketKind.value && ticket.loaiYeuCau !== ticketKind.value) return false
    if (ticketStatus.value && ticket.trangThai !== ticketStatus.value) return false
    if (!needle) return true
    const searchable = [ticket.ma, ticket.maHoaDon, ticket.lyDo, ...(ticket.chiTiet || []).map(line => line.tenSanPham)].join(' ').toLocaleLowerCase('vi-VN')
    return searchable.includes(needle)
  })
})
const ticketMetrics = computed(() => ({
  total: tickets.value.length,
  pending: tickets.value.filter(ticket => ['CHO_DUYET', 'CAN_BO_SUNG'].includes(ticket.trangThai)).length,
  completed: tickets.value.filter(ticket => ticket.trangThai === 'HOAN_TAT').length,
  refunded: tickets.value.reduce((sum, ticket) => sum + (ticket.daXacNhanHoanTien ? Number(ticket.tongTienHoan || 0) : 0), 0)
}))
const ticketKindCounts = computed(() => ({
  exchange: tickets.value.filter(ticket => ticket.loaiYeuCau === 'DOI_HANG').length,
  return: tickets.value.filter(ticket => ticket.loaiYeuCau === 'TRA_HANG').length
}))
const selectedTicketFinishedMessage = computed(() => {
  const ticket = selectedTicket.value
  if (!ticket) return ''
  if (ticket.trangThai === 'HOAN_TAT') return 'Cửa hàng đã hoàn tất xử lý; tồn kho được cập nhật theo tình trạng hàng.'
  if (ticket.trangThai === 'TU_CHOI') return 'Yêu cầu đã bị từ chối. Lý do được lưu trong phần chi tiết bên dưới.'
  if (ticket.trangThai === 'DA_HUY') return 'Yêu cầu đã được hủy khi còn chờ duyệt.'
  if (ticket.trangThai === 'CAN_BO_SUNG') return 'Đang chờ khách hàng bổ sung thông tin hoặc ảnh minh chứng.'
  return 'Phiếu đã kết thúc xử lý.'
})
const ticketStatusLabels = {
  CHO_DUYET: 'Chờ duyệt',
  CAN_BO_SUNG: 'Cần bổ sung',
  DA_DUYET: 'Đã duyệt',
  HOAN_TAT: 'Hoàn tất',
  TU_CHOI: 'Từ chối',
  DA_HUY: 'Đã hủy'
}
const selectedTicketStages = computed(() => {
  const ticket = selectedTicket.value
  return ticket?.lichSu || []
})
const historyActionLabel = (action) => ({
  TAO_YEU_CAU: 'Tạo yêu cầu', KIEM_TRA_HANG: 'Kiểm tra hàng', DUYET_YEU_CAU: 'Đã duyệt',
  YEU_CAU_BO_SUNG: 'Yêu cầu bổ sung', KHACH_BO_SUNG: 'Khách hàng bổ sung', TU_CHOI_YEU_CAU: 'Từ chối',
  KHACH_HUY_YEU_CAU: 'Khách hàng hủy', CAP_NHAT_BAN_GIAO: 'Cập nhật bàn giao',
  GHI_NHAN_QUYET_TOAN: 'Ghi nhận quyết toán', HOAN_TAT_YEU_CAU: 'Hoàn tất',
  'TRẠNG THÁI KHI TRIỂN KHAI NHẬT KÝ': 'Ảnh chụp trạng thái ban đầu'
}[action] || String(action || '').replaceAll('_', ' '))
const selectedTicketCount = computed(() => Object.values(selectedLines.value).filter(line => line?.selected).length)
const selectedReturnTotal = computed(() => Object.entries(selectedLines.value).reduce((sum, [id, line]) => {
  if (!line?.selected) return sum
  const source = preview.value?.sanPham?.find(item => String(item.hoaDonChiTietId) === String(id))
  return sum + Number(source?.donGiaThucMua || 0) * Number(line.soLuong || 0)
}, 0))

const loadTickets = async () => {
  ticketsLoading.value = true
  try {
    tickets.value = await phieuDoiTraAPI.list()
    if (selectedTicketId.value && !tickets.value.some(ticket => ticket.id === selectedTicketId.value)) selectedTicketId.value = null
  } catch (loadError) {
    toast.error(errorMessage(loadError, 'Không tải được danh sách phiếu đổi/trả.'))
  } finally { ticketsLoading.value = false }
}

const searchInvoiceForReturn = async (code = invoiceCode.value) => {
  const cleanCode = String(code || '').trim()
  if (!cleanCode) return toast.info('Nhập hoặc quét mã hóa đơn trước.')
  previewLoading.value = true
  preview.value = null
  selectedLines.value = {}
  try {
    preview.value = await phieuDoiTraAPI.preview(cleanCode)
    invoiceCode.value = preview.value.maHoaDon || cleanCode
    requestType.value = 'TRA_HANG'
  } catch (loadError) {
    toast.error(errorMessage(loadError, 'Không tìm thấy hóa đơn hoặc không thể kiểm tra điều kiện.'))
  } finally { previewLoading.value = false }
}

const setQrInvoice = (invoice) => {
  showQRScannerModal.value = false
  const code = invoice?.ma || invoice?.maHoaDon || invoice?.code || ''
  if (code) searchInvoiceForReturn(code)
}

const lineDraft = (id) => {
  if (!selectedLines.value[id]) selectedLines.value[id] = { selected: false, soLuong: 1, ctspMoiId: '', tinhTrangHang: '' }
  return selectedLines.value[id]
}

const createPosTicket = async () => {
  if (!preview.value?.duDieuKien) return toast.error(preview.value?.lyDoKhongDuDieuKien || 'Hóa đơn không đủ điều kiện đổi/trả.')
  if (!selectedTicketCount.value) return toast.info('Chọn ít nhất một sản phẩm.')
  if (requestReason.value.trim().length < 5) return toast.info('Lý do cần ít nhất 5 ký tự.')
  const chiTiet = Object.entries(selectedLines.value).filter(([, line]) => line?.selected).map(([id, line]) => ({
    hoaDonChiTietId: Number(id), soLuong: Number(line.soLuong), ctspMoiId: requestType.value === 'DOI_HANG' ? Number(line.ctspMoiId) || null : null,
    tinhTrangHang: line.tinhTrangHang || null
  }))
  if (chiTiet.some(line => !line.tinhTrangHang || (requestType.value === 'DOI_HANG' && !line.ctspMoiId)))
    return toast.info('Chọn tình trạng hàng và biến thể đổi cho từng dòng đã chọn.')
  ticketBusy.value = true
  try {
    const ticket = await phieuDoiTraAPI.create({ invoiceCode: preview.value.maHoaDon, loaiYeuCau: requestType.value, lyDo: requestReason.value.trim(), chiTiet })
    toast.success(`Đã tạo phiếu ${ticket.ma || ''}.`)
    preview.value = null; requestReason.value = ''; selectedLines.value = {}; showPosCreate.value = false
    await loadTickets()
    selectedTicketId.value = ticket.id
  } catch (actionError) { toast.error(errorMessage(actionError, 'Không tạo được phiếu đổi/trả.')) }
  finally { ticketBusy.value = false }
}

const runTicketAction = async (action, successText) => {
  if (!selectedTicket.value || ticketBusy.value) return
  ticketBusy.value = true
  try { await action(selectedTicket.value); toast.success(successText); await loadTickets() }
  catch (actionError) { toast.error(errorMessage(actionError, 'Không thể cập nhật phiếu.')) }
  finally { ticketBusy.value = false }
}

const saveInspection = () => runTicketAction(ticket => phieuDoiTraAPI.inspect(ticket.id, {
  ghiChu: ticket.ghiChuXuLy || '', chiTiet: (ticket.chiTiet || []).map(line => ({ id: line.id, tinhTrangHang: line.tinhTrangHang }))
}), 'Đã lưu kết quả kiểm tra hàng.')
const approveTicket = () => runTicketAction(ticket => phieuDoiTraAPI.approve(ticket.id), 'Đã duyệt phiếu đổi/trả.')
const completeTicket = () => runTicketAction(ticket => phieuDoiTraAPI.complete(ticket.id), 'Đã hoàn tất phiếu và cập nhật tồn kho.')
const saveSettlement = () => runTicketAction(ticket => phieuDoiTraAPI.settle(ticket.id, {
  daXacNhanHoanTien: Number(ticket.tongTienHoan) === 0 || Boolean(ticket.daXacNhanHoanTien),
  phuongThucHoan: Number(ticket.tongTienHoan) > 0 ? refundMethod.value : null,
  daXacNhanThuThem: Number(ticket.tongTienThuThem) === 0 || Boolean(ticket.daXacNhanThuThem),
  phuongThucThuThem: Number(ticket.tongTienThuThem) > 0 ? extraPaymentMethod.value : null,
  ghiChu: ticket.ghiChuXuLy || ''
}), 'Đã lưu xác nhận thanh toán.')
const declineTicket = () => {
  if (rejectReason.value.trim().length < 5) return toast.info('Nhập lý do từ chối tối thiểu 5 ký tự.')
  runTicketAction(ticket => phieuDoiTraAPI.reject(ticket.id, rejectReason.value.trim()), 'Đã từ chối phiếu.')
}
const askForEvidence = () => {
  if (evidenceRequestReason.value.trim().length < 5) return toast.info('Nêu rõ nội dung cần bổ sung (tối thiểu 5 ký tự).')
  runTicketAction(ticket => phieuDoiTraAPI.requestEvidence(ticket.id, evidenceRequestReason.value.trim()), 'Đã gửi yêu cầu bổ sung cho khách hàng.')
}
const saveHandoff = () => {
  if (handoffInstructions.value.trim().length < 5) return toast.info('Nhập hướng dẫn bàn giao tối thiểu 5 ký tự.')
  runTicketAction(ticket => phieuDoiTraAPI.updateHandoff(ticket.id, handoffInstructions.value.trim()), 'Đã cập nhật hướng dẫn bàn giao cho khách hàng.')
}

const partialPageStats = computed(() => [
  { icon: 'solar:documents-bold', value: number(ticketMetrics.value.total), label: 'Tổng phiếu' },
  { icon: 'solar:clock-circle-bold', value: number(ticketMetrics.value.pending), label: 'Chờ duyệt' },
  { icon: 'solar:check-circle-bold', value: number(ticketMetrics.value.completed), label: 'Hoàn tất' },
  { icon: 'solar:wallet-money-bold', value: formatMoney(ticketMetrics.value.refunded), label: 'Đã ghi nhận hoàn tiền' }
])
const partialBreadcrumbActions = computed(() => [{
  label: showPosCreate.value ? 'Đóng tạo phiếu' : 'Xử lý tại quầy',
  icon: showPosCreate.value ? 'solar:close-circle-linear' : 'solar:add-circle-linear',
  type: 'primary',
  handler: () => { showPosCreate.value = !showPosCreate.value }
}])

const number = (value) => (Number(value) || 0).toLocaleString('vi-VN')
onMounted(loadTickets)
</script>

<template>
  <div class="returns-page">
    <section class="partial-returns">
      <Breadcrumb
        :actions="partialBreadcrumbActions"
        :show-page-info="true"
        page-title="Đổi và trả hàng"
        page-title-accent="trả hàng"
        page-description="Tiếp nhận, duyệt và xử lý phiếu — danh sách tối đa 100 phiếu gần nhất; tồn kho chỉ cập nhật khi hoàn tất."
        page-icon="solar:undo-left-round-outline"
        :page-stats="partialPageStats"
      />

      <section v-if="showPosCreate" class="returns-panel pos-return-create">
        <div class="partial-card-title"><div><span class="partial-eyebrow">TẠI QUẦY · POS</span><h2>Tạo phiếu đổi / trả</h2></div><button class="returns-button secondary" type="button" @click="showQRScannerModal = true"><Icon icon="solar:qr-code-linear"/> Quét QR hóa đơn</button></div>
        <form class="invoice-lookup" @submit.prevent="searchInvoiceForReturn()">
          <input v-model="invoiceCode" placeholder="Nhập mã hóa đơn đã hoàn tất" aria-label="Mã hóa đơn" />
          <button class="returns-button" type="submit" :disabled="previewLoading">{{ previewLoading ? 'Đang tra cứu…' : 'Tra cứu hóa đơn' }}</button>
        </form>
        <p v-if="preview && !preview.duDieuKien" class="partial-warning" role="alert">{{ preview.lyDoKhongDuDieuKien }}</p>
        <div v-if="preview" class="invoice-preview">
          <div class="invoice-preview-head"><div><strong>{{ preview.maHoaDon }}</strong><span>{{ preview.tenKhachHang || 'Khách lẻ' }} · {{ preview.nguonTao }}</span></div><span :class="['returns-status', preview.duDieuKien ? 'done' : 'pending']">{{ preview.duDieuKien ? 'Đủ điều kiện' : 'Không đủ điều kiện' }}</span></div>
          <div class="invoice-preview-meta">Hạn đổi/trả: {{ preview.hanDoiTra ? formatDate(preview.hanDoiTra, true) : 'Không xác định' }} · Chỉ hoàn tiền hàng, không hoàn phí vận chuyển.</div>
          <div class="return-line-list">
            <article v-for="item in preview.sanPham" :key="item.hoaDonChiTietId" class="return-line">
              <label class="return-line-check"><input v-model="lineDraft(item.hoaDonChiTietId).selected" type="checkbox" :disabled="!preview.duDieuKien || item.loaiTru || item.soLuongConDuocTra < 1"/><span></span></label>
              <div class="return-line-main"><strong>{{ item.tenSanPham }}</strong><small>{{ item.maCtsp }} · {{ item.mauSac }} / {{ item.kichCo }} · Đã mua {{ item.soLuongMua }}, còn được trả {{ item.soLuongConDuocTra }}</small>
                <div v-if="lineDraft(item.hoaDonChiTietId).selected" class="return-line-fields">
                  <label>Số lượng <input v-model.number="lineDraft(item.hoaDonChiTietId).soLuong" type="number" min="1" :max="item.soLuongConDuocTra"/></label>
                  <label>Tình trạng <select v-model="lineDraft(item.hoaDonChiTietId).tinhTrangHang"><option value="">Chọn</option><option value="DAT_CHUAN">Đạt chuẩn · nhập lại kho</option><option value="HANG_LOI">Hàng lỗi</option></select></label>
                  <label v-if="requestType === 'DOI_HANG'">Biến thể đổi <select v-model="lineDraft(item.hoaDonChiTietId).ctspMoiId"><option value="">Chọn màu / size</option><option v-for="variant in item.cacBienTheDoi" :key="variant.id" :value="variant.id" :disabled="Number(variant.tonKho) < Number(lineDraft(item.hoaDonChiTietId).soLuong)">{{ variant.mauSac }} / {{ variant.kichCo }} · còn {{ variant.tonKho }} · {{ formatMoney(variant.gia) }}</option></select></label>
                </div>
              </div>
              <div class="return-line-price"><strong>{{ formatMoney(item.donGiaThucMua) }}</strong><small>{{ item.loaiTru ? 'Không áp dụng đổi/trả' : `Còn ${item.soLuongConDuocTra} có thể xử lý` }}</small></div>
            </article>
          </div>
          <div class="create-ticket-fields">
            <label>Hình thức <select v-model="requestType"><option value="TRA_HANG">Trả hàng · hoàn tiền</option><option value="DOI_HANG">Đổi màu / size cùng sản phẩm</option></select></label>
            <label class="reason-field">Lý do <textarea v-model="requestReason" rows="2" placeholder="Ghi rõ lý do đổi/trả (ít nhất 5 ký tự)"></textarea></label>
            <div class="return-estimate"><span>{{ selectedTicketCount }} dòng đã chọn</span><strong>Giá trị hàng chọn: {{ formatMoney(selectedReturnTotal) }}</strong><small>Tiền hoàn / phần chênh lệch đổi sẽ được tính chính xác theo giá và voucher hàng hóa ở backend.</small></div>
            <button class="returns-button" type="button" :disabled="ticketBusy || !preview.duDieuKien" @click="createPosTicket">{{ ticketBusy ? 'Đang tạo…' : 'Tạo phiếu chờ duyệt' }}</button>
          </div>
        </div>
      </section>

      <section class="returns-panel partial-ticket-panel">
        <div class="ticket-list-heading"><div><span class="partial-eyebrow">DANH SÁCH PHIẾU</span><h2>Yêu cầu đổi / trả</h2></div><button class="returns-button secondary" type="button" :disabled="ticketsLoading" @click="loadTickets"><Icon icon="solar:refresh-linear"/> Làm mới</button></div>
        <div class="ticket-list-toolbar">
          <div class="ticket-kind-tabs" role="tablist" aria-label="Lọc loại yêu cầu">
            <button :class="{ active: ticketKind === '' }" role="tab" :aria-selected="ticketKind === ''" @click="ticketKind = ''">Tất cả <span>{{ number(ticketMetrics.total) }}</span></button>
            <button :class="{ active: ticketKind === 'DOI_HANG' }" role="tab" :aria-selected="ticketKind === 'DOI_HANG'" @click="ticketKind = 'DOI_HANG'">Đổi hàng <span>{{ number(ticketKindCounts.exchange) }}</span></button>
            <button :class="{ active: ticketKind === 'TRA_HANG' }" role="tab" :aria-selected="ticketKind === 'TRA_HANG'" @click="ticketKind = 'TRA_HANG'">Trả hàng <span>{{ number(ticketKindCounts.return) }}</span></button>
          </div>
          <div class="ticket-list-filters">
            <label class="status-filter"><span class="sr-only">Lọc trạng thái</span><select v-model="ticketStatus"><option value="">Tất cả trạng thái</option><option value="CHO_DUYET">Chờ duyệt</option><option value="CAN_BO_SUNG">Cần bổ sung</option><option value="DA_DUYET">Đã duyệt</option><option value="HOAN_TAT">Hoàn tất</option><option value="TU_CHOI">Từ chối</option><option value="DA_HUY">Đã hủy</option></select></label>
            <label class="ticket-search"><Icon icon="solar:magnifer-linear"/><input v-model="ticketKeyword" type="search" placeholder="Mã phiếu, mã hóa đơn, sản phẩm…" aria-label="Tìm phiếu đổi trả"/></label>
          </div>
        </div>
        <p v-if="ticketsLoading" class="returns-empty">Đang tải phiếu…</p>
        <p v-else-if="tickets.length === 0" class="returns-empty">Chưa có phiếu đổi/trả.</p>
        <p v-else-if="filteredTickets.length === 0" class="returns-empty">Không tìm thấy phiếu phù hợp bộ lọc.</p>
        <div v-else class="returns-table-wrap ticket-table-wrap">
          <table class="returns-table ticket-table">
            <thead><tr><th>Yêu cầu / Đơn</th><th>Loại yêu cầu</th><th>Sản phẩm</th><th>Nguồn</th><th>Hoàn / thu thêm</th><th>Trạng thái</th><th>Ngày tạo</th><th class="action-cell">Thao tác</th></tr></thead>
            <tbody>
              <tr v-for="ticket in filteredTickets" :key="ticket.id" :class="{ 'is-selected': selectedTicketId === ticket.id }" @click="selectedTicketId = ticket.id">
                <td><strong>{{ ticket.ma }}</strong><small>{{ ticket.maHoaDon }}</small></td>
                <td>{{ ticket.loaiYeuCau === 'DOI_HANG' ? 'Đổi hàng' : 'Trả hàng' }}</td>
                <td class="ticket-product-cell"><strong>{{ ticket.chiTiet?.[0]?.tenSanPham || 'Sản phẩm' }}</strong><small>{{ ticket.chiTiet?.[0]?.mauSacCu || '—' }} · {{ ticket.chiTiet?.[0]?.kichCoCu || '—' }} × {{ ticket.chiTiet?.[0]?.soLuongTra || 0 }}<template v-if="ticket.chiTiet?.length > 1"> · +{{ ticket.chiTiet.length - 1 }} sản phẩm</template></small></td>
                <td><span class="ticket-source">{{ ticket.nguonTao === 'ONLINE' ? 'Online' : 'Tại quầy' }}</span></td>
                <td><strong>{{ formatMoney(ticket.tongTienHoan) }}</strong><small v-if="Number(ticket.tongTienThuThem) > 0">Thu thêm {{ formatMoney(ticket.tongTienThuThem) }}</small></td>
                <td><span :class="['returns-status', ticket.trangThai === 'HOAN_TAT' ? 'done' : ['CHO_DUYET', 'CAN_BO_SUNG'].includes(ticket.trangThai) ? 'pending' : ['TU_CHOI', 'DA_HUY'].includes(ticket.trangThai) ? 'closed' : 'approved']">{{ ticketStatusLabels[ticket.trangThai] || ticket.trangThai }}</span></td>
                <td>{{ formatDate(ticket.ngayTao, true) }}</td>
                <td class="action-cell"><button class="returns-button secondary ticket-view-button" type="button" @click.stop="selectedTicketId = ticket.id"><Icon icon="solar:eye-linear"/> Xem xử lý</button></td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-if="tickets.length >= 100" class="ticket-list-note">Đang hiển thị tối đa 100 phiếu gần nhất. Dùng bộ lọc và tìm kiếm để thu hẹp danh sách.</p>
      </section>

      <div v-if="selectedTicket" class="ticket-detail-backdrop" @click.self="selectedTicketId = null">
        <aside class="ticket-workflow" role="dialog" aria-modal="true" aria-label="Chi tiết phiếu đổi trả" @click.stop>
          <div class="partial-card-title">
            <div><span class="partial-eyebrow">{{ selectedTicket.ma }}</span><h3>{{ selectedTicket.maHoaDon }} · {{ selectedTicket.nguonTao }}</h3></div>
            <button class="ticket-detail-close" type="button" aria-label="Đóng chi tiết phiếu" @click="selectedTicketId = null"><Icon icon="solar:close-circle-linear" /></button>
          </div>
          <section class="ticket-status-detail" aria-label="Tiến trình phiếu đổi trả">
            <div class="ticket-status-detail__heading"><div><span>TRẠNG THÁI PHIẾU</span><strong>{{ ticketStatusLabels[selectedTicket.trangThai] || selectedTicket.trangThai }}</strong></div><span :class="['returns-status', selectedTicket.trangThai === 'HOAN_TAT' ? 'done' : ['CHO_DUYET', 'CAN_BO_SUNG'].includes(selectedTicket.trangThai) ? 'pending' : ['TU_CHOI', 'DA_HUY'].includes(selectedTicket.trangThai) ? 'closed' : 'approved']">{{ ticketStatusLabels[selectedTicket.trangThai] || selectedTicket.trangThai }}</span></div>
            <h4 class="ticket-history-heading">Nhật ký xử lý</h4>
            <ol class="ticket-status-timeline">
              <li v-for="(event, index) in selectedTicketStages" :key="event.id" :class="{ 'is-current': index === selectedTicketStages.length - 1 }">
                <span class="ticket-status-timeline__marker">{{ index + 1 }}</span>
                <div><strong>{{ historyActionLabel(event.hanhDong) }}</strong><small>{{ formatDate(event.thoiGian, true) }}<template v-if="event.tenNhanVien"> · {{ event.tenNhanVien }}</template></small><p>{{ event.noiDungKhachHang }}</p><small v-if="event.trangThaiCu !== event.trangThaiMoi">{{ ticketStatusLabels[event.trangThaiCu] || event.trangThaiCu || '—' }} → {{ ticketStatusLabels[event.trangThaiMoi] || event.trangThaiMoi }}</small></div>
              </li>
            </ol>
            <div class="ticket-date-meta"><span><small>Ngày tạo</small><strong>{{ formatDate(selectedTicket.ngayTao, true) }}</strong></span><span><small>Cập nhật gần nhất</small><strong>{{ formatDate(selectedTicket.ngayCapNhat, true) }}</strong></span><span v-if="selectedTicket.ngayHoanTat"><small>Hoàn tất</small><strong>{{ formatDate(selectedTicket.ngayHoanTat, true) }}</strong></span><span v-if="selectedTicket.tenNhanVienXuLy"><small>Nhân viên xử lý gần nhất</small><strong>{{ selectedTicket.tenNhanVienXuLy }}</strong></span></div>
          </section>
          <div v-if="selectedTicket.trangThai === 'CHO_DUYET'" class="ticket-inspection">
            <label v-for="line in selectedTicket.chiTiet" :key="line.id" class="ticket-inspection-line"><span>{{ line.tenSanPham }} · {{ line.mauSacCu }} / {{ line.kichCoCu }} × {{ line.soLuongTra }}</span><select v-model="line.tinhTrangHang"><option value="">Chọn tình trạng</option><option value="DAT_CHUAN">Đạt chuẩn · nhập kho</option><option value="HANG_LOI">Hàng lỗi</option></select></label>
            <textarea v-model="selectedTicket.ghiChuXuLy" rows="2" placeholder="Ghi chú kiểm tra (không bắt buộc)"></textarea>
            <div class="workflow-actions"><button class="returns-button secondary" :disabled="ticketBusy" @click="saveInspection">Lưu kiểm tra</button><button class="returns-button success" :disabled="ticketBusy || selectedTicket.chiTiet.some(line => !line.tinhTrangHang)" @click="approveTicket">Duyệt phiếu</button><input v-model="evidenceRequestReason" placeholder="Nội dung cần khách bổ sung"/><button class="returns-button secondary" :disabled="ticketBusy || evidenceRequestReason.trim().length < 5" @click="askForEvidence">Yêu cầu bổ sung</button><input v-model="rejectReason" placeholder="Lý do từ chối"/><button class="returns-button danger" :disabled="ticketBusy || rejectReason.trim().length < 5" @click="declineTicket">Từ chối</button></div>
          </div>
          <div v-else-if="selectedTicket.trangThai === 'CAN_BO_SUNG'" class="ticket-settlement"><p>Đang chờ khách bổ sung. Khi phản hồi được gửi, phiếu tự trở về hàng đợi chờ duyệt.</p><div class="workflow-actions"><input v-model="rejectReason" placeholder="Lý do từ chối nếu không thể tiếp tục"/><button class="returns-button danger" :disabled="ticketBusy || rejectReason.trim().length < 5" @click="declineTicket">Từ chối yêu cầu</button></div></div>
          <div v-else-if="selectedTicket.trangThai === 'DA_DUYET'" class="ticket-settlement">
            <p>Chỉ đánh dấu xác nhận sau khi đã thực hiện hoàn tiền / thu thêm ngoài hệ thống.</p>
            <label v-if="selectedTicket.nguonTao === 'ONLINE'" class="handoff-instructions">Hướng dẫn bàn giao cho khách<textarea v-model="handoffInstructions" rows="2" maxlength="1000" placeholder="Ví dụ: gửi sản phẩm qua đơn vị vận chuyển..., mã gửi hàng..."/><button class="returns-button secondary" :disabled="ticketBusy || handoffInstructions.trim().length < 5" @click="saveHandoff">Lưu hướng dẫn bàn giao</button><small v-if="selectedTicket.huongDanBanGiao">Đã lưu; khách hàng có thể xem trong lịch sử yêu cầu.</small><small v-else>Hãy lưu hướng dẫn bàn giao trước khi hoàn tất phiếu online.</small></label>
            <label v-if="Number(selectedTicket.tongTienHoan) > 0" class="settlement-check"><input v-model="selectedTicket.daXacNhanHoanTien" type="checkbox"/> Đã hoàn {{ formatMoney(selectedTicket.tongTienHoan) }}<select v-model="refundMethod"><option value="TIEN_MAT">Tiền mặt</option><option value="CHUYEN_KHOAN">Chuyển khoản</option><option value="THE">Thẻ</option></select></label>
            <label v-if="Number(selectedTicket.tongTienThuThem) > 0" class="settlement-check"><input v-model="selectedTicket.daXacNhanThuThem" type="checkbox"/> Đã thu thêm {{ formatMoney(selectedTicket.tongTienThuThem) }}<select v-model="extraPaymentMethod"><option value="TIEN_MAT">Tiền mặt</option><option value="CHUYEN_KHOAN">Chuyển khoản</option><option value="THE">Thẻ</option></select></label>
            <div class="workflow-actions"><button class="returns-button secondary" :disabled="ticketBusy" @click="saveSettlement">Lưu xác nhận tiền</button><button class="returns-button success" :disabled="ticketBusy || !selectedTicket.daXacNhanHoanTien || !selectedTicket.daXacNhanThuThem || (selectedTicket.nguonTao === 'ONLINE' && !selectedTicket.huongDanBanGiao)" @click="completeTicket">Hoàn tất · cập nhật kho</button></div>
          </div>
          <p v-else :class="['workflow-finished', { 'is-closed': ['TU_CHOI', 'DA_HUY'].includes(selectedTicket.trangThai) }]">{{ selectedTicketFinishedMessage }}</p>
          <section class="ticket-record-details" aria-label="Chi tiết yêu cầu đổi trả">
            <div class="ticket-record-details__facts">
              <div><small>Loại yêu cầu</small><strong>{{ selectedTicket.loaiYeuCau === 'DOI_HANG' ? 'Đổi hàng' : 'Trả hàng' }}</strong></div>
              <div><small>Nguồn tạo</small><strong>{{ selectedTicket.nguonTao === 'ONLINE' ? 'Khách gửi trực tuyến' : 'Nhân viên tại quầy' }}</strong></div>
              <div><small>Lý do khách hàng</small><strong>{{ selectedTicket.lyDo || '—' }}</strong></div>
              <div v-if="selectedTicket.phuongThucHoanYeuCau"><small>Phương thức khách mong muốn</small><strong>{{ { CHUYEN_KHOAN: 'Chuyển khoản', TIEN_MAT: 'Tiền mặt', THE: 'Thẻ', VNPAY: 'VNPay' }[selectedTicket.phuongThucHoanYeuCau] || selectedTicket.phuongThucHoanYeuCau }}</strong></div>
              <div><small>Ghi chú xử lý</small><strong>{{ selectedTicket.ghiChuXuLy || 'Chưa có ghi chú' }}</strong></div>
            </div>
            <h4>Sản phẩm trong phiếu</h4>
            <div class="ticket-record-lines">
              <article v-for="line in selectedTicket.chiTiet" :key="line.id">
                <div><strong>{{ line.tenSanPham }}</strong><small>{{ line.maCtspCu }} · {{ line.mauSacCu || 'Không rõ màu' }} / {{ line.kichCoCu || 'Không rõ size' }} · SL {{ line.soLuongTra }}</small><small v-if="line.ctspMoiId">Đổi sang: {{ line.mauSacMoi || '—' }} / {{ line.kichCoMoi || '—' }}</small></div>
                <div><span :class="['returns-status', line.tinhTrangHang === 'DAT_CHUAN' ? 'done' : line.tinhTrangHang === 'HANG_LOI' ? 'closed' : 'pending']">{{ line.tinhTrangHang === 'DAT_CHUAN' ? 'Đạt chuẩn' : line.tinhTrangHang === 'HANG_LOI' ? 'Hàng lỗi' : 'Chưa kiểm tra' }}</span><strong>{{ formatMoney(Number(line.donGiaHoan || 0) * Number(line.soLuongTra || 0)) }}</strong></div>
              </article>
            </div>
            <div class="ticket-settlement-summary"><span>Tiền hoàn <strong>{{ formatMoney(selectedTicket.tongTienHoan) }}</strong><small>{{ Number(selectedTicket.tongTienHoan) > 0 ? `${selectedTicket.daXacNhanHoanTien ? 'Đã xác nhận ghi nhận' : 'Chưa xác nhận'}${selectedTicket.phuongThucHoan ? ` · ${selectedTicket.phuongThucHoan}` : ''}` : 'Không phát sinh' }}</small></span><span>Thu thêm <strong>{{ formatMoney(selectedTicket.tongTienThuThem) }}</strong><small>{{ Number(selectedTicket.tongTienThuThem) > 0 ? `${selectedTicket.daXacNhanThuThem ? 'Đã xác nhận ghi nhận' : 'Chưa xác nhận'}${selectedTicket.phuongThucThuThem ? ` · ${selectedTicket.phuongThucThuThem}` : ''}` : 'Không phát sinh' }}</small></span></div>
            <p class="ticket-history-note">Xác nhận hoàn tiền/thu thêm chỉ là ghi nhận thao tác của cửa hàng; màn hình này không tự thực hiện giao dịch tài chính.</p>
          </section>
          <div v-if="selectedTicket.anhMinhChung?.length" class="proof-list"><a v-for="(proof, index) in selectedTicket.anhMinhChung" :key="proof" :href="proof.startsWith('http') ? proof : 'http://localhost:8085' + proof" target="_blank" rel="noreferrer">Ảnh minh chứng {{ index + 1 }}</a></div>
        </aside>
      </div>
    </section>

    <QRScannerModal
      :is-visible="showQRScannerModal"
      :navigate-on-found="false"
      @close="showQRScannerModal = false"
      @invoice-found="setQrInvoice"
    />
  </div>
</template>

<style scoped>
.returns-page { display: grid; gap: 20px; color: #1c1917; font: 400 16px/1.55 var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); }
.partial-returns { display:grid; gap:20px; }
.partial-returns > :deep(.breadcrumb-container) { margin-bottom:0; }
.partial-heading,.partial-card-title { display:flex; align-items:center; justify-content:space-between; gap:16px; }
.partial-heading h1 { margin:3px 0 5px; font:500 clamp(1.9rem,2.5vw,2.25rem)/1.15 var(--striker-font-display,'Playfair Display',Georgia,serif); letter-spacing:-.025em; }
.partial-heading p { margin:0; color:#756c65; }
.partial-eyebrow { color:#a8372a; font-size:.72rem; font-weight:800; letter-spacing:.14em; text-transform:uppercase; }
.partial-card-title { padding:18px 20px; border-bottom:1px solid #e8e3de; }
.partial-card-title h2,.partial-card-title h3 { margin:2px 0 0; font:500 1.3rem/1.3 var(--striker-font-display,'Playfair Display',Georgia,serif); }
.status-filter { display:grid; gap:4px; color:#756c65; font-size:.82rem; }
.status-filter select,.invoice-lookup input,.create-ticket-fields select,.create-ticket-fields textarea,.return-line-fields select,.return-line-fields input,.ticket-inspection select,.ticket-inspection textarea,.ticket-workflow input,.ticket-workflow select { min-width:0; padding:10px 12px; border:1px solid #ded8d2; border-radius:8px; background:#fff; color:#302b27; font:inherit; }
.pos-return-create { padding-bottom:16px; }
.invoice-lookup { display:flex; gap:8px; margin:16px 20px 0; }
.invoice-lookup input { flex:1; }
.invoice-lookup .returns-button,.create-ticket-fields>.returns-button { background:#1c1917; color:#fff; }
.partial-warning { margin:14px 20px 0; padding:10px 12px; border:1px solid #eed1cb; border-radius:8px; background:#fff4f2; color:#a8372a; }
.invoice-preview { margin:16px 20px 0; border:1px solid #e8e3de; border-radius:10px; overflow:hidden; }
.invoice-preview-head { display:flex; justify-content:space-between; align-items:center; gap:12px; padding:14px; background:#fbfaf8; }
.invoice-preview-head>div { display:grid; gap:3px; }
.invoice-preview-head>div span,.invoice-preview-meta { color:#756c65; font-size:.86rem; }
.invoice-preview-meta { padding:10px 14px; border-bottom:1px solid #eee9e4; }
.return-line-list { display:grid; }
.return-line { display:grid; grid-template-columns:24px minmax(0,1fr) auto; gap:12px; align-items:start; padding:14px; border-bottom:1px solid #eee9e4; }
.return-line-check { padding-top:3px; }
.return-line-check input { width:17px; height:17px; accent-color:#a8372a; }
.return-line-main { display:grid; gap:4px; min-width:0; }
.return-line-main>small,.return-line-price small { color:#8b8178; }
.return-line-price { display:grid; gap:3px; text-align:right; white-space:nowrap; }
.return-line-price strong { color:#a8372a; }
.return-line-price small { max-width:180px; white-space:normal; font-size:.75rem; }
.return-line-fields { display:flex; flex-wrap:wrap; gap:8px; margin-top:8px; }
.return-line-fields label,.create-ticket-fields label { display:grid; gap:4px; color:#756c65; font-size:.8rem; }
.return-line-fields input { width:92px; }
.return-line-fields select { max-width:290px; }
.create-ticket-fields { display:grid; grid-template-columns:minmax(190px,.45fr) minmax(220px,1fr) auto; align-items:end; gap:12px; padding:14px; }
.create-ticket-fields .reason-field { grid-column:span 2; }
.return-estimate { display:grid; gap:2px; color:#756c65; font-size:.86rem; }
.return-estimate strong { color:#1c1917; }
.return-estimate small { max-width:360px; color:#8b8178; }
.partial-ticket-panel { padding-bottom:16px; }
.partial-ticket-list { display:grid; grid-template-columns:repeat(auto-fit,minmax(280px,1fr)); gap:10px; padding:14px; }
.partial-ticket { padding:13px; border:1px solid #e8e3de; border-radius:10px; cursor:pointer; }
.partial-ticket.selected { border-color:#a8372a; box-shadow:0 0 0 2px rgb(168 55 42 / 10%); }
.partial-ticket-row { display:flex; justify-content:space-between; gap:12px; }
.partial-ticket-row>div { display:grid; gap:3px; }
.partial-ticket-row small,.partial-ticket-lines { color:#756c65; font-size:.82rem; }
.partial-ticket-lines { display:grid; gap:3px; margin-top:10px; }
.partial-ticket-money { display:flex; gap:14px; margin-top:10px; color:#a8372a; font-weight:700; font-size:.88rem; }
.returns-status.approved { background:#dbeafe; color:#1d4ed8; }
.returns-status.closed { background:#fee2e2; color:#b42318; }
.ticket-detail-backdrop { position:fixed; inset:0; z-index:1600; display:flex; justify-content:flex-end; padding:16px; background:rgb(28 25 23 / 42%); backdrop-filter:blur(3px); }
.ticket-workflow { width:min(760px,100%); max-height:100%; margin:0; padding:0 0 12px; overflow:auto; border:1px solid #e2ddd7; border-radius:12px; background:#fff; box-shadow:0 20px 60px rgb(28 25 23 / 20%); }
.ticket-workflow > .partial-card-title { position:sticky; top:0; z-index:2; background:#fff; }
.ticket-detail-close { display:grid; width:38px; height:38px; flex:none; place-items:center; border:1px solid #e8e3de; border-radius:8px; background:#fff; color:#756c65; cursor:pointer; }
.ticket-detail-close:hover { border-color:#e7c2bc; background:#fff7f5; color:#a8372a; }
.ticket-detail-close :deep(svg) { width:19px; height:19px; }
.ticket-status-detail { padding:16px 18px; border-bottom:1px solid #e8e3de; background:#fff; }
.ticket-status-detail__heading { display:flex; align-items:center; justify-content:space-between; gap:14px; }
.ticket-status-detail__heading > div { display:grid; gap:3px; }
.ticket-status-detail__heading > div span,.ticket-date-meta small,.ticket-record-details__facts small { color:#756c65; font-size:.78rem; }
.ticket-status-detail__heading > div strong { font-size:1.05rem; }
.ticket-history-heading { margin:16px 0 -8px; font-size:.9rem; }
.ticket-status-timeline { display:grid; grid-template-columns:1fr; gap:8px; max-height:280px; overflow:auto; padding:0 4px 0 0; margin:14px 0; list-style:none; }
.ticket-status-timeline li { display:grid; grid-template-columns:30px minmax(0,1fr); align-content:start; gap:9px; padding:10px 12px; border:1px solid #e8e3de; border-radius:9px; color:#756c65; background:#fbfaf8; }
.ticket-status-timeline li.is-current { border-color:#d7e5fb; color:#1d4ed8; background:#f3f7ff; }
.ticket-status-timeline__marker { display:grid; width:28px; height:28px; place-items:center; border-radius:50%; background:#e8e3de; font-size:.8rem; font-weight:800; }
.ticket-status-timeline li.is-current .ticket-status-timeline__marker { color:white; background:#2563eb; }
.ticket-status-timeline strong { font-size:.92rem; }
.ticket-status-timeline li small { display:block; margin-top:3px; color:#756c65; font-size:.76rem; }
.ticket-status-timeline p { margin:4px 0 0; color:#756c65; font-size:.82rem; line-height:1.45; }
.ticket-date-meta { display:flex; flex-wrap:wrap; gap:12px 24px; }
.ticket-date-meta span { display:grid; gap:2px; }
.ticket-date-meta strong { font-size:.86rem; }
.ticket-history-note { margin:12px 0 0; color:#756c65; font-size:.82rem; line-height:1.5; }
.ticket-record-details { display:grid; gap:12px; padding:16px 18px; border-top:1px solid #e8e3de; }
.ticket-record-details h4 { margin:2px 0 0; font-size:1rem; }
.ticket-record-details__facts { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:12px; }
.ticket-record-details__facts > div { display:grid; gap:3px; min-width:0; }
.ticket-record-details__facts strong { font-size:.92rem; font-weight:600; overflow-wrap:anywhere; }
.ticket-record-lines { display:grid; border:1px solid #e8e3de; border-radius:8px; background:white; }
.ticket-record-lines article { display:flex; justify-content:space-between; align-items:center; gap:14px; padding:12px; border-bottom:1px solid #eee9e4; }
.ticket-record-lines article:last-child { border-bottom:0; }
.ticket-record-lines article > div:first-child { display:grid; gap:3px; min-width:0; }
.ticket-record-lines article > div:first-child small { color:#756c65; font-size:.82rem; }
.ticket-record-lines article > div:last-child { display:grid; justify-items:end; gap:7px; white-space:nowrap; }
.ticket-record-lines article > div:last-child > strong { color:#a8372a; font-size:.9rem; }
.ticket-settlement-summary { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:12px; }
.ticket-settlement-summary > span { display:grid; gap:4px; padding:12px; border:1px solid #e8e3de; border-radius:8px; background:white; color:#756c65; font-size:.86rem; }
.ticket-settlement-summary strong { color:#1c1917; font-size:1rem; }
.ticket-settlement-summary small { color:#756c65; font-size:.78rem; }
.ticket-inspection,.ticket-settlement { display:grid; gap:10px; padding:14px 18px; border-bottom:1px solid #e8e3de; }
.ticket-inspection-line { display:grid; grid-template-columns:minmax(0,1fr) minmax(190px,.4fr); align-items:center; gap:12px; padding:9px 0; border-bottom:1px solid #e8e3de; }
.workflow-actions { display:flex; align-items:center; flex-wrap:wrap; gap:8px; }
.workflow-actions input { flex:1; }
.handoff-instructions { display:grid; gap:8px; padding:12px; border:1px solid #e8e3de; border-radius:8px; background:white; }
.handoff-instructions textarea { width:100%; padding:10px; border:1px solid #d6d3d1; border-radius:7px; font:inherit; resize:vertical; }
.handoff-instructions small { color:#16845f; }
.settlement-check { display:flex; align-items:center; flex-wrap:wrap; gap:10px; padding:10px; border:1px solid #e8e3de; border-radius:8px; background:#fff; }
.settlement-check input[type=checkbox] { width:17px; height:17px; accent-color:#16845f; }
.settlement-check select { margin-left:auto; }
.ticket-settlement p,.workflow-finished { margin:0; color:#756c65; }
.proof-list { display:flex; flex-wrap:wrap; gap:10px; margin-top:12px; padding:0 18px 12px; }
.proof-list a { color:#a8372a; text-decoration:underline; }
.returns-metrics { display: grid; grid-template-columns: repeat(3,minmax(0,1fr)); gap: 14px; }
.returns-metric { display: flex; align-items: center; gap: 14px; min-height: 105px; padding: 17px; border: 1px solid #e8e3de; border-radius: 12px; background: #fff; }
.returns-metric .metric-icon { display:grid; place-items:center; width:44px; height:44px; flex:none; border:1px solid #eee8e2; border-radius:50%; background:#f8f6f3; color:#a8372a; }
.returns-metric .metric-icon :deep(svg) { width:21px; height:21px; }
.returns-metric div { display:flex; min-width:0; flex-direction:column; }
.returns-metric div > span { color:#756c65; font-size:.84rem; }
.returns-metric strong { color:#1c1917; font:500 1.6rem/1.2 var(--striker-font-display, 'Playfair Display', Georgia, serif); }
.returns-metric small { color:#958a81; font-size:.76rem; }
.returns-metric-pending .metric-icon { color:#b7791f; }
.returns-metric-complete .metric-icon { color:#13835d; }
.returns-count-note { margin:-8px 0 0; color:#8b8178; font-size:.84rem; }
.create-return-button { min-height:44px; padding:10px 16px; border-color:#1c1917; background:#1c1917; color:#fff; }
.ticket-metrics { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:14px; }
.ticket-metrics article { display:grid; align-content:center; gap:4px; min-height:104px; padding:17px 18px; border:1px solid #e8e3de; border-radius:11px; background:#fff; box-shadow:0 2px 8px rgb(28 25 23 / 3%); }
.ticket-metrics article > span { color:#756c65; font-size:14px; }
.ticket-metrics strong { color:#1c1917; font:500 1.55rem/1.25 var(--striker-font-display,'Playfair Display',Georgia,serif); }
.ticket-metrics article:last-child strong { font:600 1.15rem/1.4 var(--striker-font-ui,'Be Vietnam Pro',sans-serif); }
.ticket-metrics small { color:#8b8178; font-size:13px; line-height:1.4; }
.ticket-list-heading { display:flex; align-items:center; justify-content:space-between; gap:16px; padding:18px 20px; border-bottom:1px solid #e8e3de; }
.ticket-list-heading h2 { margin:2px 0 0; font:500 1.3rem/1.3 var(--striker-font-display,'Playfair Display',Georgia,serif); }
.ticket-list-toolbar { display:flex; align-items:center; justify-content:space-between; gap:16px; padding:14px 18px; border-bottom:1px solid #e8e3de; }
.ticket-kind-tabs { display:flex; flex-wrap:wrap; gap:7px; }
.ticket-kind-tabs button { display:inline-flex; align-items:center; gap:8px; padding:8px 12px; border:1px solid #e8e3de; border-radius:8px; background:#fff; color:#756c65; font:600 14px/1.35 var(--striker-font-ui,'Be Vietnam Pro',sans-serif); }
.ticket-kind-tabs button.active { border-color:#1c1917; background:#1c1917; color:#fff; }
.ticket-kind-tabs button span { display:inline-grid; min-width:22px; height:22px; place-items:center; border-radius:999px; background:#f3f0ed; color:#514a44; font-size:12px; }
.ticket-kind-tabs button.active span { background:rgb(255 255 255 / 17%); color:#fff; }
.ticket-list-filters { display:flex; align-items:center; gap:9px; }
.ticket-list-filters .status-filter { display:block; }
.ticket-list-filters .status-filter select { min-width:160px; }
.ticket-search { display:flex; align-items:center; gap:8px; min-width:min(360px,30vw); padding:0 11px; border:1px solid #ded8d2; border-radius:8px; color:#8b8178; background:#fff; }
.ticket-search :deep(svg) { width:17px; height:17px; flex:none; }
.ticket-search input { width:100%; min-width:0; padding:10px 0; border:0; outline:0; background:transparent; color:#302b27; font:inherit; }
.ticket-table { min-width:1120px; }
.ticket-table th,.ticket-table td { padding:13px 14px; }
.ticket-table th { white-space:nowrap; }
.ticket-table tbody tr { cursor:pointer; transition:background .15s ease; }
.ticket-table tbody tr:hover,.ticket-table tbody tr.is-selected { background:#fcf7f5; }
.ticket-table tbody tr.is-selected { box-shadow:inset 3px 0 #a8372a; }
.ticket-table td > strong,.ticket-product-cell > strong { font-weight:650; }
.ticket-product-cell { min-width:230px; }
.ticket-source { display:inline-flex; padding:5px 9px; border-radius:999px; background:#eff6ff; color:#1d4ed8; font-size:13px; font-weight:650; white-space:nowrap; }
.ticket-view-button { min-height:36px; padding:6px 10px; white-space:nowrap; }
.ticket-list-note { margin:0; padding:10px 18px 14px; color:#8b8178; font-size:13px; }
.sr-only { position:absolute; width:1px; height:1px; padding:0; margin:-1px; overflow:hidden; clip:rect(0,0,0,0); white-space:nowrap; border:0; }
.returns-notice { display: flex; gap: 12px; align-items: flex-start; padding: 16px 18px; border: 1px solid #ead7a2; border-radius: 12px; background: #fff9e9; color: #694d08; line-height: 1.55; }
.returns-notice > :deep(svg) { flex: 0 0 auto; width: 22px; height: 22px; margin-top: 1px; color:#b7791f; }
.returns-notice p { margin: 4px 0 0; color: #756c65; }
.returns-panel { overflow: hidden; border: 1px solid #e8e3de; border-radius: 12px; background: #fff; box-shadow: 0 4px 16px rgb(28 25 23 / 4%); }
.returns-toolbar { display: grid; gap: 14px; padding: 18px; border-bottom: 1px solid #e8e3de; }
.returns-tabs { display: flex; flex-wrap: wrap; gap: 8px; }
.returns-qr-button { justify-self: start; }
.returns-tabs button { padding: 10px 15px; border: 1px solid #e8e3de; border-radius: 8px; background: #f8f6f3; color: #756c65; font-weight: 650; }
.returns-tabs button.active { border-color: #1c1917; background: #1c1917; color: #fff; }
.returns-search { display: flex; gap: 8px; }
.returns-search input { min-width: 0; flex: 1; padding: 10px 12px; border: 1px solid #e0dcd7; border-radius: 8px; outline-color: #a8372a; }
.returns-button { display: inline-flex; align-items: center; justify-content: center; gap: 6px; min-height: 40px; padding: 8px 12px; border: 1px solid transparent; border-radius: 8px; font-weight: 650; white-space: nowrap; }
.returns-button:disabled { cursor: wait; opacity: .55; }
.returns-button :deep(svg) { width: 17px; height: 17px; }
.returns-button.secondary { border-color: #e0dcd7; background: #fff; color: #302b27; }
.returns-button.success { background: #16845f; color: #fff; }
.returns-button.danger { background: #fff4f2; color: #a8372a; border-color: #eed1cb; }
.returns-error { margin: 18px; padding: 14px; border-radius: 10px; background: #fff4f2; color: #a8372a; }
.returns-empty { display: grid; min-height: 190px; place-content: center; justify-items: center; gap: 10px; color: #8b8178; }
.returns-empty :deep(svg) { width: 32px; height: 32px; }
.returns-empty strong { color: #302b27; }
.returns-table-wrap { overflow-x: auto; }
.returns-table { width: 100%; min-width: 900px; border-collapse: collapse; text-align: left; }
.returns-table th, .returns-table td { padding: 14px; border-bottom: 1px solid #e8e3de; vertical-align: middle; }
.returns-table th { background: #fbfaf8; color: #8b8178; font-size: .76rem; text-transform: uppercase; letter-spacing: .06em; }
.returns-table td { color: #302b27; }
.returns-table td small { display: block; margin-top: 4px; color: #8b8178; }
.returns-status { display: inline-flex; padding: 5px 9px; border-radius: 999px; font-size: .78rem; font-weight: 700; }
.returns-status.pending { background: #fff7ed; color: #c2410c; }
.returns-status.done { background: #dcfce7; color: #15803d; }
.action-cell { text-align: right; }
.action-cell .returns-button { margin: 3px; }
.returns-pagination { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 15px 18px; color: #756c65; }
.returns-pagination > div { display: flex; align-items: center; gap: 10px; }
@media (max-width: 1200px) {
  .ticket-list-toolbar { align-items:stretch; flex-direction:column; }
  .ticket-list-filters { width:100%; }
  .ticket-search { flex:1; min-width:0; }
}

@media (max-width: 700px) {
  .partial-heading,.partial-card-title { align-items:flex-start; flex-direction:column; }
  .partial-heading .create-return-button { align-self:stretch; }
  .invoice-lookup { flex-wrap:wrap; }
  .invoice-lookup input { flex-basis:100%; }
  .return-line { grid-template-columns:22px minmax(0,1fr); }
  .return-line-price { grid-column:2; text-align:left; }
  .create-ticket-fields { grid-template-columns:1fr; }
  .create-ticket-fields .reason-field { grid-column:auto; }
  .ticket-inspection-line { grid-template-columns:1fr; }
  .returns-metrics { grid-template-columns: 1fr; }
  .ticket-metrics { grid-template-columns:repeat(2,minmax(0,1fr)); gap:9px; }
  .ticket-metrics article { min-height:92px; padding:13px; }
  .ticket-metrics article > span { font-size:13px; }
  .ticket-metrics strong { font-size:1.3rem; }
  .ticket-list-heading { align-items:flex-start; flex-direction:column; }
  .ticket-list-heading .returns-button { align-self:stretch; }
  .ticket-list-filters { align-items:stretch; flex-direction:column; }
  .ticket-list-filters .status-filter select { width:100%; }
  .ticket-search { width:100%; }
  .ticket-kind-tabs { width:100%; }
  .ticket-kind-tabs button { flex:1; justify-content:center; }
  .returns-search { flex-wrap: wrap; }
  .returns-search input { flex-basis: 100%; }
  .returns-pagination { align-items: flex-start; flex-direction: column; }
  .returns-pagination > div { width: 100%; justify-content: space-between; }
  .ticket-record-details__facts,.ticket-settlement-summary { grid-template-columns:1fr; }
  .ticket-record-lines article { align-items:flex-start; flex-direction:column; }
  .ticket-record-lines article > div:last-child { justify-items:start; }
}

/* Keep the returns workflow readable and typographically consistent. */
.returns-page { font-size:16px; line-height:1.55; }
.partial-heading p { font-size:15px; }
.partial-eyebrow { font-size:12px; letter-spacing:.12em; }
.partial-card-title h2,.partial-card-title h3 { font:500 20px/1.35 var(--striker-font-display,'Playfair Display',Georgia,serif); color:#1c1917; }
.status-filter,.return-line-fields label,.create-ticket-fields label { font-size:13px; line-height:1.45; }
.invoice-preview-head>div span,.invoice-preview-meta,.return-estimate { font-size:14px; }
.return-line-price small,.return-estimate small { font-size:13px; line-height:1.45; }
.partial-ticket-row small,.partial-ticket-lines,.ticket-status-timeline p,.ticket-history-note,
.ticket-record-details__facts small,.ticket-record-lines article > div:first-child small,
.ticket-settlement-summary small { font-size:13px; line-height:1.5; }
.partial-ticket-money { font-size:14px; }
.ticket-status-detail__heading > div span,.ticket-date-meta small,.ticket-record-details__facts small { font-size:13px; }
.ticket-status-detail__heading > div strong,.ticket-date-meta strong,.ticket-record-details__facts strong { font-size:15px; line-height:1.4; }
.ticket-status-timeline strong { font-size:15px; line-height:1.4; }
.ticket-status-timeline__marker { font-size:13px; }
.ticket-record-details h4 { font:600 16px/1.4 var(--striker-font-ui,'DM Sans',Arial,sans-serif); }
.ticket-record-lines article > div:last-child > strong,.ticket-settlement-summary strong { font-size:15px; }
.ticket-settlement-summary > span { font-size:14px; line-height:1.45; }
.workflow-finished { margin:12px 0 0; padding:12px 14px; border-left:3px solid #16845f; border-radius:6px; background:#f0fbf4; color:#17683f; font-size:14px; line-height:1.5; }
.workflow-finished.is-closed { border-left-color:#b42318; background:#fff4f2; color:#a12d24; }
.returns-table th { font-size:12px; }
.returns-status { font-size:13px; }
.returns-count-note,.returns-pagination { font-size:14px; }
.returns-metric div > span,.returns-metric small { font-size:13px; }

@media (max-width:700px) {
  .partial-card-title { gap:10px; }
  .ticket-detail-backdrop { padding:0; }
  .ticket-workflow { border:0; border-radius:0; }
  .ticket-status-detail,.ticket-record-details,.ticket-inspection,.ticket-settlement { padding:14px 12px; }
  .ticket-workflow > .partial-card-title { flex-direction:row; align-items:center; }
  .proof-list { padding:0 12px 12px; }
  .ticket-date-meta { gap:10px 16px; }
  .ticket-inspection-line { font-size:14px; }
}
</style>
