<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { customerAPI } from '@/api/customerAPI'

const props = defineProps({
  order: { type: Object, required: true }
})
const emit = defineEmits(['close', 'updated'])

const loading = ref(true)
const busy = ref(false)
const error = ref('')
const notice = ref('')
const options = ref(null)
const tickets = ref([])
const type = ref('TRA_HANG')
const reason = ref('')
const refundMethod = ref('CHUYEN_KHOAN')
const proofFiles = ref([])
const lineDrafts = reactive({})
const supplements = reactive({})

const items = computed(() => options.value?.sanPham || [])
const selectedCount = computed(() => Object.values(lineDrafts).filter(line => line?.selected).length)

const lineDraft = (id) => {
  if (!lineDrafts[id]) lineDrafts[id] = { selected: false, soLuong: 1, ctspMoiId: '' }
  return lineDrafts[id]
}

const supplementDraft = (ticketId) => {
  if (!supplements[ticketId]) supplements[ticketId] = { ghiChu: '', files: [] }
  return supplements[ticketId]
}

const errorMessage = (cause, fallback) => cause?.response?.data?.message || cause?.message || fallback
const formatDate = (value) => {
  if (!value) return 'Chưa có'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? 'Chưa có' : date.toLocaleString('vi-VN', {
    dateStyle: 'short', timeStyle: 'short', timeZone: 'Asia/Ho_Chi_Minh'
  })
}

const statusLabel = (status) => ({
  CHO_DUYET: 'Chờ cửa hàng duyệt', CAN_BO_SUNG: 'Cần bổ sung', DA_DUYET: 'Đã duyệt',
  HOAN_TAT: 'Hoàn tất', TU_CHOI: 'Từ chối', DA_HUY: 'Đã hủy'
}[status] || status || 'Chưa rõ trạng thái')

const actionLabel = (action) => ({
  TAO_YEU_CAU: 'Đã gửi yêu cầu', KIEM_TRA_HANG: 'Cửa hàng đã kiểm tra hàng',
  DUYET_YEU_CAU: 'Cửa hàng đã duyệt', YEU_CAU_BO_SUNG: 'Cửa hàng yêu cầu bổ sung',
  KHACH_BO_SUNG: 'Bạn đã gửi thông tin bổ sung', TU_CHOI_YEU_CAU: 'Yêu cầu bị từ chối',
  KHACH_HUY_YEU_CAU: 'Bạn đã hủy yêu cầu', CAP_NHAT_BAN_GIAO: 'Cửa hàng cập nhật hướng dẫn bàn giao',
  GHI_NHAN_QUYET_TOAN: 'Cửa hàng ghi nhận quyết toán', HOAN_TAT_YEU_CAU: 'Cửa hàng đã hoàn tất xử lý'
}[action] || String(action || '').replaceAll('_', ' '))

const refreshData = async () => {
  const [nextOptions, nextTickets] = await Promise.all([
    customerAPI.getReturnOptions(props.order.ma),
    customerAPI.getReturnRequests(props.order.ma)
  ])
  options.value = nextOptions
  tickets.value = Array.isArray(nextTickets) ? nextTickets : []
  emit('updated', tickets.value)
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    await refreshData()
  } catch (cause) {
    error.value = errorMessage(cause, 'Không tải được điều kiện đổi/trả.')
  } finally {
    loading.value = false
  }
}

const validateFiles = (event, maxFiles, existingCount = 0) => {
  const files = Array.from(event.target.files || [])
  const remaining = Math.max(0, maxFiles - existingCount)
  if (files.length > remaining || files.some(file => file.size > 5 * 1024 * 1024 || !['image/png', 'image/jpeg'].includes(file.type))) {
    error.value = `Chọn tối đa ${remaining} ảnh PNG/JPEG, mỗi ảnh không quá 5 MB.`
    event.target.value = ''
    return []
  }
  error.value = ''
  return files
}

const onProofChange = (event) => {
  proofFiles.value = validateFiles(event, 5)
}

const onSupplementProofChange = (ticket, event) => {
  supplementDraft(ticket.id).files = validateFiles(event, 5, ticket.anhMinhChung?.length || 0)
}

const submitRequest = async () => {
  if (!options.value?.duDieuKien) return
  if (!selectedCount.value) {
    error.value = 'Chọn ít nhất một sản phẩm.'
    return
  }
  if (reason.value.trim().length < 5) {
    error.value = 'Lý do cần ít nhất 5 ký tự.'
    return
  }
  if (!proofFiles.value.length) {
    error.value = 'Cần tải lên ít nhất một ảnh minh chứng.'
    return
  }

  const chiTiet = Object.entries(lineDrafts).filter(([, line]) => line?.selected).map(([id, line]) => ({
    hoaDonChiTietId: Number(id),
    soLuong: Number(line.soLuong),
    ctspMoiId: type.value === 'DOI_HANG' ? Number(line.ctspMoiId) || null : null
  }))
  if (chiTiet.some(line => line.soLuong < 1 || (type.value === 'DOI_HANG' && !line.ctspMoiId))) {
    error.value = 'Kiểm tra số lượng và chọn biến thể mới cho từng sản phẩm đổi.'
    return
  }

  busy.value = true
  error.value = ''
  notice.value = ''
  try {
    const anhMinhChung = await customerAPI.uploadReturnProof(proofFiles.value)
    await customerAPI.createPartialReturnRequest(props.order.ma, {
      loaiYeuCau: type.value,
      lyDo: reason.value.trim(),
      phuongThucHoanYeuCau: refundMethod.value,
      chiTiet,
      anhMinhChung
    })
    await refreshData()
    Object.keys(lineDrafts).forEach(key => delete lineDrafts[key])
    reason.value = ''
    proofFiles.value = []
    notice.value = 'Yêu cầu đã gửi. Trạng thái sẽ cập nhật tại đây sau khi cửa hàng kiểm tra.'
  } catch (cause) {
    error.value = errorMessage(cause, 'Không gửi được yêu cầu đổi/trả.')
  } finally {
    busy.value = false
  }
}

const cancelRequest = async (ticket) => {
  busy.value = true
  error.value = ''
  try {
    await customerAPI.cancelPartialReturnRequest(ticket.id)
    await refreshData()
    notice.value = 'Đã hủy yêu cầu khi phiếu còn trong giai đoạn chờ xử lý.'
  } catch (cause) {
    error.value = errorMessage(cause, 'Không thể hủy yêu cầu.')
  } finally {
    busy.value = false
  }
}

const submitSupplement = async (ticket) => {
  const draft = supplementDraft(ticket.id)
  if (draft.ghiChu.trim().length < 5 && !draft.files.length) {
    error.value = 'Nhập ít nhất 5 ký tự hoặc chọn ảnh bổ sung.'
    return
  }
  busy.value = true
  error.value = ''
  try {
    const anhMinhChung = draft.files.length ? await customerAPI.uploadReturnProof(draft.files) : []
    await customerAPI.supplementPartialReturnRequest(props.order.ma, ticket.id, {
      ghiChu: draft.ghiChu.trim(), anhMinhChung
    })
    await refreshData()
    delete supplements[ticket.id]
    notice.value = 'Đã gửi bổ sung; phiếu đã được chuyển lại cho cửa hàng kiểm tra.'
  } catch (cause) {
    error.value = errorMessage(cause, 'Không gửi được thông tin bổ sung.')
  } finally {
    busy.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="fg-return-dialog-backdrop" @click.self="emit('close')">
    <section class="fg-return-dialog" role="dialog" aria-modal="true" :aria-label="`Đổi trả đơn ${order.ma}`">
      <header class="fg-return-dialog__head">
        <div><small>ĐỔI / TRẢ TỪNG MÓN</small><h2>Đơn {{ order.ma }}</h2></div>
        <button type="button" aria-label="Đóng" @click="emit('close')">×</button>
      </header>

      <p v-if="loading" class="fg-return-dialog__muted">Đang kiểm tra điều kiện đổi/trả…</p>
      <p v-else-if="error && !options" class="fg-return-dialog__alert">{{ error }}</p>
      <template v-else-if="options">
        <p v-if="!options.duDieuKien" class="fg-return-dialog__alert">{{ options.lyDoKhongDuDieuKien }}</p>
        <p class="fg-return-dialog__muted">Hạn tiếp nhận: {{ options.hanDoiTra ? formatDate(options.hanDoiTra) : 'theo điều kiện của đơn hàng' }}. Không áp dụng cho đồ bơi và phụ kiện; phí vận chuyển không được hoàn.</p>

        <div class="fg-return-dialog__lines">
          <article v-for="item in items" :key="item.hoaDonChiTietId" class="fg-return-dialog__line">
            <label class="fg-return-dialog__check">
              <input v-model="lineDraft(item.hoaDonChiTietId).selected" type="checkbox" :disabled="!options.duDieuKien || item.loaiTru || item.soLuongConDuocTra < 1" />
              <span><strong>{{ item.tenSanPham }}</strong><small>{{ item.mauSac }} / {{ item.kichCo }} · Còn được đổi/trả {{ item.soLuongConDuocTra }} / {{ item.soLuongMua }}</small></span>
            </label>
            <div v-if="lineDraft(item.hoaDonChiTietId).selected" class="fg-return-dialog__fields">
              <label>Số lượng<input v-model.number="lineDraft(item.hoaDonChiTietId).soLuong" type="number" min="1" :max="item.soLuongConDuocTra" /></label>
              <label v-if="type === 'DOI_HANG'">Biến thể muốn đổi<select v-model="lineDraft(item.hoaDonChiTietId).ctspMoiId"><option value="">Chọn màu / size</option><option v-for="variant in item.cacBienTheDoi" :key="variant.id" :value="variant.id" :disabled="Number(variant.tonKho) < Number(lineDraft(item.hoaDonChiTietId).soLuong)">{{ variant.mauSac }} / {{ variant.kichCo }} · còn {{ variant.tonKho }}</option></select></label>
            </div>
            <small v-if="item.loaiTru" class="fg-return-dialog__excluded">Sản phẩm này không áp dụng đổi/trả.</small>
          </article>
        </div>

        <form class="fg-return-dialog__form" @submit.prevent="submitRequest">
          <label>Hình thức<select v-model="type"><option value="TRA_HANG">Trả hàng · hoàn tiền</option><option value="DOI_HANG">Đổi màu / size</option></select></label>
          <label>Lý do<textarea v-model="reason" rows="2" maxlength="1000" placeholder="Nêu rõ lý do đổi hoặc trả"></textarea></label>
          <label>Phương thức ưu tiên nhận tiền hoàn<select v-model="refundMethod"><option value="CHUYEN_KHOAN">Chuyển khoản</option><option value="TIEN_MAT">Tiền mặt tại cửa hàng</option><option value="THE">Thẻ</option><option value="VNPAY">VNPay</option></select><small>Đây là lựa chọn ưu tiên; cửa hàng sẽ xác nhận cách quyết toán thực tế.</small></label>
          <label>Ảnh minh chứng · bắt buộc, PNG/JPEG, tối đa 5 ảnh · 5 MB/ảnh<input type="file" accept="image/png,image/jpeg" multiple @change="onProofChange" /></label>
          <small v-if="proofFiles.length" class="fg-return-dialog__muted">Đã chọn {{ proofFiles.length }} ảnh.</small>
          <p v-if="error" class="fg-return-dialog__alert" role="alert">{{ error }}</p>
          <p v-if="notice" class="fg-return-dialog__success" role="status">{{ notice }}</p>
          <button class="fg-button fg-button--dark" type="submit" :disabled="busy || !options.duDieuKien || !proofFiles.length">{{ busy ? 'ĐANG GỬI…' : `GỬI YÊU CẦU (${selectedCount} món)` }}</button>
        </form>

        <section class="fg-return-dialog__history" aria-label="Tiến độ đổi trả">
          <h3>Tiến độ xử lý</h3>
          <p v-if="!tickets.length" class="fg-return-dialog__muted">Chưa có phiếu đổi/trả cho đơn này.</p>
          <article v-for="ticket in tickets" :key="ticket.id" class="fg-return-dialog__ticket">
            <header><strong>{{ ticket.ma }} · {{ statusLabel(ticket.trangThai) }}</strong><small>{{ ticket.loaiYeuCau === 'DOI_HANG' ? 'Đổi hàng' : 'Trả hàng' }} · {{ formatDate(ticket.ngayTao) }}</small></header>
            <p v-if="ticket.huongDanBanGiao" class="fg-return-dialog__handoff"><strong>Hướng dẫn bàn giao:</strong> {{ ticket.huongDanBanGiao }}</p>
            <ol v-if="ticket.lichSu?.length" class="fg-return-dialog__timeline"><li v-for="event in ticket.lichSu" :key="event.id"><time>{{ formatDate(event.thoiGian) }}</time><span><strong>{{ actionLabel(event.hanhDong) }}</strong><small>{{ event.noiDungKhachHang }}</small></span></li></ol>
            <button v-if="['CHO_DUYET', 'CAN_BO_SUNG'].includes(ticket.trangThai)" type="button" class="fg-return-dialog__text-button" :disabled="busy" @click="cancelRequest(ticket)">Hủy yêu cầu</button>
            <div v-if="ticket.trangThai === 'CAN_BO_SUNG'" class="fg-return-dialog__supplement">
              <strong>Cửa hàng cần bạn bổ sung thông tin</strong>
              <textarea v-model="supplementDraft(ticket.id).ghiChu" rows="2" placeholder="Mô tả bổ sung (không bắt buộc nếu có ảnh)"></textarea>
              <label>Ảnh bổ sung<input type="file" accept="image/png,image/jpeg" multiple :disabled="(ticket.anhMinhChung?.length || 0) >= 5" @change="onSupplementProofChange(ticket, $event)" /></label>
              <button type="button" class="fg-button fg-button--outline" :disabled="busy" @click="submitSupplement(ticket)">Gửi bổ sung</button>
            </div>
          </article>
        </section>
      </template>
    </section>
  </div>
</template>

<style scoped>
.fg-return-dialog-backdrop { position:fixed; inset:0; z-index:10000; display:grid; place-items:center; padding:18px; background:rgb(28 25 23 / 58%); }
.fg-return-dialog { width:min(760px,100%); max-height:min(92vh,900px); overflow:auto; padding:22px; border:1px solid var(--fg-line,#e7e5e4); border-radius:9px; color:var(--fg-ink,#1c1917); background:var(--fg-card,#fff); box-shadow:0 24px 80px rgb(0 0 0 / 28%); font-family:var(--fg-sans,'Be Vietnam Pro',Arial,sans-serif); }
.fg-return-dialog__head { display:flex; align-items:flex-start; justify-content:space-between; gap:16px; padding-bottom:14px; border-bottom:1px solid var(--fg-line,#e7e5e4); }
.fg-return-dialog__head small { color:var(--fg-red,#a8372a); font-size:.7rem; font-weight:800; letter-spacing:.14em; }
.fg-return-dialog__head h2 { margin:4px 0 0; font:500 1.45rem/1.2 var(--fg-serif,'Playfair Display',Georgia,serif); }
.fg-return-dialog__head button { width:36px; height:36px; border:0; border-radius:50%; color:var(--fg-ink,#1c1917); background:#f5f5f4; font-size:1.5rem; cursor:pointer; }
.fg-return-dialog__muted { color:var(--fg-muted,#78716c); font-size:.84rem; line-height:1.6; }
.fg-return-dialog__alert,.fg-return-dialog__success { padding:10px 12px; border-radius:6px; font-size:.86rem; line-height:1.5; }
.fg-return-dialog__alert { color:#9f2d23; background:#fff1ef; }
.fg-return-dialog__success { color:#166534; background:#f0fdf4; }
.fg-return-dialog__lines { display:grid; gap:8px; margin:14px 0; }
.fg-return-dialog__line { display:grid; gap:9px; padding:12px; border:1px solid var(--fg-line,#e7e5e4); border-radius:7px; }
.fg-return-dialog__check { display:flex; align-items:flex-start; gap:10px; }
.fg-return-dialog__check input { width:17px; height:17px; margin-top:3px; accent-color:var(--fg-red,#a8372a); }
.fg-return-dialog__check span { display:grid; gap:4px; }
.fg-return-dialog__check small,.fg-return-dialog__form small,.fg-return-dialog__ticket header small { color:var(--fg-muted,#78716c); font-size:.78rem; font-weight:400; }
.fg-return-dialog__fields { display:flex; flex-wrap:wrap; gap:10px; padding-left:27px; }
.fg-return-dialog__fields label,.fg-return-dialog__form label,.fg-return-dialog__supplement label { display:grid; gap:5px; color:#57534e; font-size:.82rem; }
.fg-return-dialog__fields input,.fg-return-dialog__fields select,.fg-return-dialog__form select,.fg-return-dialog__form textarea,.fg-return-dialog__form input[type=file],.fg-return-dialog__supplement textarea,.fg-return-dialog__supplement input[type=file] { min-width:0; padding:9px 10px; border:1px solid #d6d3d1; border-radius:5px; color:var(--fg-ink,#1c1917); background:#fff; font:inherit; }
.fg-return-dialog__fields input { width:100px; }
.fg-return-dialog__excluded { padding-left:27px; color:#9f2d23; font-size:.8rem; }
.fg-return-dialog__form { display:grid; gap:11px; padding:14px; border-radius:7px; background:var(--fg-paper,#f7f5f2); }
.fg-return-dialog__form button { justify-self:end; }
.fg-return-dialog__history { margin-top:18px; }
.fg-return-dialog__history h3 { margin:0 0 8px; font:500 1.05rem var(--fg-serif,'Playfair Display',Georgia,serif); }
.fg-return-dialog__ticket { display:grid; gap:8px; padding:12px 0; border-top:1px solid var(--fg-line,#e7e5e4); }
.fg-return-dialog__ticket header { display:grid; gap:3px; }
.fg-return-dialog__handoff { margin:0; padding:9px 11px; border-left:3px solid var(--fg-red,#a8372a); background:#faf4f2; color:#57534e; font-size:.83rem; }
.fg-return-dialog__timeline { display:grid; gap:8px; margin:0; padding:0; list-style:none; }
.fg-return-dialog__timeline li { display:grid; grid-template-columns:120px 1fr; gap:10px; color:#78716c; font-size:.75rem; }
.fg-return-dialog__timeline li span { display:grid; gap:2px; }
.fg-return-dialog__timeline li small { color:#57534e; line-height:1.45; }
.fg-return-dialog__text-button { justify-self:start; padding:0; border:0; color:var(--fg-red,#a8372a); background:transparent; font-weight:700; cursor:pointer; }
.fg-return-dialog__supplement { display:grid; gap:8px; padding:12px; border:1px solid #ead8ae; border-radius:7px; background:#fffaf0; }
.fg-return-dialog__supplement button { justify-self:start; }
@media (max-width:600px) { .fg-return-dialog-backdrop { padding:7px; } .fg-return-dialog { max-height:96vh; padding:15px; } .fg-return-dialog__timeline li { grid-template-columns:1fr; gap:2px; } }
</style>
