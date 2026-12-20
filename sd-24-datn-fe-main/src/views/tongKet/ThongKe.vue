<template>
  <div class="dashboard-page min-h-screen p-4 md:p-6">
    
    <!-- Breadcrumb -->
    <Breadcrumb 
      :items="breadcrumbItems"
      :show-page-info="true"
      page-title="Báo cáo & Phân tích kinh doanh"
      page-title-accent="kinh doanh"
      page-description="Theo dõi doanh thu, đơn hàng và hiệu suất sản phẩm theo kỳ"
      page-icon="solar:chart-square-bold-duotone"
      :actions="breadcrumbActions"
      class="mb-6"
    />

    <DateRangeFilter
      v-model="rangePreset"
      v-model:start-date="customStartDate"
      v-model:end-date="customEndDate"
      :presets="quickRanges"
      :options="rangeOptions"
      :max-date="todayIsoDate"
      heading="Kỳ thống kê"
      description="Số liệu báo cáo được cập nhật theo khoảng ngày đã chọn."
      :applied-label="appliedRangeLabel"
      :error="rangeError"
      :loading="loadingRange"
      show-reset
      @select="setQuickRange"
      @date-change="rangeError = ''"
      @apply="applyDashboardRange"
      @reset="resetDashboardRange"
    />

    <!-- Stats Cards -->
    <div class="dashboard-kpi-grid grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-5 gap-6 mb-8">
      <!-- Doanh Thu -->
      <div class="bg-white dark:bg-slate-800 rounded-2xl p-6 shadow-sm border border-gray-100 dark:border-slate-700 flex items-center gap-5 relative overflow-hidden group hover:shadow-md transition-shadow">
        <div class="text-4xl">
          <iconify-icon icon="solar:wallet-money-bold-duotone"></iconify-icon>
        </div>
        <div class="flex-1">
          <h3 class="text-2xl font-extrabold text-slate-800 dark:text-slate-100 m-0">{{ formatCurrency(stats.totalRevenue) }}</h3>
          <p class="text-sm font-medium text-slate-500 dark:text-slate-400 mt-1 mb-2">Giá trị đơn hợp lệ</p>
        </div>
      </div>

      <!-- Completed partial return refunds; separate from gross valid invoice revenue. -->
      <div class="bg-white dark:bg-slate-800 rounded-2xl p-6 shadow-sm border border-gray-100 dark:border-slate-700 flex items-center gap-5 relative overflow-hidden group hover:shadow-md transition-shadow">
        <div class="text-4xl"><iconify-icon icon="solar:undo-left-round-bold-duotone"></iconify-icon></div>
        <div class="flex-1">
          <h3 class="text-2xl font-extrabold text-slate-800 dark:text-slate-100 m-0">{{ formatCurrency(stats.totalRefunds) }}</h3>
          <p class="text-sm font-medium text-slate-500 dark:text-slate-400 mt-1 mb-2">Tổng tiền hoàn trả</p>
        </div>
      </div>

      <!-- Đơn hàng hoàn tất / tổng hợp lệ -->
      <div class="bg-white dark:bg-slate-800 rounded-2xl p-6 shadow-sm border border-gray-100 dark:border-slate-700 flex items-center gap-5 relative overflow-hidden group hover:shadow-md transition-shadow">
        <div class="text-4xl">
          <iconify-icon icon="solar:bag-check-bold-duotone"></iconify-icon>
        </div>
        <div class="flex-1">
          <h3 class="text-2xl font-extrabold text-slate-800 dark:text-slate-100 m-0">{{ (stats.completedOrders || 0).toLocaleString() }} / {{ (stats.totalOrders || 0).toLocaleString() }}</h3>
          <p class="text-sm font-medium text-slate-500 dark:text-slate-400 mt-1 mb-2">Đơn hoàn tất / tổng hợp lệ</p>
        </div>
      </div>

      <!-- Khách hàng mới -->
      <div class="bg-white dark:bg-slate-800 rounded-2xl p-6 shadow-sm border border-gray-100 dark:border-slate-700 flex items-center gap-5 relative overflow-hidden group hover:shadow-md transition-shadow">
        <div class="text-4xl">
          <iconify-icon icon="solar:users-group-two-rounded-bold-duotone"></iconify-icon>
        </div>
        <div class="flex-1">
          <h3 class="text-2xl font-extrabold text-slate-800 dark:text-slate-100 m-0">{{ (stats.newCustomers || 0).toLocaleString() }}</h3>
          <p class="text-sm font-medium text-slate-500 dark:text-slate-400 mt-1 mb-2">Khách hàng mới trong kỳ</p>
        </div>
      </div>

      <!-- Giá trị đơn trung bình -->
      <div class="bg-white dark:bg-slate-800 rounded-2xl p-6 shadow-sm border border-gray-100 dark:border-slate-700 flex items-center gap-5 relative overflow-hidden group hover:shadow-md transition-shadow">
        <div class="text-4xl">
          <iconify-icon icon="solar:chart-square-bold-duotone"></iconify-icon>
        </div>
        <div class="flex-1">
          <h3 class="text-2xl font-extrabold text-slate-800 dark:text-slate-100 m-0">{{ formatCurrency(averageOrderValue) }}</h3>
          <p class="text-sm font-medium text-slate-500 dark:text-slate-400 mt-1 mb-2">Giá trị đơn trung bình</p>
        </div>
      </div>
    </div>

    <!-- Sales trend and channel share: layout follows the Figma dashboard. -->
    <div class="sales-analysis-grid mb-8">
      <section class="sales-chart-card bg-white dark:bg-slate-800 rounded-2xl p-6 shadow-sm border border-gray-100 dark:border-slate-700">
        <div class="sales-chart-heading">
          <h3 class="text-lg font-bold flex items-center gap-2">
            <iconify-icon icon="solar:chart-2-bold-duotone" class="text-[#a8372a] text-xl"></iconify-icon>
            Doanh thu theo ngày
          </h3>
          <div class="sales-chart-controls">
            <div class="flex bg-gray-100 dark:bg-slate-700 p-1 rounded-lg" role="group" aria-label="Gom nhóm dữ liệu biểu đồ">
              <button v-for="period in [{v:'daily', l:'Ngày'}, {v:'weekly', l:'Tuần'}, {v:'monthly', l:'Tháng'}, {v:'yearly', l:'Năm'}]" :key="period.v"
                class="px-4 py-1.5 text-sm font-medium rounded-md transition-colors whitespace-nowrap"
                :class="revenuePeriod === period.v ? 'bg-white dark:bg-slate-800 text-[#a8372a] shadow-sm' : 'text-slate-500 hover:text-slate-700 dark:text-slate-400 dark:hover:text-slate-200'"
                @click="changeRevenuePeriod(period.v)">{{ period.l }}</button>
            </div>
            <div v-if="hasChannelTrend" class="channel-legend" aria-label="Chú giải kênh bán">
              <span><i class="legend-dot legend-online"></i>Online</span>
              <span><i class="legend-dot legend-pos"></i>Tại quầy</span>
              <span v-if="hasOtherChannel"><i class="legend-dot legend-other"></i>Khác</span>
            </div>
            <span v-else class="channel-legend-total">Tổng doanh thu</span>
          </div>
        </div>
        <p class="chart-range-label">{{ formatDayMonth(appliedStartDate) }} – {{ formatDayMonth(appliedEndDate) }}</p>
        <p v-if="!hasChannelTrend" class="chart-data-note" role="status">Backend hiện chưa trả chuỗi doanh thu theo kênh; biểu đồ đang hiển thị tổng doanh thu để tránh ước lượng sai tỷ trọng từng ngày.</p>
        <div class="relative w-full h-[390px] lg:h-[420px]">
          <canvas ref="revenueChart" aria-label="Doanh thu theo ngày, tách theo kênh bán"></canvas>
        </div>
      </section>

      <section class="channel-share-card bg-white dark:bg-slate-800 rounded-2xl p-6 shadow-sm border border-gray-100 dark:border-slate-700" aria-label="Tỷ trọng kênh bán">
        <h3 class="text-lg font-bold flex items-center gap-2">
          <iconify-icon icon="solar:pie-chart-2-bold-duotone" class="text-[#a8372a] text-xl"></iconify-icon>
          Tỷ trọng kênh bán
        </h3>
        <p class="channel-share-subtitle">Online vs Tại quầy trong kỳ</p>
        <div v-if="visibleChannels.length === 0" class="channel-empty">Chưa có đơn hợp lệ trong kỳ.</div>
        <template v-else>
          <div class="channel-doughnut channel-share-doughnut">
            <canvas ref="channelChart" aria-label="Biểu đồ tỷ trọng doanh thu theo kênh bán"></canvas>
            <div class="channel-center" aria-hidden="true"><strong>{{ channelOnlineShare }}%</strong><span>Online</span></div>
          </div>
          <div class="channel-breakdown-list">
            <div v-for="channel in visibleChannels" :key="channel.maKenh" class="channel-breakdown-row">
              <span class="channel-color-dot" :style="{ background: channelColor(channel.maKenh) }"></span>
              <strong class="channel-breakdown-name">{{ channel.tenKenh }}</strong>
              <strong class="channel-breakdown-value">{{ compactCurrency(channel.doanhThu) }}</strong>
              <span class="channel-breakdown-share">{{ channel.tiTrong }}%</span>
            </div>
          </div>
        </template>
      </section>
    </div>

    <section class="category-card bg-white dark:bg-slate-800 rounded-2xl p-6 shadow-sm border border-gray-100 dark:border-slate-700 mb-8">
        <div class="category-performance-layout">
          <h3 class="text-lg font-bold flex items-center gap-2">
            <iconify-icon icon="solar:pie-chart-2-bold-duotone" class="text-[#ff3b18] text-xl"></iconify-icon>
            Giá trị sản phẩm theo thể loại (trước giảm giá)
          </h3>
          <div v-if="categoryPerformance.length === 0" class="h-[350px] flex items-center justify-center text-center text-slate-600 dark:text-slate-300">
            Chưa có giá trị sản phẩm hợp lệ theo thể loại trong khoảng thời gian này.
          </div>
          <div v-else-if="categoryPerformance.length === 1" class="h-[350px] flex flex-col justify-center">
            <p class="text-sm font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-300">Thể loại duy nhất trong kỳ</p>
            <div class="mt-4 rounded-xl border border-gray-200 dark:border-slate-600 bg-gray-50 dark:bg-slate-700/50 p-5">
              <div class="flex flex-wrap items-start justify-between gap-4">
                <div class="min-w-0">
                  <p class="truncate text-lg font-bold text-slate-900 dark:text-white">{{ categoryPerformance[0].categoryName }}</p>
                  <p class="mt-1 text-sm text-slate-600 dark:text-slate-300">{{ categoryPerformance[0].percentage }}% tổng giá trị theo thể loại</p>
                </div>
                <p class="text-xl font-extrabold text-slate-900 dark:text-white">{{ formatCurrency(categoryPerformance[0].revenue) }}</p>
              </div>
              <div class="mt-4 h-2.5 overflow-hidden rounded-full bg-gray-200 dark:bg-slate-600" role="img" :aria-label="`${categoryPerformance[0].categoryName} chiếm ${categoryPerformance[0].percentage}%`">
                <div class="h-full rounded-full bg-[#ff3b18]" :style="{ width: `${Math.min(100, Math.max(0, categoryPerformance[0].percentage || 0))}%` }"></div>
              </div>
              <div class="mt-4 flex flex-wrap gap-x-6 gap-y-2 text-sm text-slate-600 dark:text-slate-300">
                <span>{{ categoryPerformance[0].orderCount || 0 }} hóa đơn</span>
                <span>{{ categoryPerformance[0].productCount || 0 }} sản phẩm</span>
              </div>
            </div>
          </div>
          <div v-else class="relative w-full h-[350px]">
            <p class="mb-2 text-xs text-slate-600 dark:text-slate-300">Rê vào từng phần để xem giá trị và tỷ trọng.</p>
            <canvas ref="categoryChart"></canvas>
          </div>
        </div>
    </section>

    <!-- Data Tables Section -->
    <div class="grid grid-cols-1 gap-6">
      <!-- Top Products -->
      <div class="bg-white dark:bg-slate-800 rounded-2xl p-6 shadow-sm border border-gray-100 dark:border-slate-700 overflow-hidden">
        <div class="flex justify-between items-center mb-5">
          <div>
            <h3 class="text-lg font-bold flex items-center gap-2">
              <iconify-icon icon="solar:fire-bold-duotone" class="text-orange-500 text-xl"></iconify-icon>
              Sản Phẩm Bán Chạy
            </h3>
            <p class="mt-1 text-xs text-slate-500 dark:text-slate-400">Top 5 theo số lượng bán trong {{ appliedRangeLabel }}.</p>
          </div>
          <button class="text-sm font-medium text-[#ff3b18] hover:text-red-700 transition-colors whitespace-nowrap" @click="navigateToProducts">
            Xem tất cả
          </button>
        </div>
        
        <div class="overflow-x-auto -mx-6 px-6">
          <DataTable 
            :data="topProducts" 
            :columns="productColumns"
            item-label="sản phẩm"
            empty-message="Không có sản phẩm nào."
            class="min-w-[700px]"
          >
            <template #product="{ item }">
              <div class="flex items-center gap-3">
                <img :src="item.image" :alt="item.name" class="w-10 h-10 rounded-lg object-cover flex-shrink-0" @error="handleProductImageError" />
                <div class="flex flex-col min-w-0">
                  <span class="font-semibold text-sm text-slate-800 dark:text-slate-200 truncate">{{ item.name }}</span>
              <span class="text-xs text-slate-600 dark:text-slate-300 truncate">{{ item.sku }}</span>
                </div>
              </div>
            </template>
            <template #category="{ item }">
              <span class="category-pill">{{ item.category }}</span>
            </template>
            <template #sold="{ item }">
              <span class="font-semibold text-slate-800 dark:text-slate-200">{{ item.sold.toLocaleString() }}</span>
            </template>
            <template #revenue="{ item }">
              <span class="font-semibold text-emerald-600">{{ formatCurrency(item.revenue) }}</span>
            </template>
            <template #growth="{ item }">
              <div v-if="item.growth === null || item.growth === undefined" class="flex items-center justify-center text-sm font-semibold text-emerald-600">
                Mới
              </div>
              <div v-else class="flex items-center justify-center gap-1 text-sm font-semibold" :class="item.growth >= 0 ? 'text-emerald-600' : 'text-red-600'">
                <iconify-icon :icon="item.growth >= 0 ? 'solar:arrow-up-bold' : 'solar:arrow-down-bold'"></iconify-icon>
                <span>{{ Math.abs(item.growth) }}%</span>
              </div>
            </template>
          </DataTable>
        </div>
      </div>

    </div>

  </div>
</template>

<script>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { Chart, registerables } from 'chart.js'
import * as XLSX from 'xlsx'
import Breadcrumb from '@/components/Breadcrumb.vue'
import DateRangeFilter from '@/components/DateRangeFilter.vue'
import DataTable from '@/components/DataTable.vue'
import statisticsAPI from '@/services/api/statisticsAPI.js'
import { imageUrl } from '@/services/api/productAPI.js'

const toLocalIsoDate = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`

Chart.register(...registerables)

export default {
  name: 'ShoeDashboard',
  components: {
    Breadcrumb,
    DateRangeFilter,
    DataTable
  },
  setup() {
    const router = useRouter()
    const rangePreset = ref('30')
    const quickRanges = [
      { value: 'today', label: 'Hôm nay' },
      { value: '7', label: '7 ngày qua' },
      { value: 'month', label: 'Tháng này' },
      { value: 'quarter', label: 'Quý này' }
    ]
    const rangeOptions = [
      ...quickRanges,
      { value: '30', label: '30 ngày gần nhất' },
      { value: '90', label: '90 ngày gần nhất' },
      { value: '365', label: '12 tháng gần nhất' },
      { value: 'ytd', label: 'Từ đầu năm đến nay' },
      { value: 'custom', label: 'Tùy chọn ngày' }
    ]
    const todayIsoDate = toLocalIsoDate(new Date())
    const initialStartDate = new Date()
    initialStartDate.setDate(initialStartDate.getDate() - 29)
    const customStartDate = ref(toLocalIsoDate(initialStartDate))
    const customEndDate = ref(todayIsoDate)
    const appliedStartDate = ref(toLocalIsoDate(initialStartDate))
    const appliedEndDate = ref(todayIsoDate)
    const appliedRangeLabel = ref('30 ngày gần nhất')
    const rangeError = ref('')
    const loadingRange = ref(false)
    const revenuePeriod = ref('daily')
    const hasChannelTrend = ref(false)
    const hasOtherChannel = ref(false)
    const loadedDashboardData = ref(null)
    const revenueChart = ref(null)
    const categoryChart = ref(null)
    const channelChart = ref(null)
    let revenueChartInstance = null
    let categoryChartInstance = null
    let channelChartInstance = null

    const breadcrumbItems = ref([{ label: 'Thống kê', path: '/thong-ke' }])
    const breadcrumbActions = ref([
      { label: 'Xuất báo cáo', type: 'primary', handler: () => exportReport() },
      { label: 'Làm mới', type: 'default', handler: () => updateData() }
    ])

    const productColumns = ref([
      { key: 'product', label: 'Sản Phẩm', class: 'min-w-[200px]' },
      { key: 'category', label: 'Thể Loại', class: 'min-w-[120px]' },
      { key: 'sold', label: 'Đã Bán', class: 'min-w-[80px] text-center' },
      { key: 'revenue', label: 'Giá trị trước giảm', class: 'min-w-[120px] text-right' },
      { key: 'growth', label: 'Tăng Trưởng', class: 'min-w-[100px] text-center' }
    ])

    const orderColumns = ref([
      { key: 'code', label: 'Mã Đơn', class: 'min-w-[120px]' },
      { key: 'customer', label: 'Khách Hàng', class: 'min-w-[180px]' },
      { key: 'productCount', label: 'Sản Phẩm', class: 'min-w-[100px] text-center' },
      { key: 'total', label: 'Tổng Tiền', class: 'min-w-[120px] text-right' },
      { key: 'createdAt', label: 'Ngày Tạo', class: 'min-w-[140px] text-center' }
    ])

    const stats = ref({ totalRevenue: 0, totalRefunds: 0, totalOrders: 0, completedOrders: 0, newCustomers: 0, totalCustomers: 0, totalProducts: 0 })
    const averageOrderValue = computed(() => Number(stats.value.totalOrders) > 0 ? Number(stats.value.totalRevenue || 0) / Number(stats.value.totalOrders) : 0)
    const topProducts = ref([])
    const recentOrders = ref([])
    const categoryPerformance = ref([])
    const revenueBreakdown = ref({ tuNgay: '', denNgay: '', tongDoanhThu: 0, tongSoHoaDon: 0, theoKenh: [], theoPhuongThuc: [] })

    const CHANNEL_COLORS = {
      ONLINE: { light: '#a8372a', dark: '#d87a6c' },
      TAI_QUAY: { light: '#1c1917', dark: '#d6d3d1' },
      KHAC: { light: '#9a8f86', dark: '#a8a29e' }
    }

    const isDarkMode = () => document.documentElement.classList.contains('dark') || document.body.classList.contains('dark')
    let themeObserver = null
    const refreshChartContrast = () => {
      const dark = isDarkMode()
      const labelColor = dark ? '#e2e8f0' : '#334155'
      const gridColor = dark ? 'rgba(226,232,240,0.18)' : 'rgba(51,65,85,0.12)'
      if (revenueChartInstance) {
        revenueChartInstance.options.scales.x.ticks.color = labelColor
        revenueChartInstance.options.scales.y.ticks.color = labelColor
        revenueChartInstance.options.scales.y.grid.color = gridColor
        revenueChartInstance.update('none')
      }
      if (categoryChartInstance) {
        categoryChartInstance.options.plugins.legend.labels.color = labelColor
        categoryChartInstance.update('none')
      }
      if (channelChartInstance) channelChartInstance.update('none')
    }

    const channelColor = (maKenh) => {
      const pair = CHANNEL_COLORS[maKenh] || CHANNEL_COLORS.KHAC
      return isDarkMode() ? pair.dark : pair.light
    }

    const visibleChannels = computed(() => (revenueBreakdown.value.theoKenh || []).filter((channel) => Number(channel.doanhThu) > 0))
    const channelOnlineShare = computed(() => {
      const online = visibleChannels.value.find((channel) => channel.maKenh === 'ONLINE')
      return online ? Math.round(Number(online.tiTrong) || 0) : 0
    })

    const formatDayMonth = (isoDate) => {
      if (!isoDate) return ''
      const [year, month, day] = isoDate.split('-')
      return `${day}/${month}/${year}`
    }

    // API chỉ trả những ngày có đơn; bổ sung ngày 0 để đường xu hướng không
    // nối hai ngày bán cách xa nhau như thể đó là biến động liên tục.
    const fillDailyRevenueGaps = (rows, startDate, endDate) => {
      const toKey = (value) => {
        if (/^\d{4}-\d{2}-\d{2}$/.test(value || '')) {
          const [, month, day] = value.split('-')
          return `${day}/${month}`
        }
        const match = /^(\d{1,2})\/(\d{1,2})/.exec(value || '')
        return match ? `${match[1].padStart(2, '0')}/${match[2].padStart(2, '0')}` : value
      }
      const byDate = new Map(rows.map((row) => [toKey(row.date), row]))
      const cursor = new Date(`${startDate}T00:00:00`)
      const end = new Date(`${endDate}T00:00:00`)
      const filled = []

      while (cursor <= end) {
        const key = `${String(cursor.getDate()).padStart(2, '0')}/${String(cursor.getMonth() + 1).padStart(2, '0')}`
        filled.push(byDate.get(key) || { date: key, revenue: 0, orderCount: 0 })
        cursor.setDate(cursor.getDate() + 1)
      }
      return filled
    }

    const formatCurrency = (value) => {
      return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', minimumFractionDigits: 0 }).format(value || 0)
    }

    const compactCurrency = (value) => {
      const amount = Number(value) || 0
      if (Math.abs(amount) >= 1_000_000_000) return `${(amount / 1_000_000_000).toLocaleString('vi-VN', { maximumFractionDigits: 2 })} tỷ`
      if (Math.abs(amount) >= 1_000_000) return `${(amount / 1_000_000).toLocaleString('vi-VN', { maximumFractionDigits: 1 })} tr`
      return formatCurrency(amount)
    }

    const handleProductImageError = (event) => {
      const fallback = '/placeholder-product.svg'
      if (!event.target.src.endsWith(fallback)) event.target.src = fallback
    }

    const formatDate = (date) => {
      return new Intl.DateTimeFormat('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' }).format(date)
    }

    const getWeekNumber = (date) => {
      if (!date || isNaN(date.getTime())) return NaN
      try {
        const d = new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()))
        if (isNaN(d.getTime())) return NaN
        const dayNum = d.getUTCDay() || 7
        d.setUTCDate(d.getUTCDate() + 4 - dayNum)
        const yearStart = new Date(Date.UTC(d.getUTCFullYear(), 0, 1))
        const weekNumber = Math.ceil((((d - yearStart) / 86400000) + 1) / 7)
        if (isNaN(weekNumber) || weekNumber < 1 || weekNumber > 53) return NaN
        return weekNumber
      } catch (error) { return NaN }
    }

    const parseBackendDate = (dateString) => {
      if (!dateString) return null
      if (/^\d{4}-\d{2}-\d{2}/.test(dateString)) return new Date(dateString)
      if (/^\d{1,2}\/\d{1,2}\/\d{4}/.test(dateString)) return new Date(dateString)
      if (/^\d{1,2}\/\d{1,2}$/.test(dateString)) {
        const currentYear = new Date().getFullYear()
        const [day, month] = dateString.split('/')
        return new Date(`${currentYear}-${month.padStart(2, '0')}-${day.padStart(2, '0')}`)
      }
      const directParse = new Date(dateString)
      if (!isNaN(directParse.getTime())) return directParse
      return null
    }

    const formatChartLabel = (dateString, period) => {
      if (!dateString) return 'N/A'
      const date = parseBackendDate(dateString)
      if (!date || isNaN(date.getTime())) return dateString || 'N/A'
      const currentYear = new Date().getFullYear()
      
      switch (period) {
        case 'daily':
          return `${date.getDate().toString().padStart(2, '0')}/${(date.getMonth() + 1).toString().padStart(2, '0')}`
        case 'weekly':
          const weekNumber = getWeekNumber(date)
          return isNaN(weekNumber) ? 'N/A' : `Tuần ${weekNumber}`
        case 'monthly':
          return `T${date.getMonth() + 1}`
        case 'yearly':
          return `${date.getFullYear()}`
        default:
          return dateString
      }
    }

    const loadDashboardData = async (startDate = appliedStartDate.value, endDate = appliedEndDate.value) => {
      try {
        const [response, breakdownResponse] = await Promise.all([
          statisticsAPI.getDashboardStatsByRange(startDate, endDate),
          statisticsAPI.getRevenueBreakdown(startDate, endDate)
        ])
        const data = response.data
        const breakdown = breakdownResponse.data
        
        stats.value = {
          totalRevenue: data.totalRevenue || 0,
          totalRefunds: data.totalRefunds || 0,
          totalOrders: data.totalOrders || 0,
          completedOrders: data.completedOrders || 0,
          newCustomers: data.newCustomers || 0,
          totalCustomers: data.totalCustomers || 0,
          totalProducts: data.totalProducts || 0
        }
        loadedDashboardData.value = data
        
        topProducts.value = (data.topProducts || []).map(product => ({
          id: product.productId,
          name: product.productName,
          sku: product.productCode,
          category: product.categoryName,
          sold: product.totalSold,
          revenue: product.totalRevenue,
          growth: product.growthPercentage,
          image: product.imageUrl ? imageUrl(product.imageUrl) : '/placeholder-product.svg'
        }))
        categoryPerformance.value = data.categoryData || []
        
        recentOrders.value = (data.recentOrders || []).map(order => ({
          id: order.orderId,
          code: order.orderCode,
          customer: { name: order.customerName },
          productCount: order.productCount,
          total: order.totalAmount,
          status: order.status,
          createdAt: new Date(order.createdAt)
        }))

        revenueBreakdown.value = {
          tuNgay: breakdown.tuNgay || '',
          denNgay: breakdown.denNgay || '',
          tongDoanhThu: breakdown.tongDoanhThu || 0,
          tongSoHoaDon: breakdown.tongSoHoaDon || 0,
          theoKenh: breakdown.theoKenh || [],
          theoPhuongThuc: breakdown.theoPhuongThuc || []
        }
        
        await initCharts(data, startDate, endDate)
        return true
      } catch (error) {
        console.error('Error loading dashboard data:', error)
        return false
      }
    }

    const isoWeekParts = (date) => {
      const utcDate = new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()))
      const day = utcDate.getUTCDay() || 7
      utcDate.setUTCDate(utcDate.getUTCDate() + 4 - day)
      const year = utcDate.getUTCFullYear()
      const yearStart = new Date(Date.UTC(year, 0, 1))
      const week = Math.ceil((((utcDate - yearStart) / 86400000) + 1) / 7)
      return { year, week }
    }

    const buildChannelRevenueRows = (data, startDate, endDate) => {
      const sourceRows = Array.isArray(data?.channelRevenueData) ? data.channelRevenueData : null
      hasChannelTrend.value = sourceRows !== null
      const dailyByDate = new Map()
      hasOtherChannel.value = false

      if (sourceRows) {
        sourceRows.forEach((row) => {
          const date = String(row.date || '').slice(0, 10)
          if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) return
          const point = dailyByDate.get(date) || { online: 0, pos: 0, other: 0 }
          const value = Number(row.doanhThu) || 0
          if (row.maKenh === 'ONLINE') point.online += value
          else if (row.maKenh === 'TAI_QUAY') point.pos += value
          else { point.other += value; if (value > 0) hasOtherChannel.value = true }
          dailyByDate.set(date, point)
        })
      }

      const legacyByDate = new Map()
      if (!sourceRows) {
        ;(data?.revenueData || []).forEach((row) => {
          const rawDate = String(row.date || '')
          let dateKey = /^\d{4}-\d{2}-\d{2}/.test(rawDate) ? rawDate.slice(0, 10) : ''
          if (!dateKey) {
            const match = /^(\d{1,2})\/(\d{1,2})(?:\/(\d{4}))?/.exec(rawDate)
            if (match) dateKey = `${match[3] || startDate.slice(0, 4)}-${match[2].padStart(2, '0')}-${match[1].padStart(2, '0')}`
          }
          if (dateKey) legacyByDate.set(dateKey, Number(row.revenue) || 0)
        })
      }
      const cursor = parseLocalIsoDate(startDate)
      const end = parseLocalIsoDate(endDate)
      const daily = []
      while (cursor && end && cursor <= end) {
        const dateKey = toLocalIsoDate(cursor)
        const channelValues = dailyByDate.get(dateKey) || { online: 0, pos: 0, other: 0 }
        const total = sourceRows ? channelValues.online + channelValues.pos + channelValues.other : (legacyByDate.get(dateKey) || 0)
        daily.push({ date: new Date(cursor), dateKey, ...channelValues, total })
        cursor.setDate(cursor.getDate() + 1)
      }

      if (revenuePeriod.value === 'daily') {
        return daily.map((point) => ({ ...point, label: `${String(point.date.getDate()).padStart(2, '0')}/${String(point.date.getMonth() + 1).padStart(2, '0')}` }))
      }

      const groups = new Map()
      daily.forEach((point) => {
        let key = ''
        let label = ''
        if (revenuePeriod.value === 'weekly') {
          const { year, week } = isoWeekParts(point.date)
          key = `${year}-W${String(week).padStart(2, '0')}`
          label = `Tuần ${week}`
        } else if (revenuePeriod.value === 'monthly') {
          const year = point.date.getFullYear()
          const month = point.date.getMonth() + 1
          key = `${year}-${String(month).padStart(2, '0')}`
          label = `T${month}/${String(year).slice(-2)}`
        } else {
          key = String(point.date.getFullYear())
          label = key
        }
        const bucket = groups.get(key) || { date: point.date, dateKey: key, label, online: 0, pos: 0, other: 0, total: 0 }
        bucket.online += point.online
        bucket.pos += point.pos
        bucket.other += point.other
        bucket.total += point.total
        groups.set(key, bucket)
      })

      const grouped = [...groups.values()]
      if (revenuePeriod.value === 'weekly' && new Set(grouped.map((point) => isoWeekParts(point.date).year)).size > 1) {
        grouped.forEach((point) => { point.label = `${point.label}/${String(isoWeekParts(point.date).year).slice(-2)}` })
      }
      return grouped
    }

    const initCharts = async (data = null, startDate = appliedStartDate.value, endDate = appliedEndDate.value) => {
      await nextTick()
      const isDark = isDarkMode()
      const textColor = isDark ? '#e2e8f0' : '#334155'
      const gridColor = isDark ? 'rgba(226,232,240,0.18)' : 'rgba(51,65,85,0.12)'

      if (revenueChart.value) {
        const ctx = revenueChart.value.getContext('2d')
        if (revenueChartInstance) revenueChartInstance.destroy()
        
        const revenueData = buildChannelRevenueRows(data, startDate, endDate)
        const hasTrend = Array.isArray(data?.channelRevenueData)
        const datasets = hasTrend
          ? [
              { label: 'Tại quầy', key: 'pos', color: '#1c1917' },
              ...(hasOtherChannel.value ? [{ label: 'Khác', key: 'other', color: '#9a8f86' }] : []),
              { label: 'Online', key: 'online', color: '#a8372a' }
            ]
          : [{ label: 'Tổng doanh thu', key: 'total', color: '#a8372a' }]
        revenueChartInstance = new Chart(ctx, {
          type: 'bar',
          data: {
            labels: revenueData.map((item) => item.label),
            datasets: datasets.map((dataset) => ({
              label: dataset.label,
              data: revenueData.map((point) => (Number(point[dataset.key]) || 0) / 1_000_000),
              backgroundColor: dataset.color,
              hoverBackgroundColor: dataset.color,
              borderRadius: 2,
              borderSkipped: false,
              barPercentage: 0.86,
              categoryPercentage: 0.88,
              stack: 'revenue'
            }))
          },
          options: {
            responsive: true,
            maintainAspectRatio: false,
            interaction: { mode: 'index', intersect: false },
            plugins: {
              legend: { display: false },
              tooltip: {
                callbacks: {
                  title: (items) => revenueData[items[0]?.dataIndex]?.label || '',
                  label: (context) => ` ${context.dataset.label}: ${formatCurrency((Number(context.raw) || 0) * 1_000_000)}`,
                  footer: (items) => `Tổng: ${formatCurrency(items.reduce((sum, item) => sum + (Number(item.raw) || 0), 0) * 1_000_000)}`
                }
              }
            },
            scales: {
              y: {
                beginAtZero: true,
                stacked: true,
                grid: { color: gridColor, drawBorder: false },
                ticks: { color: textColor, callback: (value) => `${value} tr` }
              },
              x: { stacked: true, grid: { display: false }, ticks: { color: textColor, maxRotation: 0, autoSkip: true, maxTicksLimit: 12 } }
            }
          }
        })
      }

      if (categoryChartInstance) {
        categoryChartInstance.destroy()
        categoryChartInstance = null
      }

      const categoryData = data?.categoryData || categoryPerformance.value || []
      if (categoryChart.value && categoryData.length > 1) {
        const ctx2 = categoryChart.value.getContext('2d')
        const categoryLabels = categoryData.map(item => item.categoryName)
        const categoryRevenues = categoryData.map(item => Number(item.revenue) || 0)
        const categoryTotal = categoryRevenues.reduce((sum, value) => sum + value, 0)
        
        categoryChartInstance = new Chart(ctx2, {
          type: 'doughnut',
          data: {
            labels: categoryLabels,
            datasets: [{
              data: categoryRevenues,
              backgroundColor: ['#a8372a', '#1c1917', '#c8a06a', '#7b8374', '#b9a99c'],
              borderWidth: 0,
              hoverOffset: 4
            }]
          },
          options: {
            responsive: true,
            maintainAspectRatio: false,
            cutout: '65%',
            plugins: {
              legend: {
                position: 'bottom',
                labels: { usePointStyle: true, padding: 20, color: textColor, font: { size: 12 } }
              },
              tooltip: {
                callbacks: {
                  label: (context) => {
                    const revenue = Number(context.raw) || 0
                    const share = categoryTotal > 0 ? (revenue / categoryTotal) * 100 : 0
                    return `${context.label}: ${formatCurrency(revenue)} (${share.toFixed(1)}%)`
                  }
                }
              }
            }
          }
        })
      }

      if (channelChartInstance) {
        channelChartInstance.destroy()
        channelChartInstance = null
      }
      const channels = visibleChannels.value
      if (channelChart.value && channels.length) {
        channelChartInstance = new Chart(channelChart.value.getContext('2d'), {
          type: 'doughnut',
          data: {
            labels: channels.map(channel => channel.tenKenh),
            datasets: [{
              data: channels.map(channel => Number(channel.doanhThu) || 0),
              backgroundColor: channels.map(channel => channelColor(channel.maKenh)),
              borderWidth: 0,
              hoverOffset: 4
            }]
          },
          options: {
            responsive: true,
            maintainAspectRatio: false,
            cutout: '68%',
            plugins: {
              legend: { display: false },
              tooltip: {
                callbacks: {
                  label: (context) => {
                    const channel = channels[context.dataIndex]
                    return `${context.label}: ${formatCurrency(context.raw)} (${channel?.tiTrong || 0}%)`
                  }
                }
              }
            }
          }
        })
      }
    }

    const parseLocalIsoDate = (value) => {
      if (!/^\d{4}-\d{2}-\d{2}$/.test(value || '')) return null
      const [year, month, day] = value.split('-').map(Number)
      const date = new Date(year, month - 1, day)
      return date.getFullYear() === year && date.getMonth() === month - 1 && date.getDate() === day ? date : null
    }

    const handleRangePresetChange = () => {
      rangeError.value = ''
      if (rangePreset.value === 'custom') return
      const end = new Date()
      const start = new Date(end)
      if (rangePreset.value === 'today') {
        // Keep start and end on today.
      } else if (rangePreset.value === '7') start.setDate(start.getDate() - 6)
      else if (rangePreset.value === 'month') start.setDate(1)
      else if (rangePreset.value === 'quarter') start.setMonth(Math.floor(start.getMonth() / 3) * 3, 1)
      else if (rangePreset.value === 'ytd') start.setMonth(0, 1)
      else start.setDate(start.getDate() - Number(rangePreset.value) + 1)
      customStartDate.value = toLocalIsoDate(start)
      customEndDate.value = toLocalIsoDate(end)
    }

    const setQuickRange = (preset) => {
      rangePreset.value = preset
      handleRangePresetChange()
    }

    const resetDashboardRange = () => {
      setQuickRange('30')
      applyDashboardRange()
    }

    const applyDashboardRange = async () => {
      rangeError.value = ''
      const start = parseLocalIsoDate(customStartDate.value)
      const end = parseLocalIsoDate(customEndDate.value)
      if (!start || !end) {
        rangeError.value = 'Vui lòng chọn ngày bắt đầu và ngày kết thúc hợp lệ.'
        return
      }
      if (start > end) {
        rangeError.value = 'Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.'
        return
      }

      if (end > new Date(`${todayIsoDate}T00:00:00`)) {
        rangeError.value = 'Ngày kết thúc không được ở tương lai.'
        return
      }

      const previousStartDate = appliedStartDate.value
      const previousEndDate = appliedEndDate.value
      const previousLabel = appliedRangeLabel.value
      const rangeLabels = {
        today: 'hôm nay',
        '7': '7 ngày qua',
        month: 'tháng này',
        quarter: 'quý này',
        ytd: 'từ đầu năm',
        '30': '30 ngày gần nhất',
        '90': '90 ngày gần nhất',
        '365': '12 tháng gần nhất',
        custom: 'khoảng tùy chọn'
      }
      const nextLabel = rangeLabels[rangePreset.value] || 'khoảng tùy chọn'
      loadingRange.value = true
      try {
        const loaded = await loadDashboardData(customStartDate.value, customEndDate.value)
        if (loaded) {
          appliedStartDate.value = customStartDate.value
          appliedEndDate.value = customEndDate.value
          appliedRangeLabel.value = nextLabel
        } else {
          rangeError.value = 'Không tải được dữ liệu cho khoảng ngày đã chọn; vẫn giữ nguyên kỳ thống kê trước đó.'
          await loadDashboardData(previousStartDate, previousEndDate)
          appliedStartDate.value = previousStartDate
          appliedEndDate.value = previousEndDate
          appliedRangeLabel.value = previousLabel
        }
      } finally {
        loadingRange.value = false
      }
    }

    const updateData = async () => {
      rangeError.value = ''
      const loaded = await loadDashboardData()
      if (!loaded) rangeError.value = 'Không thể làm mới dữ liệu thống kê. Vui lòng thử lại.'
    }
    const changeRevenuePeriod = async (period) => {
      const previousPeriod = revenuePeriod.value
      revenuePeriod.value = period
      try {
        await initCharts(loadedDashboardData.value)
        rangeError.value = ''
      } catch (error) {
        revenuePeriod.value = previousPeriod
        rangeError.value = 'Không thể tải biểu đồ theo kỳ đã chọn. Vui lòng thử lại.'
        await initCharts(loadedDashboardData.value)
      }
    }

    const navigateToProducts = () => router.push('/san-pham')
    const navigateToInvoices = () => router.push('/hoa-don')

    const exportReport = async () => {
      try {
        const workbook = XLSX.utils.book_new()
        const overviewRows = [
          ['Chỉ số', 'Giá trị'],
          ['Khoảng thống kê', `${appliedStartDate.value} – ${appliedEndDate.value}`],
          ['Giá trị đơn hợp lệ', Number(stats.value.totalRevenue) || 0],
          ['Đơn hoàn tất', Number(stats.value.completedOrders) || 0],
          ['Tổng đơn hợp lệ', Number(stats.value.totalOrders) || 0],
          ['Khách hàng mới', Number(stats.value.newCustomers) || 0],
          ['Giá trị đơn trung bình', averageOrderValue.value]
        ]
        XLSX.utils.book_append_sheet(workbook, XLSX.utils.aoa_to_sheet(overviewRows), 'Tong quan')
        XLSX.utils.book_append_sheet(workbook, XLSX.utils.json_to_sheet(topProducts.value.map(({ name, sku, category, sold, revenue, growth }) => ({
          'Sản phẩm': name, 'Mã sản phẩm': sku, 'Thể loại': category, 'Đã bán': sold, 'Giá trị trước giảm': revenue, 'Tăng trưởng (%)': growth ?? 'Mới'
        }))), 'San pham ban chay')
        XLSX.utils.book_append_sheet(workbook, XLSX.utils.json_to_sheet(revenueBreakdown.value.theoKenh || []), 'Kenh ban')
        XLSX.writeFile(workbook, `STRIKER-bao-cao-${appliedStartDate.value}-${appliedEndDate.value}.xlsx`)
      } catch (error) {
        console.error('Không thể xuất báo cáo:', error)
        rangeError.value = 'Không thể xuất báo cáo lúc này. Vui lòng thử lại.'
      }
    }

    onMounted(() => {
      updateData()
      themeObserver = new MutationObserver(refreshChartContrast)
      themeObserver.observe(document.body, { attributes: true, attributeFilter: ['class'] })
      themeObserver.observe(document.documentElement, { attributes: true, attributeFilter: ['class'] })
    })
    onUnmounted(() => {
      themeObserver?.disconnect()
      revenueChartInstance?.destroy()
      categoryChartInstance?.destroy()
      channelChartInstance?.destroy()
    })

    return {
      rangePreset, quickRanges, rangeOptions, setQuickRange, todayIsoDate, customStartDate, customEndDate, appliedStartDate, appliedEndDate,
      appliedRangeLabel, rangeError, loadingRange, handleRangePresetChange, applyDashboardRange,
      resetDashboardRange,
      revenuePeriod, stats, topProducts, recentOrders, categoryPerformance,
      revenueBreakdown, visibleChannels, channelOnlineShare, hasChannelTrend, hasOtherChannel, channelColor, formatDayMonth, compactCurrency, productColumns, orderColumns, averageOrderValue, revenueChart,
      categoryChart, channelChart, breadcrumbItems, breadcrumbActions, formatCurrency,
      formatDate, handleProductImageError, updateData, changeRevenuePeriod, navigateToProducts,
      navigateToInvoices, exportReport
    }
  }
}
</script>

<style>
.dashboard-page .category-performance-layout {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}
.dashboard-page .category-performance-layout > h3 {
  margin: 0;
  line-height: 1.25;
}
.dashboard-page .report-filter-layout { display:flex; flex-direction:column; gap:12px; }
.dashboard-page .filter-left { display:flex; flex-wrap:wrap; align-items:flex-end; gap:10px; }
.dashboard-page .filter-left > label { min-width:140px; }
.dashboard-page .quick-range-group { display:flex; flex-wrap:wrap; gap:5px; padding:4px; border:1px solid #e8e2dc; border-radius:7px; background:#faf9f7; }
.dashboard-page .quick-range-button { min-height:34px; padding:0 12px; border:0; border-radius:5px; background:transparent; color:#756b62; font-size:.75rem; font-weight:600; cursor:pointer; }
.dashboard-page .quick-range-button:hover { color:#a8372a; }
.dashboard-page .quick-range-button.active { background:#1c1917; color:#fff; }
.dashboard-page .filter-current-range { margin:0; }
.dashboard-page {
  min-height: auto !important;
  padding: 0 !important;
  background: transparent;
  color: #1c1917;
  text-align: left;
}
.dashboard-page .bg-white {
  background-color: #fff !important;
  color: #1c1917;
  border-color: #e8e2dc !important;
  border-radius: 8px !important;
  box-shadow: 0 2px 12px rgba(28, 25, 23, .045) !important;
}
.dashboard-page h3,
.dashboard-page .text-slate-800,
.dashboard-page .text-slate-900 {
  color: #1c1917 !important;
}
.dashboard-page .text-slate-500,
.dashboard-page .text-slate-600 {
  color: #756b62 !important;
}
.dashboard-page > .mb-4 { margin: 0 0 14px !important; padding: 10px 13px; border-left: 3px solid #a8372a; background: #fff; color: #756b62 !important; font-size: .8rem !important; }
.dashboard-page > section[aria-label="Lọc khoảng thời gian thống kê"] { margin-bottom: 16px !important; border-color: #e8e2dc !important; border-radius: 8px !important; box-shadow: 0 2px 12px rgba(28,25,23,.045) !important; }
.dashboard-page .grid { gap: 14px !important; }
.dashboard-page .grid > .bg-white { min-height: 112px; padding: 18px !important; }
.dashboard-page .dashboard-kpi-grid > .bg-white:first-child { background:#1c1917 !important; border-color:#1c1917 !important; color:#fff !important; }
.dashboard-page .dashboard-kpi-grid > .bg-white:first-child h3 { color:#fff !important; }
.dashboard-page .dashboard-kpi-grid > .bg-white:first-child p { color:#c9c1ba !important; }
.dashboard-page .dashboard-kpi-grid > .bg-white > .absolute { display:none !important; }
.dashboard-page .dashboard-kpi-grid > .bg-white > .text-4xl { width:42px; height:42px; display:grid; place-items:center; flex:none; border:1px solid #eee8e2; border-radius:7px; background:#faf8f6; color:#a8372a !important; font-size:1.28rem; opacity:1; }
.dashboard-page .dashboard-kpi-grid > .bg-white:first-child > .text-4xl { border-color:#a8372a; background:#a8372a; color:#fff !important; }
.dashboard-page .category-pill { display:inline-flex; align-items:center; max-width:100%; padding:4px 10px; border:1px solid #e8e2dc; border-radius:999px; background:#faf8f6; color:#756b62; font-size:.75rem; font-weight:600; white-space:nowrap; }
.dashboard-page .xl\:grid-cols-3 > .bg-white { padding: 20px !important; }
.dashboard-page .rounded-2xl { border-radius: 8px !important; }
.dashboard-page .shadow-sm { box-shadow: 0 2px 12px rgba(28,25,23,.045) !important; }
.dashboard-page .text-\[\#ff3b18\] { color: #a8372a !important; }
.dashboard-page .bg-\[\#ff3b18\] { background-color: #a8372a !important; }
.dashboard-page .text-emerald-600 { color: #566e59 !important; }
.dashboard-page .text-blue-500 { color: #a8372a !important; }
.dashboard-page .text-orange-500 { color: #a8372a !important; }
.dashboard-page .bg-gray-100 { background-color: #f5f3f0 !important; }
.dashboard-page .border-gray-100 { border-color: #e8e2dc !important; }
.dashboard-page .category-performance-layout { gap: 1rem; }
.dashboard-page .category-performance-layout > h3 { font-family: 'Playfair Display', Georgia, serif; font-weight: 500; font-size: 1.2rem; }
.dashboard-page .sales-analysis-grid { display:grid; grid-template-columns:minmax(0,2.15fr) minmax(285px,.85fr); gap:16px; align-items:stretch; }
.dashboard-page .sales-chart-card,.dashboard-page .channel-share-card,.dashboard-page .category-card { min-width:0; padding:24px !important; }
.dashboard-page .sales-chart-heading { display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:14px; }
.dashboard-page .sales-chart-heading h3,.dashboard-page .channel-share-card > h3 { margin:0; font-family:'Playfair Display',Georgia,serif; font-size:1.35rem; font-weight:500; }
.dashboard-page .sales-chart-controls { display:flex; align-items:center; justify-content:flex-end; flex-wrap:wrap; gap:14px; }
.dashboard-page .channel-legend { display:flex; align-items:center; gap:16px; color:#1c1917; font-size:.9rem; }
.dashboard-page .channel-legend span { display:inline-flex; align-items:center; gap:7px; white-space:nowrap; }
.dashboard-page .legend-dot { width:10px; height:10px; display:inline-block; border-radius:3px; }
.dashboard-page .legend-online { background:#a8372a; }
.dashboard-page .legend-pos { background:#1c1917; }
.dashboard-page .legend-other { background:#9a8f86; }
.dashboard-page .channel-legend-total { color:#756b62; font-size:.9rem; }
.dashboard-page .chart-range-label { margin:4px 0 0; color:#8b8178; font-size:.85rem; }
.dashboard-page .chart-data-note { margin:8px 0 0; color:#8b8178; font-size:.8rem; }
.dashboard-page .sales-chart-card canvas { display:block; }
.dashboard-page .channel-share-card { display:flex; flex-direction:column; }
.dashboard-page .channel-share-subtitle { margin:5px 0 0; color:#8b8178; font-size:.88rem; }
.dashboard-page .channel-doughnut { position:relative; width:100%; max-width:250px; height:205px; margin:18px auto 20px; }
.dashboard-page .channel-center { position:absolute; inset:0; display:flex; flex-direction:column; justify-content:center; align-items:center; pointer-events:none; }
.dashboard-page .channel-center strong { color:#1c1917; font-size:1.8rem; line-height:1; font-weight:750; }
.dashboard-page .channel-center span { margin-top:3px; color:#8b8178; font-size:.83rem; }
.dashboard-page .channel-empty { display:grid; flex:1; place-items:center; min-height:270px; color:#8b8178; text-align:center; font-size:.95rem; }
.dashboard-page .channel-breakdown-list { display:flex; flex-direction:column; gap:8px; }
.dashboard-page .channel-breakdown-row { display:grid; grid-template-columns:10px minmax(85px,1fr) auto auto; align-items:center; gap:9px; min-height:48px; padding:9px 11px; border:1px solid #e8e2dc; border-radius:6px; background:#faf9f7; }
.dashboard-page .channel-color-dot { width:9px; height:9px; border-radius:50%; }
.dashboard-page .channel-breakdown-name { overflow:hidden; color:#1c1917; font-size:.84rem; font-weight:600; text-overflow:ellipsis; white-space:nowrap; }
.dashboard-page .channel-breakdown-value { color:#1c1917; font-size:.84rem; white-space:nowrap; }
.dashboard-page .channel-breakdown-share { color:#8b8178; font-size:.78rem; text-align:right; }
.dashboard-page .text-lg.font-bold { font-family: 'Playfair Display', Georgia, serif; font-size: 1.35rem; font-weight: 500; }
.dashboard-page .text-2xl.font-extrabold { font-size: 1.7rem; }
.dashboard-page .text-4xl { font-size: 2.2rem; }
.dashboard-page .dashboard-kpi-grid > .bg-white { min-height:132px; }
.dashboard-page .quick-range-button { min-height:38px; font-size:.84rem; }
.dashboard-page table { font-size:.9rem; }
.dashboard-page :is(.page-title) { font-size:clamp(2rem, 2.5vw, 2.35rem) !important; }
.dashboard-page .overflow-x-auto { border-radius: 6px; }
.dashboard-page :is(.breadcrumb-container) { border: 1px solid #e8e2dc !important; border-radius: 8px !important; background: #fff !important; box-shadow: 0 2px 12px rgba(28,25,23,.045) !important; backdrop-filter: none !important; }
.dashboard-page :is(.breadcrumb-content) { padding: 12px 18px !important; }
.dashboard-page :is(.page-info) { padding: 6px 20px 18px !important; }
.dashboard-page :is(.page-title) { font-family: var(--striker-font-display, 'Playfair Display', Georgia, serif) !important; font-size: clamp(2rem, 2.5vw, 2.35rem) !important; font-weight: 500 !important; letter-spacing: -.035em; }
.dashboard-page :is(.stat-item) { border: 1px solid #e8e2dc !important; border-radius: 6px !important; box-shadow: none !important; padding: 10px 12px !important; }
.dashboard-page :is(.stat-icon) { color: #a8372a !important; }
body.dark .dashboard-page {
  background: transparent;
  color: #f1f5f9;
}
body.dark .dashboard-page .bg-white {
  background-color: #1e293b !important;
  color: #f1f5f9;
}
body.dark .dashboard-page h3,
body.dark .dashboard-page .text-slate-800,
body.dark .dashboard-page .text-slate-900 {
  color: #f1f5f9 !important;
}
body.dark .dashboard-page .text-slate-500,
body.dark .dashboard-page .text-slate-600 {
  color: #cbd5e1 !important;
}
body.dark .dashboard-page > .mb-4 { background:#1f2937; color:#cbd5e1 !important; }
body.dark .dashboard-page :is(.breadcrumb-container) { background:#1f2937 !important; border-color:#374151 !important; }
body.dark .dashboard-page :is(.stat-item) { background:#273449 !important; border-color:#374151 !important; }
body.dark .dashboard-page .grid > .bg-white { border-color:#374151 !important; }
body.dark .dashboard-page .channel-breakdown-row { background:#273449; border-color:#374151; }
body.dark .dashboard-page .channel-breakdown-name, body.dark .dashboard-page .channel-breakdown-value, body.dark .dashboard-page .channel-center strong { color:#f1f5f9; }
body.dark .dashboard-page .sales-analysis-grid > section, body.dark .dashboard-page .category-card { border-color:#374151 !important; }
@media (max-width: 1000px) { .dashboard-page .sales-analysis-grid { grid-template-columns:1fr; } .dashboard-page .channel-share-card { min-height:unset; } .dashboard-page .channel-doughnut { height:220px; } }
@media (max-width: 900px) { .dashboard-page .filter-left { align-items:stretch; } .dashboard-page .filter-left > label { flex:1 1 145px; } .dashboard-page .quick-range-group { flex:1 1 100%; } }
@media (max-width: 700px) { .dashboard-page .sales-chart-card,.dashboard-page .channel-share-card,.dashboard-page .category-card { padding:17px !important; } .dashboard-page .sales-chart-heading { align-items:flex-start; flex-direction:column; } .dashboard-page .sales-chart-controls { justify-content:flex-start; width:100%; } .dashboard-page .channel-legend { gap:10px; font-size:.8rem; } .dashboard-page .channel-breakdown-row { grid-template-columns:10px minmax(65px,1fr) auto auto; gap:7px; padding:8px; } .dashboard-page .channel-breakdown-value { font-size:.76rem; } }

/* Keep analytics controls and typography on the same visual system as Overview. */
.dashboard-page { font-family: var(--striker-font-ui, 'Be Vietnam Pro', sans-serif) !important; }
.dashboard-page :is(button, input, select, table) { font-family: inherit; }
.dashboard-page :is(.breadcrumb-container) { margin-bottom: 18px !important; }
.dashboard-page :is(.breadcrumb-link, .breadcrumb-current) { font-family: var(--striker-font-ui, 'Be Vietnam Pro', sans-serif) !important; }
.dashboard-page :is(.breadcrumb-link.home-link) { color: #a8372a !important; }
.dashboard-page :is(.breadcrumb-link:hover) { color: #872b22 !important; background: #f8efed !important; }
.dashboard-page :is(.page-info) { padding: 0 !important; background: #fff !important; }
.dashboard-page :is(.page-header) { padding: 18px 24px !important; gap: 16px !important; }
.dashboard-page :is(.page-title) { margin-bottom: 5px !important; line-height: 1.12 !important; }
.dashboard-page :is(.page-description) { color: #756b62 !important; font-size: .92rem !important; }
.dashboard-page :is(.action-btn.primary) { background: #1c1917 !important; border-color: #1c1917 !important; border-radius: 5px !important; }
.dashboard-page :is(.action-btn.primary:hover:not(:disabled)) { background: #a8372a !important; border-color: #a8372a !important; }
.dashboard-page > section[aria-label="Lọc khoảng thời gian thống kê"] { padding: 16px 18px !important; }
.dashboard-page .filter-left { display: grid; grid-template-columns: max-content minmax(180px, .9fr) minmax(160px, 1fr) minmax(160px, 1fr) max-content; align-items: end; gap: 12px; }
.dashboard-page .filter-left > label { min-width: 0; gap: 6px !important; color: #756b62 !important; font-size: .78rem !important; font-weight: 600 !important; }
.dashboard-page .filter-left select,
.dashboard-page .filter-left input { width: 100%; min-width: 0; min-height: 42px; border-color: #e8e2dc !important; border-radius: 5px !important; color: #1c1917 !important; font-size: .84rem !important; box-shadow: none !important; }
.dashboard-page .filter-left select:focus,
.dashboard-page .filter-left input:focus { border-color: #a8372a !important; outline: 2px solid rgb(168 55 42 / 12%); }
.dashboard-page .quick-range-group { min-height: 42px; align-items: center; gap: 3px; padding: 3px; border-color: #e8e2dc; border-radius: 5px; background: #faf8f6; white-space: nowrap; }
.dashboard-page .quick-range-button { min-height: 34px; padding: 0 11px; border-radius: 4px; color: #756b62; font-size: .8rem; }
.dashboard-page .quick-range-button:hover { background: #f4e9e6; color: #872b22; }
.dashboard-page .quick-range-button.active { background: #1c1917; color: #fff; }
.dashboard-page .filter-left > button { min-height: 42px; padding: 0 19px !important; border: 1px solid #a8372a; border-radius: 5px !important; background: #a8372a !important; color: #fff !important; font-size: .86rem; }
.dashboard-page .filter-left > button:hover:not(:disabled) { background: #872b22 !important; }
.dashboard-page .filter-left > button:disabled { cursor: wait; }
.dashboard-page .dashboard-kpi-grid { gap: 14px !important; margin-bottom: 22px !important; }
.dashboard-page .dashboard-kpi-grid > .bg-white { min-width: 0; min-height: 124px; gap: 14px !important; padding: 17px !important; }
.dashboard-page .dashboard-kpi-grid > .bg-white h3 { overflow-wrap: normal; font-size: clamp(1.18rem, 1.5vw, 1.55rem) !important; line-height: 1.2; }
.dashboard-page .dashboard-kpi-grid > .bg-white p { margin-bottom: 0 !important; line-height: 1.4; }
.dashboard-page .sales-analysis-grid { gap: 14px; margin-bottom: 22px !important; }
.dashboard-page .sales-chart-card,
.dashboard-page .channel-share-card,
.dashboard-page .category-card { border-radius: 8px !important; }
.dashboard-page .sales-chart-heading h3,
.dashboard-page .channel-share-card > h3,
.dashboard-page .category-performance-layout > h3 { color: #1c1917 !important; }
.dashboard-page .sales-chart-controls button { font-family: var(--striker-font-ui, 'Be Vietnam Pro', sans-serif) !important; }
.dashboard-page .chart-range-label,
.dashboard-page .channel-share-subtitle { font-family: var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); }
.dashboard-page .category-card { margin-bottom: 22px !important; }
.dashboard-page table { font-family: var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); }
.dashboard-page .dashboard-kpi-grid > .bg-white:first-child h3 { color: #fff !important; }
.dashboard-page .dashboard-kpi-grid > .bg-white:first-child p { color: #c9c1ba !important; }
body.dark .dashboard-page > section[aria-label="Lọc khoảng thời gian thống kê"] { background: #1e293b !important; border-color: #374151 !important; }
body.dark .dashboard-page .filter-left > label { color: #cbd5e1 !important; }
body.dark .dashboard-page .filter-left select,
body.dark .dashboard-page .filter-left input { background: #273449 !important; border-color: #475569 !important; color: #f1f5f9 !important; }
body.dark .dashboard-page .quick-range-group { background: #273449; border-color: #475569; }
body.dark .dashboard-page .quick-range-button { color: #cbd5e1; }
body.dark .dashboard-page .quick-range-button.active { background: #a8372a; color: #fff; }
body.dark .dashboard-page :is(.page-info) { background: #1e293b !important; }
body.dark .dashboard-page :is(.page-description) { color: #cbd5e1 !important; }
@media (max-width: 1120px) {
  .dashboard-page .filter-left { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .dashboard-page .quick-range-group { grid-column: 1 / -1; justify-content: flex-start; }
  .dashboard-page .filter-left > button { justify-self: start; }
}
@media (max-width: 700px) {
  .dashboard-page :is(.breadcrumb-content) { padding: 10px 14px !important; }
  .dashboard-page :is(.page-header) { padding: 16px !important; }
  .dashboard-page .filter-left { grid-template-columns: 1fr; gap: 10px; }
  .dashboard-page .quick-range-group { grid-column: auto; display: grid; grid-template-columns: repeat(2, minmax(0,1fr)); }
  .dashboard-page .quick-range-button { padding: 0 8px; }
  .dashboard-page .filter-left > button { width: 100%; }
  .dashboard-page .dashboard-kpi-grid > .bg-white { min-height: 104px; }
}
</style>
