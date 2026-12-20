<template>
  <div class="ui-page product-detail-page" v-if="product">
    <header class="product-detail-header">
      <div class="product-detail-heading">
        <p class="product-eyebrow">Sản phẩm <span>/</span> Chi tiết</p>
        <h1>{{ product.tenSanPham }}</h1>
        <div class="product-heading-meta">
          <span class="product-code">{{ product.ma }}</span>
          <span class="ui-badge" :class="{ on: product.trangThai }">{{ product.trangThai ? 'Hoạt động' : 'Ngừng hoạt động' }}</span>
        </div>
      </div>
      <div class="product-detail-actions">
        <button class="ui-btn" @click="router.push('/san-pham')"><iconify-icon icon="solar:arrow-left-linear"></iconify-icon> Danh sách</button>
        <button class="ui-btn" @click="router.push(`/san-pham/sua/${product.id}`)"><iconify-icon icon="solar:pen-linear"></iconify-icon> Sửa thông tin</button>
        <button class="ui-btn primary" @click="openAddVariants"><iconify-icon icon="solar:add-square-linear"></iconify-icon> Thêm biến thể</button>
      </div>
    </header>

    <section class="product-overview-card" aria-labelledby="product-overview-title">
      <div class="product-hero-image">
        <img v-if="product.urlAnhDaiDien" :src="imageUrl(product.urlAnhDaiDien)" :alt="product.tenSanPham" />
        <div v-else class="product-image-placeholder"><iconify-icon icon="solar:t-shirt-linear"></iconify-icon><span>Chưa có ảnh sản phẩm</span></div>
        <span class="product-image-label">Ảnh đại diện</span>
      </div>

      <div class="product-overview-content">
        <div class="product-overview-topline">
          <p class="product-eyebrow">{{ product.tenDanhMuc || 'Danh mục chưa cập nhật' }}</p>
          <span class="product-brand">{{ product.tenThuongHieu || 'Chưa có thương hiệu' }}</span>
        </div>
        <h2 id="product-overview-title">Thông tin bán hàng</h2>
        <p class="product-overview-code">Mã sản phẩm <strong>{{ product.ma }}</strong></p>

        <div class="product-price-box">
          <span>Giá bán theo biến thể</span>
          <strong>{{ giaText }}</strong>
        </div>

        <p class="product-description">{{ product.moTa || 'Sản phẩm chưa có mô tả.' }}</p>

        <dl class="product-attributes">
          <div><dt>Chất liệu</dt><dd>{{ product.tenChatLieu || '—' }}</dd></div>
          <div><dt>Màu sắc</dt><dd>{{ product.danhSachMauSac?.join(', ') || '—' }}</dd></div>
          <div><dt>Kích cỡ</dt><dd>{{ product.danhSachKichCo?.join(', ') || '—' }}</dd></div>
          <div><dt>Cập nhật lần cuối</dt><dd>{{ formatDate(product.ngayCapNhat, true) }}</dd></div>
        </dl>
        <p class="product-created-date">Ngày tạo: {{ formatDate(product.ngayTao, true) }}</p>
      </div>
    </section>

    <section class="product-stats" aria-label="Tổng quan tồn kho sản phẩm">
      <article class="product-stat-card">
        <span class="product-stat-icon"><iconify-icon icon="solar:layers-linear"></iconify-icon></span>
        <div><span>Biến thể đang bán</span><strong>{{ product.activeVariants }}<small> / {{ product.totalVariants }}</small></strong></div>
      </article>
      <article class="product-stat-card">
        <span class="product-stat-icon"><iconify-icon icon="solar:box-linear"></iconify-icon></span>
        <div><span>Tổng tồn kho</span><strong>{{ product.tongSoLuongTonKho }}</strong></div>
      </article>
      <article class="product-stat-card">
        <span class="product-stat-icon"><iconify-icon icon="solar:cart-large-2-linear"></iconify-icon></span>
        <div><span>Tổng đã bán</span><strong>{{ product.tongSoLuongDaBan }}</strong></div>
      </article>
      <article class="product-stat-card" :class="{ 'is-warning': Number(product.soBienTheHetHang) > 0 }">
        <span class="product-stat-icon"><iconify-icon icon="solar:danger-triangle-linear"></iconify-icon></span>
        <div><span>Biến thể hết hàng</span><strong>{{ product.soBienTheHetHang }}</strong></div>
      </article>
    </section>

    <!-- Biến thể -->
    <section class="ui-panel product-variants-panel">
      <div class="product-variants-heading">
        <div><p class="product-eyebrow">Quản lý tồn kho</p><h2>Chi tiết biến thể</h2><p>{{ totalElements }} biến thể phù hợp với bộ lọc hiện tại</p></div>
      </div>
      <div class="ui-filters variant-filters">
        <div class="ui-field">
          <label>Tìm kiếm</label>
          <input v-model="filters.search" class="ui-input" placeholder="Mã chi tiết sản phẩm" />
        </div>
        <div class="ui-field">
          <label>Màu sắc</label>
          <select v-model="filters.colorId" class="ui-select">
            <option value="">Tất cả</option>
            <option v-for="c in colorOptions" :key="c.id" :value="c.id">{{ c.ten }}</option>
          </select>
        </div>
        <div class="ui-field">
          <label>Kích cỡ</label>
          <select v-model="filters.sizeId" class="ui-select">
            <option value="">Tất cả</option>
            <option v-for="s in sizeOptions" :key="s.id" :value="s.id">{{ s.ten }}</option>
          </select>
        </div>
        <div class="ui-field">
          <label>Trạng thái</label>
          <select v-model="filters.status" class="ui-select">
            <option value="">Tất cả</option>
            <option value="active">Hoạt động</option>
            <option value="inactive">Ngừng hoạt động</option>
            <option value="out_of_stock">Hết hàng</option>
          </select>
        </div>
        <div class="ui-field">
          <label>Giá bán từ (đ)</label>
          <CurrencyInput v-model="filters.minSellingPrice" class="ui-input" placeholder="Ví dụ: 100.000" aria-label="Giá bán từ, đơn vị đồng" />
        </div>
        <div class="ui-field">
          <label>Giá bán đến (đ)</label>
          <CurrencyInput v-model="filters.maxSellingPrice" class="ui-input" placeholder="Không giới hạn" aria-label="Giá bán đến, đơn vị đồng" />
          <span v-if="priceError" class="ui-error">{{ priceError }}</span>
        </div>
        <div class="ui-field">
          <button class="ui-btn" @click="resetFilters">Đặt lại bộ lọc</button>
        </div>
      </div>

      <div class="ui-table-wrap">
        <table class="ui-table">
          <thead>
            <tr>
              <th style="width:50px">STT</th>
              <th style="width:70px">Ảnh</th>
              <th>Mã chi tiết</th>
              <th>Màu sắc</th>
              <th>Kích cỡ</th>
              <th class="num">Giá bán</th>
              <th class="num">Tồn kho</th>
              <th class="num">Đã bán</th>
              <th>Trạng thái</th>
              <th style="width:110px">Hành động</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="loadingVariants"><td colspan="10" class="ui-empty">Đang tải...</td></tr>
            <tr v-else-if="!variants.length"><td colspan="10" class="ui-empty">Không có biến thể phù hợp.</td></tr>
            <tr v-for="(v, i) in variants" :key="v.id">
              <td>{{ page * size + i + 1 }}</td>
              <td><img v-if="v.urlAnhSanPham" :src="imageUrl(v.urlAnhSanPham)" class="ui-thumb" alt="" /><div v-else class="ui-thumb"></div></td>
              <td><strong>{{ v.ma }}</strong></td>
              <td>{{ v.tenMauSac }}</td>
              <td>{{ v.tenKichCo }}</td>
              <td class="num">{{ formatMoney(v.giaBan) }}</td>
              <td class="num">{{ v.soLuongTonKho }}<div v-if="v.soLuongTonKho === 0" class="ui-accent ui-hint">Hết hàng</div></td>
              <td class="num">{{ v.soLuongDaBan }}</td>
              <td><span class="ui-badge" :class="{ on: v.trangThai }">{{ v.trangThai ? 'Hoạt động' : 'Ngừng hoạt động' }}</span></td>
              <td>
                <div style="display:flex;gap:6px;align-items:center">
                  <button class="ui-btn icon" title="Sửa" @click="router.push(`/san-pham/chi-tiet/sua/${v.id}`)"><iconify-icon icon="solar:pen-linear"></iconify-icon></button>
                  <label class="ui-switch" :title="v.trangThai ? 'Chuyển sang Ngừng hoạt động' : 'Chuyển sang Hoạt động'">
                    <input type="checkbox" :checked="v.trangThai" @change="toggleVariant(v, $event)" /><span></span>
                  </label>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="ui-pager" v-if="totalPages > 1">
        <span>Trang {{ page + 1 }} / {{ totalPages }}</span>
        <div class="pages">
          <button class="ui-btn sm" :disabled="page === 0" @click="page--">Trước</button>
          <button class="ui-btn sm" :disabled="page + 1 >= totalPages" @click="page++">Sau</button>
        </div>
      </div>
    </section>

    <!-- Thêm biến thể -->
    <div v-if="showAdd" class="ui-modal-overlay" @click.self="showAdd = false">
      <div class="ui-modal lg">
        <div class="ui-modal-head">Thêm biến thể cho {{ product.tenSanPham }}
          <button class="ui-btn icon" @click="showAdd = false"><iconify-icon icon="solar:close-square-linear"></iconify-icon></button>
        </div>
        <div class="ui-modal-body">
          <BienTheEditor ref="editor" v-model="newVariants" :colors="activeColors" :sizes="activeSizes" :existing-pairs="existingPairs" />
        </div>
        <div class="ui-modal-foot">
          <button class="ui-btn" @click="showAdd = false">Hủy</button>
          <button class="ui-btn primary" :disabled="saving || !newVariants.length" @click="saveVariants">Thêm {{ newVariants.length }} biến thể</button>
        </div>
      </div>
    </div>
  </div>
  <div v-else class="ui-page"><div class="ui-panel ui-empty">{{ notFound ? 'Không tìm thấy sản phẩm.' : 'Đang tải...' }}</div></div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useToast } from 'vue-toastification'
import { useConfirm } from '@/composables/useConfirm.js'
import BienTheEditor from '@/components/sanPham/BienTheEditor.vue'
import CurrencyInput from '@/components/CurrencyInput.vue'
import { productService, colorApi, sizeApi, errorMessage, imageUrl, formatMoney, formatDate } from '@/services/api/productAPI.js'

const route = useRoute()
const router = useRouter()
const toast = useToast()
const { confirm } = useConfirm()

const product = ref(null)
const notFound = ref(false)
const variants = ref([])
const loadingVariants = ref(false)
const page = ref(0)
const size = 10
const totalPages = ref(0)
const totalElements = ref(0)
const filters = reactive({ search: '', colorId: '', sizeId: '', status: '', minSellingPrice: '', maxSellingPrice: '' })

const showAdd = ref(false)
const newVariants = ref([])
const activeColors = ref([])
const activeSizes = ref([])
const saving = ref(false)
const editor = ref(null)

const giaText = computed(() => {
  const p = product.value
  if (!p || p.giaBanThapNhat == null) return '—'
  return Number(p.giaBanThapNhat) === Number(p.giaBanCaoNhat) ? formatMoney(p.giaBanThapNhat) : `${formatMoney(p.giaBanThapNhat)} – ${formatMoney(p.giaBanCaoNhat)}`
})
const colorOptions = computed(() => uniq(product.value?.chiTietSanPhams || [], 'idMauSac', 'tenMauSac'))
const sizeOptions = computed(() => uniq(product.value?.chiTietSanPhams || [], 'idKichCo', 'tenKichCo'))
const existingPairs = computed(() => (product.value?.chiTietSanPhams || []).map((v) => `${v.idMauSac}-${v.idKichCo}`))
const priceError = computed(() => {
  const a = filters.minSellingPrice, b = filters.maxSellingPrice
  if ((a !== '' && Number(a) < 0) || (b !== '' && Number(b) < 0)) return 'Giá không được âm'
  if (a !== '' && b !== '' && Number(a) > Number(b)) return 'Giá từ phải nhỏ hơn hoặc bằng giá đến'
  return ''
})

function uniq(list, idKey, nameKey) {
  const m = new Map()
  list.forEach((v) => { if (v[idKey] && !m.has(v[idKey])) m.set(v[idKey], { id: v[idKey], ten: v[nameKey] }) })
  return [...m.values()]
}

const loadProduct = async () => {
  try {
    product.value = (await productService.getProductById(route.params.id)).data
  } catch (e) {
    notFound.value = true
    toast.error(errorMessage(e, 'Không tìm thấy sản phẩm'))
  }
}

const loadVariants = async () => {
  if (priceError.value) return
  loadingVariants.value = true
  try {
    const { data } = await productService.getProductDetailsPaged(route.params.id, { ...filters, search: filters.search.trim(), page: page.value, size })
    variants.value = data.content
    totalPages.value = data.totalPages
    totalElements.value = data.totalElements
  } catch (e) {
    toast.error(errorMessage(e, 'Không tải được chi tiết sản phẩm'))
  } finally {
    loadingVariants.value = false
  }
}

let timer = null
watch(filters, () => { clearTimeout(timer); timer = setTimeout(() => { page.value = 0; loadVariants() }, 300) })
watch(page, loadVariants)
const resetFilters = () => Object.assign(filters, { search: '', colorId: '', sizeId: '', status: '', minSellingPrice: '', maxSellingPrice: '' })

const toggleVariant = async (v, event) => {
  const tat = v.trangThai
  const ok = await confirm({
    title: tat ? 'Ngừng hoạt động biến thể?' : 'Chuyển biến thể sang Hoạt động?',
    message: tat ? 'Biến thể sẽ không còn được bán.' : 'Biến thể sẽ được bán trở lại.',
    details: [`${v.ma} - ${v.tenMauSac} / ${v.tenKichCo}`],
    confirmText: tat ? 'Ngừng hoạt động' : 'Hoạt động',
    tone: tat ? 'warning' : 'info'
  })
  if (!ok) { event.target.checked = v.trangThai; return }
  try {
    const { data } = await productService.toggleProductDetailStatus(v.id)
    toast.success(data.message)
    await Promise.all([loadProduct(), loadVariants()])
  } catch (e) {
    event.target.checked = v.trangThai
    toast.error(errorMessage(e))
  }
}

const openAddVariants = async () => {
  try {
    const [c, s] = await Promise.all([colorApi.active(), sizeApi.active()])
    activeColors.value = c.data; activeSizes.value = s.data
    newVariants.value = []
    showAdd.value = true
  } catch (e) {
    toast.error(errorMessage(e))
  }
}

const saveVariants = async () => {
  if (!editor.value.validate()) { toast.error('Vui lòng nhập đúng giá bán và số lượng cho mọi biến thể'); return }
  const ok = await confirm({
    title: `Thêm ${newVariants.value.length} biến thể?`,
    message: 'Các biến thể mới sẽ ở trạng thái Hoạt động và bán được ngay.',
    details: newVariants.value.map((v) => `${v.tenMauSac} / ${v.tenKichCo}: ${formatMoney(v.giaBan)} × ${v.soLuongTonKho}`),
    confirmText: 'Thêm'
  })
  if (!ok) return
  saving.value = true
  try {
    await productService.addVariantsToProduct(product.value.id, newVariants.value.map(({ idMauSac, idKichCo, giaBan, soLuongTonKho }) => ({ idMauSac, idKichCo, giaBan, soLuongTonKho })))
    toast.success('Đã thêm biến thể')
    showAdd.value = false
    await Promise.all([loadProduct(), loadVariants()])
  } catch (e) {
    toast.error(errorMessage(e))
  } finally {
    saving.value = false
  }
}

onMounted(async () => { await loadProduct(); if (product.value) loadVariants() })
</script>

<style scoped>
.product-detail-page { display: grid; gap: 20px; color: #211d1a; }
.product-detail-header { display:flex; align-items:flex-end; justify-content:space-between; gap:24px; padding:4px 0 2px; }
.product-detail-heading { min-width:0; }
.product-eyebrow { margin:0 0 7px; color:#a8372a; font-size:.72rem; font-weight:800; letter-spacing:.15em; text-transform:uppercase; }
.product-eyebrow span { padding:0 5px; color:#b8aea7; }
.product-detail-heading h1 { margin:0; font:500 clamp(1.9rem,2.7vw,2.4rem)/1.13 var(--striker-font-display,'Playfair Display',Georgia,serif); letter-spacing:-.025em; }
.product-heading-meta { display:flex; align-items:center; flex-wrap:wrap; gap:9px; margin-top:9px; color:#746b64; }
.product-heading-meta strong { color:#302b27; font-size:1rem; }
.product-code { padding:3px 8px; border:1px solid #e9e3de; border-radius:6px; background:#fff; font-size:.8rem; }
.product-detail-actions { display:flex; flex-wrap:wrap; justify-content:flex-end; gap:8px; }
.product-overview-card { display:grid; grid-template-columns:minmax(260px, 34%) minmax(0,1fr); gap:clamp(22px,3vw,40px); padding:24px; border:1px solid #e9e3de; border-radius:16px; background:linear-gradient(135deg,#fff 0%,#fff 62%,#faf6f2 100%); box-shadow:0 8px 24px rgba(45,34,25,.045); }
.product-hero-image { position:relative; min-height:340px; overflow:hidden; display:grid; place-items:center; border:1px solid #eee8e2; border-radius:12px; background:#f5f2ef; }
.product-hero-image img { display:block; width:100%; height:100%; min-height:340px; max-height:430px; object-fit:contain; mix-blend-mode:multiply; }
.product-image-label { position:absolute; left:12px; bottom:12px; padding:6px 10px; border:1px solid rgba(255,255,255,.75); border-radius:99px; background:rgba(255,255,255,.9); color:#655c55; font-size:.75rem; font-weight:650; backdrop-filter:blur(8px); }
.product-image-placeholder { display:grid; justify-items:center; gap:10px; color:#988c82; }
.product-image-placeholder iconify-icon { font-size:2.4rem; }
.product-image-placeholder span { font-size:.85rem; }
.product-overview-content { min-width:0; align-self:center; }
.product-overview-topline { display:flex; align-items:center; flex-wrap:wrap; gap:9px; }
.product-overview-topline .product-eyebrow { margin:0; }
.product-brand { padding:5px 10px; border-radius:99px; background:#f5efeb; color:#67584e; font-size:.78rem; font-weight:650; }
.product-overview-content h2 { margin:13px 0 5px; font:500 clamp(1.55rem,2vw,2rem)/1.2 var(--striker-font-display,'Playfair Display',Georgia,serif); letter-spacing:-.018em; }
.product-overview-code { margin:0; color:#857a71; font-size:.86rem; }
.product-overview-code strong { margin-left:5px; color:#4d453e; font-weight:700; }
.product-price-box { display:flex; align-items:center; justify-content:space-between; gap:12px; margin-top:20px; padding:14px 16px; border:1px solid #f0ddd7; border-radius:10px; background:#fff9f7; }
.product-price-box span { color:#766b63; font-size:.84rem; }
.product-price-box strong { color:#a8372a; font-size:clamp(1.25rem,2vw,1.65rem); font-weight:750; text-align:right; }
.product-description { margin:18px 0; color:#60574f; line-height:1.7; white-space:pre-line; }
.product-attributes { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:10px; margin:0; }
.product-attributes > div { min-width:0; padding:10px 12px; border:1px solid #eee8e2; border-radius:9px; background:rgba(255,255,255,.78); }
.product-attributes dt { margin-bottom:4px; color:#8b8077; font-size:.74rem; }
.product-attributes dd { margin:0; color:#352f2b; font-size:.88rem; font-weight:650; overflow-wrap:anywhere; }
.product-created-date { margin:12px 0 0; color:#92877e; font-size:.78rem; }
.product-stats { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:14px; }
.product-stat-card { display:flex; align-items:center; gap:13px; min-width:0; padding:17px; border:1px solid #e9e3de; border-radius:12px; background:#fff; box-shadow:0 5px 16px rgba(45,34,25,.035); }
.product-stat-icon { display:grid; place-items:center; flex:0 0 40px; width:40px; height:40px; border-radius:11px; background:#fbefeb; color:#ae392b; font-size:1.25rem; }
.product-stat-card > div { display:grid; gap:3px; min-width:0; }
.product-stat-card > div > span { color:#82776e; font-size:.78rem; }
.product-stat-card strong { color:#302a26; font-size:1.35rem; line-height:1.1; }
.product-stat-card strong small { color:#9a9088; font-size:.9rem; font-weight:550; }
.product-stat-card.is-warning .product-stat-icon { background:#fff3df; color:#a96811; }
.product-variants-panel { padding:22px; }
.product-variants-heading { display:flex; justify-content:space-between; align-items:flex-end; margin-bottom:16px; }
.product-variants-heading .product-eyebrow { margin-bottom:4px; }
.product-variants-heading h2 { margin:0; font:500 1.45rem/1.25 var(--striker-font-display,'Playfair Display',Georgia,serif); }
.product-variants-heading p:last-child { margin:5px 0 0; color:#897e75; font-size:.84rem; }
.variant-filters { grid-template-columns:repeat(4,minmax(0,1fr)); align-items:end; gap:12px; margin-bottom:16px; }
.variant-filters .ui-field { min-width:0; }
.variant-filters .ui-field:last-child .ui-btn { width:100%; justify-content:center; }
.product-variants-panel .ui-table-wrap { border-radius:10px; }
.product-variants-panel .ui-table tbody tr:hover { background:#fffaf7; }
@media (max-width: 1100px) {
  .product-detail-header { align-items:flex-start; flex-direction:column; }
  .product-detail-actions { justify-content:flex-start; }
  .product-overview-card { grid-template-columns:minmax(220px,32%) minmax(0,1fr); padding:18px; }
  .product-stats { grid-template-columns:repeat(2,minmax(0,1fr)); }
  .variant-filters { grid-template-columns:repeat(3,minmax(0,1fr)); }
}
@media (max-width: 700px) {
  .product-overview-card { grid-template-columns:1fr; gap:18px; padding:14px; }
  .product-hero-image,.product-hero-image img { min-height:260px; }
  .product-stats { grid-template-columns:1fr 1fr; gap:9px; }
  .product-stat-card { gap:9px; padding:12px 10px; }
  .product-stat-icon { flex-basis:34px; width:34px; height:34px; }
  .product-stat-card > div > span { font-size:.7rem; }
  .product-stat-card strong { font-size:1.15rem; }
  .product-attributes { grid-template-columns:1fr; }
  .variant-filters { grid-template-columns:1fr 1fr; }
  .product-variants-panel { padding:14px; }
  .product-detail-actions { width:100%; }
  .product-detail-actions .ui-btn { flex:1 1 auto; justify-content:center; }
}
</style>
