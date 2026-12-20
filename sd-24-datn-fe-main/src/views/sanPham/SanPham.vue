<template>
  <div class="ui-page">
    <div class="ui-header">
      <div>
        <span class="product-eyebrow">SẢN PHẨM</span>
        <h1 class="ui-title">Quản lý <em>sản phẩm</em></h1>
        <p class="ui-sub">{{ totalElements }} sản phẩm</p>
      </div>
      <button class="ui-btn primary" @click="router.push('/san-pham/them')">
        <iconify-icon icon="solar:add-square-linear"></iconify-icon> Thêm sản phẩm
      </button>
    </div>

    <section class="product-overview" aria-label="Tổng quan kết quả sản phẩm">
      <article class="product-overview-card"><span>Sản phẩm khớp bộ lọc</span><strong>{{ totalElements.toLocaleString('vi-VN') }}</strong><small>Toàn bộ kết quả hiện tại</small></article>
      <article class="product-overview-card"><span>Biến thể đang bán</span><strong>{{ currentPageSummary.activeVariants.toLocaleString('vi-VN') }}</strong><small>Trong {{ products.length }} sản phẩm ở trang này</small></article>
      <article class="product-overview-card"><span>Tồn kho</span><strong>{{ currentPageSummary.stock.toLocaleString('vi-VN') }}</strong><small>Tổng số lượng trên trang hiện tại</small></article>
      <article class="product-overview-card"><span>Đã bán</span><strong>{{ currentPageSummary.sold.toLocaleString('vi-VN') }}</strong><small>Tổng số lượng trên trang hiện tại</small></article>
    </section>

    <div class="ui-panel">
      <div class="ui-filters ui-filters-quick">
        <div class="ui-field">
          <label>Tìm kiếm</label>
          <input v-model="filters.keyword" class="ui-input" placeholder="Mã hoặc tên sản phẩm" />
        </div>
        <div class="ui-field">
          <label>Thể loại</label>
          <select v-model="filters.idDanhMuc" class="ui-select">
            <option value="">Tất cả thể loại</option>
            <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.tenDanhMuc }}</option>
          </select>
        </div>
        <div class="ui-field">
          <label>Trạng thái</label>
          <select v-model="filters.trangThai" class="ui-select">
            <option value="">Tất cả</option>
            <option value="active">Hoạt động</option>
            <option value="inactive">Ngừng hoạt động</option>
          </select>
        </div>
        <div class="ui-filter-actions">
          <button class="ui-btn" type="button" :aria-expanded="showAdvancedFilters" @click="showAdvancedFilters = !showAdvancedFilters">{{ showAdvancedFilters ? 'Ẩn bộ lọc thêm' : 'Bộ lọc thêm' }}</button>
          <button class="ui-btn" type="button" @click="resetFilters">Đặt lại</button>
        </div>
      </div>
      <div v-if="showAdvancedFilters" class="ui-filters ui-filters-advanced">
        <div class="ui-field">
          <label>Thương hiệu</label>
          <select v-model="filters.idThuongHieu" class="ui-select">
            <option value="">Tất cả</option>
            <option v-for="b in brands" :key="b.id" :value="b.id">{{ b.tenThuongHieu }}</option>
          </select>
        </div>
        <div class="ui-field">
          <label>Chất liệu</label>
          <select v-model="filters.idChatLieu" class="ui-select">
            <option value="">Tất cả</option>
            <option v-for="m in materials" :key="m.id" :value="m.id">{{ m.tenChatLieu }}</option>
          </select>
        </div>
        <div class="ui-field">
          <label>Khoảng giá</label>
          <select v-model="khoangGia" class="ui-select" @change="applyKhoangGia">
            <option value="">Tất cả</option>
            <option v-for="k in KHOANG_GIA" :key="k.value" :value="k.value">{{ k.label }}</option>
            <option value="custom">Tự nhập...</option>
          </select>
        </div>
        <div class="ui-field">
          <label>Giá từ (đ)</label>
          <CurrencyInput v-model="filters.minGia" class="ui-input" :class="{ invalid: giaError }" placeholder="Ví dụ: 100.000" aria-label="Giá từ, đơn vị đồng" @update:model-value="khoangGia = 'custom'" />
        </div>
        <div class="ui-field">
          <label>Giá đến (đ)</label>
          <CurrencyInput v-model="filters.maxGia" class="ui-input" :class="{ invalid: giaError }" placeholder="Không giới hạn" aria-label="Giá đến, đơn vị đồng" @update:model-value="khoangGia = 'custom'" />
          <span v-if="giaError" class="ui-error">{{ giaError }}</span>
        </div>
      </div>
    </div>

    <div class="ui-panel">
      <div class="ui-table-wrap">
        <table class="ui-table">
          <thead>
            <tr>
              <th style="width:50px">STT</th>
              <th style="width:70px">Ảnh</th>
              <th style="width:90px">Mã</th>
              <th style="min-width:240px">Tên sản phẩm</th>
              <th>Thương hiệu</th>
              <th>Thể loại</th>
              <th class="num">Giá bán</th>
              <th class="num">Tồn kho</th>
              <th class="num">Đã bán</th>
              <th>Trạng thái</th>
              <th style="width:150px">Hành động</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="loading"><td colspan="11" class="ui-empty">Đang tải...</td></tr>
            <tr v-else-if="!products.length"><td colspan="11" class="ui-empty">Không có sản phẩm phù hợp.</td></tr>
            <tr v-for="(p, i) in products" :key="p.id">
              <td>{{ page * size + i + 1 }}</td>
              <td><img v-if="p.urlAnhDaiDien" :src="imageUrl(p.urlAnhDaiDien)" class="ui-thumb" alt="" @error="onImgError" /><div v-else class="ui-thumb"></div></td>
              <td>{{ p.ma }}</td>
              <td>
                <span class="ui-link" @click="openDetail(p)">{{ p.tenSanPham }}</span>
                <div class="ui-hint">{{ p.activeVariants }}/{{ p.totalVariants }} biến thể đang bán<span v-if="p.soBienTheHetHang"> · {{ p.soBienTheHetHang }} hết hàng</span></div>
              </td>
              <td>{{ p.tenThuongHieu || '—' }}</td>
              <td>{{ p.tenDanhMuc || '—' }}</td>
              <td class="num">{{ giaText(p) }}</td>
              <td class="num">{{ p.tongSoLuongTonKho }}</td>
              <td class="num">{{ p.tongSoLuongDaBan }}</td>
              <td><span class="ui-badge" :class="{ on: p.trangThai }">{{ p.trangThai ? 'Hoạt động' : 'Ngừng hoạt động' }}</span></td>
              <td>
                <div style="display:flex;gap:6px;align-items:center">
                  <button class="ui-btn icon" title="Xem chi tiết" @click="openDetail(p)"><iconify-icon icon="solar:eye-linear"></iconify-icon></button>
                  <button class="ui-btn icon" title="Sửa" @click="router.push(`/san-pham/sua/${p.id}`)"><iconify-icon icon="solar:pen-linear"></iconify-icon></button>
                  <label class="ui-switch" :title="p.trangThai ? 'Chuyển sang Ngừng hoạt động' : 'Chuyển sang Hoạt động'">
                    <input type="checkbox" :checked="p.trangThai" @change="toggle(p, $event)" /><span></span>
                  </label>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="ui-pager">
        <span>Trang {{ page + 1 }} / {{ Math.max(totalPages, 1) }}</span>
        <div class="pages">
          <select v-model.number="size" class="ui-select" style="width:auto">
            <option :value="10">10 / trang</option>
            <option :value="20">20 / trang</option>
            <option :value="50">50 / trang</option>
          </select>
          <button class="ui-btn sm" :disabled="page === 0" @click="page--">Trước</button>
          <button class="ui-btn sm" :disabled="page + 1 >= totalPages" @click="page++">Sau</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useToast } from 'vue-toastification'
import { useConfirm } from '@/composables/useConfirm.js'
import { productService, brandApi, categoryApi, materialApi, errorMessage, imageUrl, formatMoney } from '@/services/api/productAPI.js'
import CurrencyInput from '@/components/CurrencyInput.vue'

const router = useRouter()
const toast = useToast()
const { confirm } = useConfirm()

const products = ref([])
const loading = ref(false)
const page = ref(0)
const size = ref(10)
const totalPages = ref(0)
const totalElements = ref(0)
const showAdvancedFilters = ref(false)
const filters = reactive({ keyword: '', idThuongHieu: '', idDanhMuc: '', idChatLieu: '', trangThai: '', minGia: '', maxGia: '' })
const KHOANG_GIA = [
  { value: '0-300000', label: 'Dưới 300.000đ' },
  { value: '300000-500000', label: '300.000đ – 500.000đ' },
  { value: '500000-800000', label: '500.000đ – 800.000đ' },
  { value: '800000-1200000', label: '800.000đ – 1.200.000đ' },
  { value: '1200000-', label: 'Trên 1.200.000đ' }
]
const khoangGia = ref('')
const applyKhoangGia = () => {
  if (khoangGia.value === 'custom') return
  const [min, max] = (khoangGia.value || '-').split('-')
  filters.minGia = min || ''
  filters.maxGia = max || ''
}
const giaError = computed(() => {
  const a = filters.minGia, b = filters.maxGia
  if ((a !== '' && Number(a) < 0) || (b !== '' && Number(b) < 0)) return 'Giá không được âm'
  if (a !== '' && b !== '' && Number(a) > Number(b)) return 'Giá từ phải nhỏ hơn hoặc bằng giá đến'
  return ''
})
const brands = ref([])
const categories = ref([])
const materials = ref([])
const currentPageSummary = computed(() => products.value.reduce((summary, product) => ({
  activeVariants: summary.activeVariants + (Number(product.activeVariants) || 0),
  stock: summary.stock + (Number(product.tongSoLuongTonKho) || 0),
  sold: summary.sold + (Number(product.tongSoLuongDaBan) || 0)
}), { activeVariants: 0, stock: 0, sold: 0 }))

const giaText = (p) => {
  if (p.giaBanThapNhat == null) return '—'
  return Number(p.giaBanThapNhat) === Number(p.giaBanCaoNhat)
    ? formatMoney(p.giaBanThapNhat)
    : `${formatMoney(p.giaBanThapNhat)} – ${formatMoney(p.giaBanCaoNhat)}`
}

const load = async () => {
  if (giaError.value) return
  loading.value = true
  try {
    const { data } = await productService.searchProducts({ ...filters, keyword: filters.keyword.trim(), page: page.value, size: size.value })
    products.value = data.content
    totalPages.value = data.totalPages
    totalElements.value = data.totalElements
  } catch (e) {
    toast.error(errorMessage(e, 'Không tải được danh sách sản phẩm'))
  } finally {
    loading.value = false
  }
}

let timer = null
watch(filters, () => { clearTimeout(timer); timer = setTimeout(() => { page.value = 0; load() }, 300) })
watch(page, load)
watch(size, () => { if (page.value === 0) load(); else page.value = 0 })

const resetFilters = () => { khoangGia.value = ''; Object.assign(filters, { keyword: '', idThuongHieu: '', idDanhMuc: '', idChatLieu: '', trangThai: '', minGia: '', maxGia: '' }) }
const openDetail = (p) => router.push(`/san-pham/chi-tiet/${p.id}`)
const onImgError = (e) => {
  if (e.target.getAttribute('src') !== '/placeholder-product.svg') e.target.src = '/placeholder-product.svg'
}

const toggle = async (p, event) => {
  const tat = p.trangThai
  const ok = await confirm({
    title: tat ? 'Ngừng hoạt động sản phẩm?' : 'Chuyển sản phẩm sang Hoạt động?',
    message: tat
      ? 'Sản phẩm và tất cả biến thể sẽ không còn bán tại quầy lẫn trên trang khách hàng.'
      : 'Sản phẩm và tất cả biến thể sẽ được bán trở lại.',
    details: [`${p.ma} - ${p.tenSanPham}`, `Số biến thể: ${p.totalVariants}`],
    confirmText: tat ? 'Ngừng hoạt động' : 'Hoạt động',
    tone: tat ? 'warning' : 'info'
  })
  if (!ok) { event.target.checked = p.trangThai; return }
  try {
    const { data } = await productService.toggleProductStatus(p.id)
    toast.success(data.message)
    load()
  } catch (e) {
    event.target.checked = p.trangThai
    toast.error(errorMessage(e))
  }
}

onMounted(async () => {
  load()
  try {
    const [b, c, m] = await Promise.all([brandApi.all(), categoryApi.all(), materialApi.all()])
    brands.value = b.data; categories.value = c.data; materials.value = m.data
  } catch { /* bộ lọc thuộc tính không bắt buộc */ }
})
</script>

<style scoped>
.ui-header { margin-bottom: 18px; align-items: end; }
.product-eyebrow { display:block; color:var(--accent); font-size:.66rem; font-weight:800; letter-spacing:.2em; margin-bottom:4px; }
.ui-title { font:500 2rem/1.08 'Playfair Display', Georgia, serif; letter-spacing:-.035em; }
.ui-panel { padding:16px; }
.product-overview { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:12px; margin-bottom:14px; }
.product-overview-card { display:flex; min-height:104px; flex-direction:column; justify-content:center; gap:4px; padding:14px 16px; border:1px solid var(--line); border-radius:7px; background:#fff; box-shadow:0 2px 10px rgba(28,25,23,.035); }
.product-overview-card span { color:#756b62; font-size:.875rem; }
.product-overview-card strong { color:var(--ink); font:500 1.45rem/1.2 'Playfair Display', Georgia, serif; }
.product-overview-card small { color:#82776e; font-size:.75rem; }
.product-overview-card:first-child { border-left:3px solid var(--accent); }
.ui-filters-quick { grid-template-columns: minmax(240px, 2fr) minmax(180px, 1fr) minmax(160px, 1fr) auto; }
.ui-filters-advanced { border-top: 1px solid var(--line); margin-top: 16px; padding-top: 16px; }
.ui-filter-actions { display: flex; align-items: end; gap: 8px; flex-wrap: wrap; }
.ui-page > .ui-panel:last-child { padding:16px; }
.ui-table-wrap { border-radius:6px; }
.ui-table { font-size:.875rem; }
.ui-table th { background:#faf9f7; color:#756b62; font-size:.75rem; letter-spacing:.045em; text-transform:uppercase; }
.ui-table td { padding:11px 10px; }
.ui-table tr:hover td { background:#fbf9f6; }
.ui-thumb { width:44px; height:44px; border-radius:5px; }
.ui-link { text-decoration:none; }
.ui-link:hover { color:var(--accent); }
.ui-badge.on { background:#edf4ed; border-color:#d8e7d8; color:#456449; }
.ui-filters .ui-field label { color:#756b62; font-size:.875rem; }
.ui-filter-actions .ui-btn { min-height:38px; }
@media (max-width: 1100px) { .ui-filters-quick { grid-template-columns:repeat(2,minmax(0,1fr)); } }
@media (max-width: 900px) { .product-overview { grid-template-columns:repeat(2,minmax(0,1fr)); } }
@media (max-width: 900px) { .ui-filters-quick { grid-template-columns: 1fr 1fr; } }
@media (max-width: 600px) { .ui-filters-quick { grid-template-columns: 1fr; } .product-overview { grid-template-columns:1fr 1fr; gap:8px; } .product-overview-card { min-height:90px; padding:10px; } .ui-title { font-size:1.65rem; } }
</style>
