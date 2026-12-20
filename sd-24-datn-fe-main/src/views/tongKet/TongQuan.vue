<template>
  <main class="overview-page">
    <Breadcrumb
      :items="breadcrumbItems"
      :actions="breadcrumbActions"
      :show-page-info="true"
      page-title="Tổng quan"
      page-title-accent="quan"
      :page-description="`Tình hình kinh doanh STRIKER · cập nhật ${updatedAt || '—'}`"
      page-icon="solar:widget-5-bold-duotone"
    />

    <DateRangeFilter
      v-model="rangeMode"
      v-model:start-date="startDate"
      v-model:end-date="endDate"
      :presets="rangePresets"
      :max-date="initialEndDate"
      heading="Kỳ thống kê"
      description="Số liệu bán hàng được cập nhật theo khoảng ngày đã chọn."
      :applied-label="appliedRangeLabel"
      :error="rangeError"
      :loading="loading"
      show-reset
      @select="handleRangeSelection"
      @date-change="rangeError = ''"
      @apply="applyDateRange"
      @reset="selectPreset(30)"
    />

    <div v-if="error" class="notice notice-error" role="alert">{{ error }}</div>

    <section v-if="lowStockCount > 0" class="notice notice-warning" aria-label="Cảnh báo tồn kho thấp">
      <span class="notice-icon"><iconify-icon icon="solar:danger-triangle-bold-duotone"></iconify-icon></span>
      <div class="notice-copy">
        <strong>Cảnh báo tồn kho: {{ number(lowStockCount) }} biến thể còn từ 5 chiếc trở xuống</strong>
        <span>Kiểm tra các size/màu sắp hết để tránh gián đoạn bán hàng.</span>
      </div>
      <router-link to="/san-pham" class="button button-warning">Kiểm tra kho <span aria-hidden="true">→</span></router-link>
    </section>
    <section v-else-if="!loading && inventoryLoaded" class="notice notice-success">
      <span class="notice-icon"><iconify-icon icon="solar:check-circle-bold-duotone"></iconify-icon></span>
      <div class="notice-copy"><strong>Không có biến thể nào sắp hết hàng</strong><span>Tồn kho được kiểm tra theo các biến thể đang hoạt động.</span></div>
      <router-link to="/san-pham" class="text-link">Quản lý sản phẩm →</router-link>
    </section>

    <section class="task-grid" aria-label="Tác vụ cần xử lý">
      <router-link class="task-card" to="/hoa-don?status=1">
        <span class="task-icon"><iconify-icon icon="solar:bill-list-bold-duotone"></iconify-icon></span>
        <span class="task-copy"><strong>{{ taskCounts ? number(taskCounts.pending) : '—' }}</strong><span>Đơn chờ xác nhận</span></span>
        <iconify-icon class="task-arrow" icon="solar:alt-arrow-right-linear"></iconify-icon>
      </router-link>
      <router-link class="task-card" to="/doi-tra-hang">
        <span class="task-icon"><iconify-icon icon="solar:undo-left-round-bold-duotone"></iconify-icon></span>
        <span class="task-copy"><strong>{{ taskCounts ? number(taskCounts.returns) : '—' }}</strong><span>Đổi / trả chờ duyệt</span></span>
        <iconify-icon class="task-arrow" icon="solar:alt-arrow-right-linear"></iconify-icon>
      </router-link>
      <router-link class="task-card" to="/hoa-don?status=4">
        <span class="task-icon"><iconify-icon icon="solar:delivery-bold-duotone"></iconify-icon></span>
        <span class="task-copy"><strong>{{ taskCounts ? number(taskCounts.shipping) : '—' }}</strong><span>Đơn đang giao</span></span>
        <iconify-icon class="task-arrow" icon="solar:alt-arrow-right-linear"></iconify-icon>
      </router-link>
    </section>
    <p v-if="taskCountsError" class="task-error" role="status">Không tải được số tác vụ; hãy làm mới để thử lại.</p>

    <section class="metric-grid" aria-label="Chỉ số tổng quan">
      <article class="metric-card metric-card-featured">
        <span class="metric-icon"><iconify-icon icon="solar:wallet-money-bold-duotone"></iconify-icon></span>
        <div><p>Giá trị đơn hợp lệ</p><strong>{{ money(stats.totalRevenue) }}</strong><small>{{ appliedRangeLabel }} · gồm đơn đang xử lý</small></div>
      </article>
      <article class="metric-card">
        <span class="metric-icon"><iconify-icon icon="solar:bill-list-bold-duotone"></iconify-icon></span>
        <div><p>Đơn hợp lệ</p><strong>{{ number(stats.totalOrders) }}</strong><small>{{ appliedRangeLabel }}</small></div>
      </article>
      <article class="metric-card">
        <span class="metric-icon"><iconify-icon icon="solar:users-group-two-rounded-bold-duotone"></iconify-icon></span>
        <div><p>Khách hàng đang hoạt động</p><strong>{{ number(stats.totalCustomers) }}</strong></div>
      </article>
      <article class="metric-card">
        <span class="metric-icon"><iconify-icon icon="solar:box-bold-duotone"></iconify-icon></span>
        <div><p>Sản phẩm đang hoạt động</p><strong>{{ number(stats.totalProducts) }}</strong></div>
      </article>
    </section>

    <section class="overview-panels">
      <article class="panel orders-panel">
        <div class="panel-heading">
          <div><h2>Đơn hàng trong kỳ</h2><p>Tối đa 5 đơn mới nhất trong khoảng ngày đã chọn.</p></div>
          <router-link class="text-link" to="/hoa-don">Xem tất cả <span aria-hidden="true">→</span></router-link>
        </div>
        <div class="table-scroll">
          <table>
            <thead><tr><th>Mã đơn</th><th>Khách hàng</th><th>Tổng tiền</th><th>Trạng thái</th><th>Ngày tạo</th></tr></thead>
            <tbody>
              <tr v-for="order in recentOrders" :key="order.orderId">
                <td><router-link class="order-code" :to="`/hoa-don/chi-tiet/${order.orderId}`">{{ order.orderCode }}</router-link></td>
                <td>{{ order.customerName || 'Khách lẻ' }}</td>
                <td class="amount-cell">{{ money(order.totalAmount) }}</td>
                <td><span class="status-pill" :class="statusClass(order.status)">{{ order.status || 'Chưa xác định' }}</span></td>
                <td>{{ dateTime(order.createdAt) }}</td>
              </tr>
              <tr v-if="!loading && recentOrders.length === 0"><td colspan="5" class="empty-cell">Chưa có hóa đơn để hiển thị.</td></tr>
            </tbody>
          </table>
        </div>
      </article>

      <div class="side-panels">
        <article class="panel compact-panel">
          <div class="panel-heading">
            <div><h2>Sản phẩm nổi bật</h2><p>Bán chạy theo số lượng · {{ appliedRangeLabel }}.</p></div>
            <router-link class="text-link" to="/thong-ke">Báo cáo →</router-link>
          </div>
          <ol class="rank-list">
            <li v-for="(product, index) in topProducts" :key="product.productId">
              <span class="rank-number">{{ index + 1 }}</span>
              <img :src="imageUrl(product.imageUrl) || fallbackImage" :alt="product.productName" @error="useFallbackImage" />
              <span class="rank-copy"><strong>{{ product.productName }}</strong><small>{{ product.categoryName || 'Chưa phân loại' }} · đã bán {{ number(product.totalSold) }}</small></span>
              <strong class="rank-revenue">{{ money(product.totalRevenue) }}</strong>
            </li>
            <li v-if="!loading && topProducts.length === 0" class="empty-list">Chưa có dữ liệu bán hàng trong kỳ.</li>
          </ol>
        </article>

        <article class="panel compact-panel stock-panel">
          <div class="panel-heading">
            <div><h2>Tồn kho thấp</h2><p>Biến thể đang hoạt động còn tối đa 5 chiếc.</p></div>
            <router-link class="text-link" to="/san-pham">Quản lý kho →</router-link>
          </div>
          <ul class="stock-list">
            <li v-for="item in lowStock" :key="item.id">
              <img :src="imageUrl(item.urlAnhSanPham) || fallbackImage" :alt="item.tenSanPham" @error="useFallbackImage" />
              <span class="stock-copy"><strong>{{ item.tenSanPham }}</strong><small>{{ item.ma }} · {{ item.tenMauSac || '—' }} / {{ item.tenKichCo || '—' }}</small></span>
              <span class="stock-count" :class="{ 'stock-empty': Number(item.soLuongTonKho) === 0 }">{{ Number(item.soLuongTonKho) || 0 }} chiếc</span>
            </li>
            <li v-if="inventoryLoaded && lowStockCount === 0" class="empty-list">Chưa có biến thể nào chạm ngưỡng cảnh báo.</li>
            <li v-if="!inventoryLoaded && !loading" class="empty-list">Không tải được dữ liệu tồn kho.</li>
          </ul>
          <p v-if="lowStockCount > lowStock.length" class="stock-more">Và {{ number(lowStockCount - lowStock.length) }} biến thể khác đang cần kiểm tra.</p>
        </article>
      </div>
    </section>
  </main>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import Breadcrumb from '@/components/Breadcrumb.vue'
import DateRangeFilter from '@/components/DateRangeFilter.vue'
import statisticsAPI from '@/services/api/statisticsAPI.js'
import productService, { imageUrl } from '@/services/api/productAPI.js'
import { getStatusCounts } from '@/services/api/APIHoaDon/HoaDonAPI.js'

const fallbackImage = '/placeholder-product.svg'
const router = useRouter()
const breadcrumbItems = [{ label: 'Tổng quan' }]
const toInputDate = (date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
const shiftDate = (date, days) => {
  const shifted = new Date(date)
  shifted.setDate(shifted.getDate() + days)
  return shifted
}
const today = new Date()
const initialEndDate = toInputDate(today)
const initialStartDate = toInputDate(shiftDate(today, -29))
const loading = ref(false)
const error = ref('')
const rangeError = ref('')
const rangeMode = ref('30')
const rangePresets = [
  { value: '30', label: '30 ngày' },
  { value: '90', label: '90 ngày' },
  { value: 'custom', label: 'Tùy chỉnh' }
]
const startDate = ref(initialStartDate)
const endDate = ref(initialEndDate)
const appliedStartDate = ref(initialStartDate)
const appliedEndDate = ref(initialEndDate)
const inventoryLoaded = ref(false)
const updatedAt = ref('')
const stats = ref({ totalRevenue: 0, totalOrders: 0, totalCustomers: 0, totalProducts: 0 })
const taskCounts = ref(null)
const taskCountsError = ref(false)
const recentOrders = ref([])
const topProducts = ref([])
const lowStock = ref([])
const lowStockCount = ref(0)
const breadcrumbActions = computed(() => [
  { label: 'Xem báo cáo', icon: 'solar:chart-square-linear', type: 'default', handler: () => router.push('/thong-ke') },
  { label: loading.value ? 'Đang tải…' : 'Làm mới', icon: 'solar:refresh-linear', type: 'primary', disabled: loading.value, handler: () => loadOverview() }
])
const appliedRangeLabel = computed(() => {
  const formatDate = (value) => value ? new Intl.DateTimeFormat('vi-VN').format(new Date(`${value}T00:00:00`)) : '—'
  return `${formatDate(appliedStartDate.value)} – ${formatDate(appliedEndDate.value)}`
})

const money = (value) => new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 }).format(Number(value) || 0)
const number = (value) => (Number(value) || 0).toLocaleString('vi-VN')
const dateTime = (value) => value ? new Intl.DateTimeFormat('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' }).format(new Date(value)) : '—'
const statusClass = (status = '') => {
  const value = status.toLocaleLowerCase('vi')
  if (value.includes('hoàn thành') || value.includes('thành công')) return 'status-complete'
  if (value.includes('giao') || value.includes('vận chuyển')) return 'status-shipping'
  if (value.includes('hủy') || value.includes('thất bại')) return 'status-cancelled'
  return 'status-pending'
}
const useFallbackImage = (event) => { event.target.src = fallbackImage }

function selectPreset(days) {
  const end = new Date()
  const start = shiftDate(end, -(days - 1))
  startDate.value = toInputDate(start)
  endDate.value = toInputDate(end)
  rangeMode.value = String(days)
  rangeError.value = ''
  loadOverview(startDate.value, endDate.value)
}

function handleRangeSelection(value) {
  if (value === 'custom') {
    rangeMode.value = 'custom'
    rangeError.value = ''
    return
  }
  selectPreset(Number(value))
}

function applyDateRange() {
  if (!startDate.value || !endDate.value) {
    rangeError.value = 'Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc.'
    return
  }
  if (startDate.value > endDate.value) {
    rangeError.value = 'Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.'
    return
  }
  rangeMode.value = 'custom'
  rangeError.value = ''
  loadOverview(startDate.value, endDate.value)
}

async function loadOverview(start = appliedStartDate.value, end = appliedEndDate.value) {
  loading.value = true
  error.value = ''
  inventoryLoaded.value = false
  try {
    const [dashboardResult, inventoryResult, taskResult] = await Promise.allSettled([
      statisticsAPI.getDashboardStatsByRange(start, end),
      productService.getLowStockVariants({ page: 0, size: 5, threshold: 5 }),
      getStatusCounts()
    ])
    if (dashboardResult.status === 'rejected') throw dashboardResult.reason

    const dashboardResponse = dashboardResult.value
    const data = dashboardResponse.data || {}
    appliedStartDate.value = start
    appliedEndDate.value = end
    stats.value = {
      totalRevenue: data.totalRevenue || 0,
      totalOrders: data.totalOrders || 0,
      totalCustomers: data.totalCustomers || 0,
      totalProducts: data.totalProducts || 0
    }
    recentOrders.value = data.recentOrders || []
    topProducts.value = (data.topProducts || []).slice(0, 5)
    if (taskResult.status === 'fulfilled') {
      const counts = taskResult.value || {}
      taskCounts.value = {
        pending: Number(counts['1']) || 0,
        shipping: Number(counts['4']) || 0,
        returns: Number(counts['7']) || 0
      }
      taskCountsError.value = false
    } else {
      console.error('Không tải được số tác vụ cần xử lý:', taskResult.reason)
      taskCounts.value = null
      taskCountsError.value = true
    }
    if (inventoryResult.status === 'fulfilled') {
      const inventoryPage = inventoryResult.value.data || {}
      lowStock.value = inventoryPage.content || []
      lowStockCount.value = Number(inventoryPage.totalElements) || 0
      inventoryLoaded.value = true
    } else {
      console.error('Không tải được dữ liệu tồn kho:', inventoryResult.reason)
      lowStock.value = []
      lowStockCount.value = 0
    }
    updatedAt.value = new Intl.DateTimeFormat('vi-VN', { hour: '2-digit', minute: '2-digit' }).format(new Date())
  } catch (loadError) {
    console.error('Không tải được tổng quan:', loadError)
    error.value = 'Không tải được một số dữ liệu tổng quan. Hãy kiểm tra kết nối API rồi thử làm mới.'
  } finally {
    loading.value = false
  }
}

onMounted(() => loadOverview())
</script>

<style scoped>
.overview-page { color:#1c1917; display:flex; flex-direction:column; gap:18px; font-family:var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); font-size:15px; }
.overview-page > :deep(.breadcrumb-container) { margin-bottom:0; }
.overview-heading { display:flex; justify-content:space-between; align-items:flex-end; gap:24px; padding:4px 2px 2px; }
.eyebrow { color:#a8372a; font-size:.72rem; letter-spacing:.22em; font-weight:700; margin:0 0 4px; }
.overview-heading h1 { margin:0; color:#1c1917; font:500 clamp(2rem,3vw,2.65rem)/1.05 var(--striker-font-display, 'Playfair Display', Georgia, serif); letter-spacing:-.04em; }
.overview-heading h1 em { color:#a8372a; font-weight:500; }
.heading-caption { margin:6px 0 0; color:#756b62; font-size:1rem; }
.heading-actions { display:flex; gap:9px; }
.button { min-height:42px; padding:0 16px; border-radius:6px; display:inline-flex; align-items:center; justify-content:center; gap:10px; text-decoration:none; font-size:.9rem; font-weight:650; transition:.18s ease; }
.button:disabled { opacity:.6; cursor:wait; }
.button-dark { border:1px solid #1c1917; background:#1c1917; color:#fff; cursor:pointer; }
.button-dark:hover { background:#a8372a; border-color:#a8372a; }
.button-light { border:1px solid #e8e2dc; background:#fff; color:#1c1917; }
.button-light:hover { border-color:#a8372a; color:#a8372a; }
.button-warning { border:1px solid #a8372a; background:#a8372a; color:#fff; white-space:nowrap; }
.range-filter { padding:16px 18px; border:1px solid #e8e2dc; border-radius:8px; background:linear-gradient(120deg,#fff 0%,#fcfaf8 100%); box-shadow:0 2px 12px rgba(28,25,23,.035); }
.range-filter-heading { display:flex; justify-content:space-between; align-items:flex-start; gap:16px; margin-bottom:13px; }
.range-filter-heading > div { display:flex; flex-direction:column; gap:3px; }
.range-filter-heading strong { color:#1c1917; font-size:.9rem; font-weight:700; }
.range-filter-heading span { color:#8b8178; font-size:.78rem; }
.range-filter-heading .range-applied { color:#a8372a; font-size:.78rem; font-weight:650; white-space:nowrap; }
.range-filter-controls { display:flex; align-items:center; justify-content:space-between; gap:16px; }
.range-presets { display:flex; padding:3px; gap:2px; border:1px solid #eee8e2; border-radius:7px; background:#f7f5f2; flex:none; }
.range-presets button { min-height:34px; padding:0 12px; border:1px solid transparent; border-radius:5px; background:transparent; color:#756b62; font:600 .79rem/1 var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); cursor:pointer; transition:.18s ease; }
.range-presets button:hover:not(:disabled) { color:#a8372a; }
.range-presets button.active { border-color:#e8e2dc; background:#fff; color:#1c1917; box-shadow:0 1px 3px rgba(28,25,23,.06); }
.range-presets button:disabled { opacity:.55; cursor:wait; }
.range-date-fields { display:flex; align-items:flex-end; justify-content:flex-end; gap:9px; min-width:0; flex:1; }
.range-date-fields label { display:flex; flex-direction:column; gap:4px; min-width:145px; }
.range-date-fields label span { color:#756b62; font-size:.7rem; font-weight:650; }
.range-date-fields input { width:100%; height:38px; padding:0 9px; border:1px solid #e8e2dc; border-radius:5px; background:#fff; color:#1c1917; font:500 .78rem var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); }
.range-date-fields input:focus { outline:2px solid rgba(168,55,42,.15); border-color:#a8372a; }
.range-date-fields input:disabled { background:#f7f5f2; color:#8b8178; }
.range-separator { align-self:center; padding-top:16px; color:#a69b90; font-size:.85rem; }
.range-apply,.range-reset { min-height:38px; padding:0 13px; font-size:.78rem; }
.range-error { margin:10px 0 0; color:#a8372a; font-size:.78rem; }
.notice { display:flex; align-items:center; gap:14px; padding:13px 16px; border:1px solid #eadfbe; border-radius:7px; }
.notice-warning { background:#fff9e9; border-color:#f1d98e; }
.notice-success { background:#f4f8f4; border-color:#d5e3d7; }
.notice-error { color:#9b2620; background:#fff4f2; border-color:#efc7c2; font-size:.85rem; }
.notice-icon { width:34px; height:34px; display:grid; place-items:center; border-radius:50%; background:#fff; color:#a8372a; font-size:1.2rem; flex:none; }
.notice-warning .notice-icon { color:#d97706; }
.notice-success .notice-icon { color:#517754; }
.notice-copy { flex:1; display:flex; flex-direction:column; gap:3px; min-width:0; }
.notice-copy strong { font-size:.9rem; }
.notice-copy span { color:#756b62; font-size:.82rem; }
.text-link { color:#a8372a; font-size:.87rem; font-weight:650; text-decoration:none; white-space:nowrap; }
.text-link:hover { color:#7e271f; }
.task-grid { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:14px; }
.task-card { min-height:84px; display:flex; align-items:center; gap:14px; padding:15px 17px; border:1px solid #e8e2dc; border-radius:7px; background:#fff; color:#1c1917; text-decoration:none; box-shadow:0 2px 12px rgba(28,25,23,.04); transition:border-color .18s, transform .18s; }
.task-card:hover { border-color:#cda49c; transform:translateY(-1px); }
.task-icon { width:40px; height:40px; display:grid; place-items:center; flex:none; border:1px solid #eee8e2; border-radius:50%; background:#faf8f6; color:#a8372a; font-size:1.25rem; }
.task-copy { display:flex; flex-direction:column; gap:2px; min-width:0; flex:1; }
.task-copy strong { font:500 1.4rem/1 var(--striker-font-display, 'Playfair Display', Georgia, serif); }
.task-copy span { color:#756b62; font-size:.92rem; }
.task-arrow { color:#8b8178; font-size:1rem; }
.task-error { margin:-12px 0 -2px; color:#9b2620; font-size:.82rem; }
.metric-grid { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:14px; }
.metric-card { min-height:136px; display:flex; align-items:flex-start; gap:15px; padding:21px 20px; background:#fff; border:1px solid #e8e2dc; border-radius:7px; box-shadow:0 2px 12px rgba(28,25,23,.04); }
.metric-card-featured { background:#1c1917; border-color:#1c1917; color:#fff; }
.metric-icon { width:42px; height:42px; display:grid; place-items:center; flex:none; border:1px solid #eee8e2; border-radius:7px; color:#a8372a; background:#faf8f6; font-size:1.28rem; }
.metric-card-featured .metric-icon { background:#a8372a; color:#fff; border-color:#a8372a; }
.metric-card div { min-width:0; display:flex; flex-direction:column; }
.metric-card p { margin:1px 0 7px; color:#756b62; font-size:.92rem; }
.metric-card-featured p { color:#c9c1ba; }
.metric-card strong { color:#1c1917; font:500 clamp(1.45rem,1.8vw,1.85rem)/1.15 var(--striker-font-display, 'Playfair Display', Georgia, serif); white-space:nowrap; }
.metric-card-featured strong { color:#fff; }
.metric-card small { margin-top:7px; color:#8b8178; font-size:.82rem; line-height:1.4; }
.metric-card-featured small { color:#c9c1ba; }
.overview-panels { display:grid; grid-template-columns:minmax(0,1.35fr) minmax(340px,.85fr); gap:14px; align-items:start; }
.side-panels { display:flex; flex-direction:column; gap:14px; min-width:0; }
.panel { min-width:0; padding:21px; background:#fff; border:1px solid #e8e2dc; border-radius:7px; box-shadow:0 2px 12px rgba(28,25,23,.04); }
.panel-heading { display:flex; align-items:flex-start; justify-content:space-between; gap:12px; margin-bottom:15px; }
.panel-heading h2 { margin:0; color:#1c1917; font:500 1.38rem/1.25 var(--striker-font-display, 'Playfair Display', Georgia, serif); }
.panel-heading p { margin:4px 0 0; color:#8b8178; font-size:.84rem; }
.table-scroll { overflow-x:auto; }
table { width:100%; border-collapse:collapse; font-size:.88rem; text-align:left; }
th { padding:13px 11px; color:#756b62; border-bottom:1px solid #e8e2dc; font-size:.76rem; font-weight:700; letter-spacing:.07em; text-transform:uppercase; white-space:nowrap; }
td { padding:15px 11px; color:#514941; border-bottom:1px solid #eee9e4; white-space:nowrap; }
tbody tr:last-child td { border-bottom:0; }
.order-code { color:#1c1917; font:600 .76rem/1 ui-monospace, SFMono-Regular, Menlo, monospace; text-decoration:none; }
.order-code:hover { color:#a8372a; }
.amount-cell { color:#1c1917; font-weight:700; }
.status-pill { display:inline-block; padding:4px 9px; border-radius:99px; font-size:.66rem; font-weight:700; background:#f5f3f0; color:#756b62; }
.status-complete { background:#ecf7ef; color:#267447; }
.status-shipping { background:#edf5ff; color:#2365a7; }
.status-cancelled { background:#fff0ee; color:#a8372a; }
.status-pending { background:#fff7e6; color:#a66612; }
.empty-cell,.empty-list { color:#8b8178; text-align:center; padding:24px 10px; }
.rank-list,.stock-list { margin:0; padding:0; list-style:none; }
.rank-list li,.stock-list li { display:flex; align-items:center; gap:10px; min-width:0; padding:10px 0; border-top:1px solid #eee9e4; }
.rank-number { width:19px; color:#a8372a; font:500 1rem var(--striker-font-display, Georgia, serif); text-align:center; flex:none; }
.rank-list img,.stock-list img { width:42px; height:46px; flex:none; object-fit:cover; border-radius:5px; background:#f5f3f0; }
.rank-copy,.stock-copy { min-width:0; flex:1; display:flex; flex-direction:column; gap:4px; }
.rank-copy strong,.stock-copy strong { overflow:hidden; color:#1c1917; font-size:.87rem; font-weight:650; text-overflow:ellipsis; white-space:nowrap; }
.rank-copy small,.stock-copy small { overflow:hidden; color:#8b8178; font-size:.76rem; text-overflow:ellipsis; white-space:nowrap; }
.rank-revenue { color:#1c1917; font-size:.83rem; white-space:nowrap; }
.stock-count { flex:none; color:#a66612; font-size:.83rem; font-weight:700; white-space:nowrap; }
.stock-empty { color:#a8372a; }
.stock-more { margin:8px 0 0; color:#8b8178; font-size:.68rem; }
@media (max-width:1200px) { .range-filter-controls { align-items:flex-start; flex-direction:column; } .range-date-fields { width:100%; justify-content:flex-start; } .range-date-fields label { flex:1; } .metric-grid { grid-template-columns:repeat(2,minmax(0,1fr)); } .overview-panels { grid-template-columns:1fr; } .side-panels { display:grid; grid-template-columns:1fr 1fr; } }
@media (max-width:760px) { .overview-heading { align-items:flex-start; flex-direction:column; } .heading-actions { width:100%; } .heading-actions .button { flex:1; } .range-filter-heading { flex-direction:column; } .range-filter-controls { gap:12px; } .range-date-fields { display:grid; grid-template-columns:1fr 1fr; } .range-separator { display:none; } .range-date-fields label { min-width:0; } .range-apply,.range-reset { width:100%; } .task-grid,.metric-grid { grid-template-columns:1fr; } .metric-card { min-height:100px; } .notice { align-items:flex-start; flex-wrap:wrap; } .notice-copy { flex-basis:calc(100% - 52px); } .notice .button,.notice .text-link { margin-left:48px; } .side-panels { grid-template-columns:1fr; } .panel { padding:15px; } }
</style>
