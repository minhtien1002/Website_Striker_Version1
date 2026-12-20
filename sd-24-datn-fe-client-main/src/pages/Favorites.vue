<template>
  <div class="st-page fg-catalog fg-favorites-page">
    <header class="st-hero">
      <div class="st-container st-hero__inner fg-catalog__head">
        <div class="fg-catalog__title">
          <div class="st-eyebrow"><span class="st-eyebrow__bar"></span><span>BỘ SƯU TẬP</span></div>
          <h1 class="st-display">Sản phẩm yêu thích</h1>
          <p class="st-lead">{{ filteredProducts.length }} sản phẩm phù hợp</p>
        </div>
        <div class="fg-sort-controls" role="group" aria-label="Sắp xếp sản phẩm yêu thích">
          <button v-for="option in sortOptions" :key="option.value" type="button"
            :class="{ 'is-active': sortBy === option.value }" :aria-pressed="sortBy === option.value"
            @click="setSortBy(option.value)">{{ option.label }}</button>
        </div>
      </div>
    </header>

    <div class="st-container st-body">
      <div class="st-layout">
        <aside :class="['st-sidebar', { 'is-open': sidebarOpen }]">
          <div class="st-sidebar__inner">
            <div class="st-sidebar__head">
              <h2 class="st-sidebar__title">
                <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path stroke-linecap="round" stroke-linejoin="round" d="M4 7h9m4 0h3M4 17h3m4 0h9M13 4v6M7 14v6" /></svg>
                Bộ lọc
              </h2>
              <button type="button" @click="clearFilters" class="st-clear">Xóa tất cả</button>
            </div>

            <div class="st-group">
              <label class="st-label" for="favorite-search">Tìm kiếm</label>
              <div class="st-field">
                <svg class="st-field__icon" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" /></svg>
                <input id="favorite-search" v-model="searchQuery" class="st-input" type="search" placeholder="Tên áo hoặc mã sản phẩm..." />
              </div>
            </div>

            <details v-if="availableCategories.length" class="st-group fg-category-filter" open>
              <summary class="st-label">Danh mục</summary>
              <div class="fg-category-list">
                <label v-for="category in visibleCategories" :key="category" class="st-check fg-category-option">
                  <input type="checkbox" :checked="selectedCategories.includes(category)" @change="toggleCategory(category)" />
                  <span>{{ formatCategory(category) }}</span>
                  <small>{{ catalogProducts.filter(product => product.danhMuc === category).length }}</small>
                </label>
              </div>
              <button v-if="availableCategories.length > categoryPreviewCount" class="fg-filter-more" type="button" @click="showAllCategories = !showAllCategories">
                {{ showAllCategories ? 'Thu gọn danh mục' : `Xem tất cả ${availableCategories.length} danh mục` }}
              </button>
            </details>

            <div class="st-group">
              <span class="st-label">Khoảng giá</span>
              <div class="fg-price-slider" aria-label="Điều chỉnh khoảng giá sản phẩm yêu thích">
                <input type="range" :min="priceFloor" :max="priceCeiling" :value="priceMin === '' ? priceFloor : priceMin" aria-label="Giá thấp nhất" @input="onSliderPrice('min', $event.target.value)" />
                <input type="range" :min="priceFloor" :max="priceCeiling" :value="priceMax === '' ? priceCeiling : priceMax" aria-label="Giá cao nhất" @input="onSliderPrice('max', $event.target.value)" />
              </div>
              <div class="st-price-range">
                <input v-model="priceMin" type="number" min="0" step="10000" class="st-search__input" placeholder="Từ (đ)" />
                <span>–</span>
                <input v-model="priceMax" type="number" min="0" step="10000" class="st-search__input" placeholder="Đến (đ)" />
              </div>
              <span v-if="priceError" class="st-price-error">{{ priceError }}</span>
            </div>

            <div v-if="availableColors.length" class="st-group">
              <span class="st-label">Màu sắc</span>
              <div class="st-chips">
                <button v-for="color in availableColors" :key="color" type="button" @click="toggleColor(color)"
                  :class="['st-chip', { 'is-active': selectedColors.includes(color) }]"
                  :style="{ '--swatch-display': swatch(color) }" :aria-label="`Lọc màu ${color}`" :title="color"></button>
              </div>
            </div>

            <div v-if="availableSizes.length" class="st-group">
              <span class="st-label">Size áo</span>
              <div class="st-sizes">
                <button v-for="size in availableSizes" :key="size" type="button" @click="toggleValue(selectedSizes, size)"
                  :class="['st-size', { 'is-active': selectedSizes.includes(size) }]" :aria-pressed="selectedSizes.includes(size)">{{ size }}</button>
              </div>
            </div>

            <details v-if="availableMaterials.length" class="st-group fg-material-filter" open>
              <summary class="st-label">Chất liệu</summary>
              <div class="st-checklist">
                <label v-for="material in availableMaterials" :key="material" class="st-check">
                  <input type="checkbox" :checked="selectedMaterials.includes(material)" @change="toggleValue(selectedMaterials, material)" />
                  <span>{{ material }}</span>
                  <small>{{ catalogProducts.filter(product => (product.materials || []).includes(material)).length }}</small>
                </label>
              </div>
            </details>

            <details v-if="availableBrands.length" class="st-group fg-brand-filter">
              <summary class="st-label">Thương hiệu</summary>
              <div class="st-checklist">
                <label class="st-check">
                  <input type="checkbox" :checked="selectedBrands.includes('')" @change="toggleAllBrands" />
                  <span>Tất cả thương hiệu</span>
                  <small>{{ catalogProducts.length }}</small>
                </label>
                <label v-for="brand in availableBrands" :key="brand" class="st-check">
                  <input type="checkbox" :checked="selectedBrands.includes(brand)" @change="toggleBrand(brand)" />
                  <span>{{ brand }}</span>
                  <small>{{ catalogProducts.filter(product => product.brand === brand).length }}</small>
                </label>
              </div>
            </details>
          </div>
        </aside>

        <main class="st-main">
          <div class="st-results">
            <p class="st-results__text"><strong>{{ filteredProducts.length }}</strong> sản phẩm đã lưu</p>
            <button type="button" @click="sidebarOpen = !sidebarOpen" class="st-filter-toggle">{{ sidebarOpen ? 'Đóng bộ lọc' : 'Mở bộ lọc' }}</button>
          </div>

          <div v-if="loading" class="fg-favorites-state" role="status">Đang tải danh sách yêu thích…</div>
          <div v-else-if="loadError" class="fg-favorites-state is-error" role="alert">
            <p>{{ loadError }}</p><button type="button" @click="loadFavorites">Thử lại</button>
          </div>
          <div v-else-if="products.length === 0" class="st-empty fg-favorites-empty">
            <span class="fg-favorites-empty__icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
                <path stroke-linecap="round" stroke-linejoin="round" d="M20.8 8.8c0 5.4-8.8 11-8.8 11s-8.8-5.6-8.8-11a4.8 4.8 0 0 1 8.8-2.7 4.8 4.8 0 0 1 8.8 2.7Z" />
              </svg>
            </span>
            <p class="st-empty__title">Bạn chưa lưu sản phẩm nào</p>
            <p class="st-empty__hint">Nhấn biểu tượng trái tim ở sản phẩm để lưu lại và xem tại đây.</p>
            <router-link to="/products" class="st-btn st-btn--primary">Khám phá sản phẩm</router-link>
          </div>
          <div v-else-if="filteredProducts.length === 0" class="st-empty fg-favorites-empty fg-favorites-empty--filtered">
            <span class="fg-favorites-empty__icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6">
                <path stroke-linecap="round" stroke-linejoin="round" d="M21 21l-4.4-4.4m1.4-5.1a7 7 0 1 1-14 0 7 7 0 0 1 14 0Z" />
              </svg>
            </span>
            <p class="st-empty__title">Không có sản phẩm khớp bộ lọc</p>
            <p class="st-empty__hint">Thử đổi từ khóa hoặc xóa bớt điều kiện lọc.</p>
            <button type="button" @click="clearFilters" class="st-btn st-btn--primary">Xóa bộ lọc</button>
          </div>

          <TransitionGroup v-else name="store-list" tag="div" class="st-grid">
            <article v-for="product in paginatedProducts" :key="product.id" class="st-card" @click="goToProduct(product.id)">
              <div class="st-card__media">
                <img :src="product.imageUrl" :alt="product.name" class="st-card__img" @error="handleImageError" />
                <span v-if="product.stock === 0" class="st-badge st-badge--off">Hết hàng</span>
                <span v-else-if="product.stock <= 5" class="st-badge st-badge--stock-low">Sắp hết hàng</span>
                <span v-if="hasPriceReduction(product)" class="st-badge st-badge--deal">-{{ discountPercent(product) }}%</span>
                <button type="button" @click.stop="removeFavorite(product)" class="st-card-favorite is-fav" :aria-label="`Bỏ ${product.name} khỏi yêu thích`">
                  <svg fill="currentColor" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4.318 6.318a4.5 4.5 0 000 6.364L12 20.364l7.682-7.682a4.5 4.5 0 00-6.364-6.364L12 7.636l-1.318-1.318a4.5 4.5 0 00-6.364 0z" /></svg>
                </button>
              </div>
              <div class="st-card__body">
                <p class="st-card__brand">{{ formatCategory(product.danhMuc) }}<span v-if="product.brand"> · {{ product.brand }}</span></p>
                <h2 class="st-card__name">{{ product.name }}</h2>
                <div class="st-price">
                  <span :class="['st-price__now', { 'is-discounted': hasPriceReduction(product) }]">{{ money(product.price) }}</span>
                  <span v-if="hasPriceReduction(product)" class="st-price__was">{{ money(product.originalPrice) }}</span>
                </div>
                <div v-if="product.colors?.length" class="fg-card-colors" aria-label="Màu có sẵn">
                  <span v-for="color in product.colors.slice(0, 5)" :key="color" class="fg-card-color" :style="{ '--swatch-display': swatch(color, product) }" :title="color" :aria-label="color"></span>
                  <span v-if="product.colors.length > 5" class="fg-card-colors__more">+{{ product.colors.length - 5 }}</span>
                </div>
                <p :class="['st-stock', product.stock > 0 ? 'is-good' : 'is-out']">{{ product.stock > 0 ? `Còn ${product.stock} áo` : 'Hết hàng' }}</p>
                <div class="st-card__actions">
                  <button v-if="product.stock > 0" type="button" @click.stop="goToCartAction(product, 'add-to-cart')" class="st-btn st-btn--icon" aria-label="Chọn sản phẩm để thêm vào giỏ">
                    <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 3h2l.4 2M7 13h10l4-8H5.4m0 0L7 13m0 0-1.5 6M7 13l-1.5-6m0 0h15M17 21a2 2 0 100-4 2 2 0 000 4zM9 21a2 2 0 100-4 2 2 0 000 4z" /></svg>
                  </button>
                  <button v-if="product.stock > 0" type="button" @click.stop="goToCartAction(product, 'buy-now')" class="st-btn st-btn--primary">Mua ngay</button>
                  <button v-else type="button" disabled class="st-btn st-btn--muted">Hết hàng</button>
                </div>
              </div>
            </article>
          </TransitionGroup>

          <nav v-if="!loading && !loadError && totalPages > 1" class="st-pager" aria-label="Phân trang sản phẩm yêu thích">
            <button type="button" @click="goToPage(currentPage - 1)" :disabled="currentPage === 1" class="st-page-num st-page-num--step">Trước</button>
            <button v-for="page in totalPages" :key="page" type="button" @click="goToPage(page)" :class="['st-page-num', { 'is-active': currentPage === page }]">{{ page }}</button>
            <button type="button" @click="goToPage(currentPage + 1)" :disabled="currentPage === totalPages" class="st-page-num st-page-num--step">Sau</button>
          </nav>
        </main>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { productAPI, mapBackendToFrontend } from '@/services/productAPI.js'
import { useFavorites } from '@/composables/useFavorites.js'
import { useNotification } from '@/composables/useNotification.js'

const router = useRouter()
const favorites = useFavorites()
const { success, error: showError } = useNotification()
const products = ref([])
const catalogProducts = ref([])
const loading = ref(true)
const loadError = ref('')
const searchQuery = ref('')
const selectedCategories = ref([])
const selectedColors = ref([])
const selectedSizes = ref([])
const selectedMaterials = ref([])
const selectedBrands = ref([])
const priceMin = ref('')
const priceMax = ref('')
const sortBy = ref('newest')
const sidebarOpen = ref(false)
const showAllCategories = ref(false)
const currentPage = ref(1)
const itemsPerPage = 12
const categoryPreviewCount = 5
const sortOptions = [
  { value: 'newest', label: 'Mới nhất' },
  { value: 'best-selling', label: 'Bán chạy' },
  { value: 'price-asc', label: 'Giá tăng dần' },
  { value: 'price-desc', label: 'Giá giảm dần' }
]
const priceError = computed(() => {
  if ((priceMin.value !== '' && Number(priceMin.value) < 0) || (priceMax.value !== '' && Number(priceMax.value) < 0)) return 'Giá không được âm'
  if (priceMin.value !== '' && priceMax.value !== '' && Number(priceMin.value) > Number(priceMax.value)) return 'Giá từ phải nhỏ hơn hoặc bằng giá đến'
  return ''
})
const availableCategories = computed(() => [...new Set(catalogProducts.value.map(product => product.danhMuc).filter(Boolean))].sort((a, b) => a.localeCompare(b, 'vi')))
const availableColors = computed(() => [...new Set(catalogProducts.value.flatMap(product => product.colors || []))].sort((a, b) => a.localeCompare(b, 'vi')))
const sizeOrder = ['XS', 'S', 'M', 'L', 'XL', 'XXL', '2XL', '3XL', '4XL', '5XL']
const availableSizes = computed(() => [...new Set(catalogProducts.value.flatMap(product => product.sizes || []))].sort((a, b) => {
  const indexA = sizeOrder.indexOf(String(a).toUpperCase())
  const indexB = sizeOrder.indexOf(String(b).toUpperCase())
  if (indexA !== -1 && indexB !== -1) return indexA - indexB
  if (indexA !== -1) return -1
  if (indexB !== -1) return 1
  return String(a).localeCompare(String(b), 'vi')
}))
const availableMaterials = computed(() => [...new Set(catalogProducts.value.flatMap(product => product.materials || []))].sort((a, b) => a.localeCompare(b, 'vi')))
const availableBrands = computed(() => [...new Set(catalogProducts.value.map(product => product.brand).filter(Boolean))].sort((a, b) => a.localeCompare(b, 'vi')))
const visibleCategories = computed(() => {
  if (showAllCategories.value) return availableCategories.value
  const preview = availableCategories.value.slice(0, categoryPreviewCount)
  return [...preview, ...selectedCategories.value.filter(category => !preview.includes(category))]
})
const priceFloor = computed(() => Math.floor(Math.min(0, ...catalogProducts.value.map(product => Number(product.price) || 0))))
const priceCeiling = computed(() => Math.max(1, ...catalogProducts.value.map(product => Number(product.originalPrice || product.price) || 0)))
const filteredProducts = computed(() => {
  const keyword = searchQuery.value.trim().toLocaleLowerCase('vi-VN')
  const min = priceMin.value === '' ? 0 : Number(priceMin.value)
  const max = priceMax.value === '' ? Infinity : Number(priceMax.value)
  const items = products.value.filter(product => {
    if (keyword && ![product.name, product.brand, product.ma, product.danhMuc, ...(product.colors || []), ...(product.materials || [])].some(value => String(value || '').toLocaleLowerCase('vi-VN').includes(keyword))) return false
    if (selectedCategories.value.length && !selectedCategories.value.includes(product.danhMuc)) return false
    if (selectedColors.value.length && !(product.colors || []).some(color => selectedColors.value.includes(color))) return false
    if (selectedSizes.value.length && !(product.sizes || []).some(size => selectedSizes.value.includes(size))) return false
    if (selectedMaterials.value.length && !(product.materials || []).some(material => selectedMaterials.value.includes(material))) return false
    if (selectedBrands.value.length && !selectedBrands.value.includes(product.brand)) return false
    return !priceError.value && Number(product.price || 0) >= min && Number(product.price || 0) <= max
  })
  return items.sort((a, b) => {
    if (sortBy.value === 'price-asc') return Number(a.price || 0) - Number(b.price || 0)
    if (sortBy.value === 'price-desc') return Number(b.price || 0) - Number(a.price || 0)
    if (sortBy.value === 'best-selling') return Number(b.soLuongDaBan || 0) - Number(a.soLuongDaBan || 0) || new Date(b.createdAt || 0) - new Date(a.createdAt || 0)
    return new Date(b.createdAt || 0) - new Date(a.createdAt || 0)
  })
})
const totalPages = computed(() => Math.ceil(filteredProducts.value.length / itemsPerPage))
const paginatedProducts = computed(() => filteredProducts.value.slice((currentPage.value - 1) * itemsPerPage, currentPage.value * itemsPerPage))

const money = value => `${new Intl.NumberFormat('vi-VN').format(Number(value) || 0)}đ`
const formatCategory = value => String(value || 'STRIKER').toLocaleLowerCase('vi-VN').replace(/(^|\s)\p{L}/gu, letter => letter.toLocaleUpperCase('vi-VN'))
const setSortBy = value => { sortBy.value = value; currentPage.value = 1 }
const clearFilters = () => { searchQuery.value = ''; selectedCategories.value = []; selectedColors.value = []; selectedSizes.value = []; selectedMaterials.value = []; selectedBrands.value = []; priceMin.value = ''; priceMax.value = ''; showAllCategories.value = false; currentPage.value = 1 }
const onSliderPrice = (edge, value) => {
  const amount = Number(value)
  if (edge === 'min') priceMin.value = String(Math.min(amount, priceMax.value === '' ? priceCeiling.value : Number(priceMax.value)))
  else priceMax.value = String(Math.max(amount, priceMin.value === '' ? priceFloor.value : Number(priceMin.value)))
}
const toggleCategory = category => {
  const index = selectedCategories.value.indexOf(category)
  if (index < 0) selectedCategories.value.push(category)
  else selectedCategories.value.splice(index, 1)
}
const toggleColor = color => {
  const index = selectedColors.value.indexOf(color)
  if (index < 0) selectedColors.value.push(color)
  else selectedColors.value.splice(index, 1)
}
const toggleValue = (selected, value) => {
  const index = selected.indexOf(value)
  if (index < 0) selected.push(value)
  else selected.splice(index, 1)
}
const toggleAllBrands = () => {
  selectedBrands.value = selectedBrands.value.includes('') ? [] : ['']
}
const toggleBrand = brand => {
  selectedBrands.value = selectedBrands.value.filter(value => value !== '')
  toggleValue(selectedBrands.value, brand)
}
const swatch = (value, product = null) => {
  const raw = String(value || '').trim()
  if (/^#[\da-f]{6}$/i.test(raw)) return raw
  const sources = product ? [product] : catalogProducts.value
  const detail = sources.flatMap(item => item.colorDetails || []).find(item => item.name === raw)
  const hex = String(detail?.hex || '').trim()
  return /^#[\da-f]{6}$/i.test(hex) ? hex : '#b8b8b5'
}
const hasPriceReduction = product => Number(product.originalPrice) > Number(product.price) && Number(product.price) > 0
const discountPercent = product => hasPriceReduction(product) ? Math.round((1 - Number(product.price) / Number(product.originalPrice)) * 100) : 0
const goToProduct = id => router.push(`/product/${id}`)
const goToCartAction = (product, action) => router.push(`/product/${product.id}?action=${action}`)
const goToPage = page => {
  if (page < 1 || page > totalPages.value) return
  currentPage.value = page
  window.scrollTo({ top: 0, behavior: 'smooth' })
}
const handleImageError = event => {
  if (event.target.dataset.fallbackApplied) return
  event.target.dataset.fallbackApplied = 'true'
  event.target.src = '/placeholder-product.svg'
}

const loadFavorites = async () => {
  loading.value = true
  loadError.value = ''
  try {
    const response = await productAPI.getProducts({ page: 0, size: 9999 })
    const activeProducts = (response?.content || []).filter(item => item.idTrangThai !== 4)
    let discountDetails = []
    try {
      discountDetails = await productAPI.getAllProductDetailsWithDiscount()
    } catch (cause) {
      console.warn('Không tải được giá ưu đãi cho danh sách yêu thích:', cause)
    }
    const discountMap = new Map()
    ;(Array.isArray(discountDetails) ? discountDetails : []).forEach(detail => {
      if (!detail?.hasDiscount || Number(detail.giaBan) <= Number(detail.giaGiamGia) || Number(detail.giaGiamGia) <= 0) return
      const list = discountMap.get(Number(detail.idSanPham)) || []
      list.push(detail)
      discountMap.set(Number(detail.idSanPham), list)
    })

    catalogProducts.value = activeProducts.map(item => {
      const product = mapBackendToFrontend.product(item)
      const nestedDiscounts = (item.chiTietSanPhams || []).filter(detail =>
        detail?.hasDiscount === true && Number(detail.giaBan) > 0 && Number(detail.giaGiamGia) > 0 && Number(detail.giaGiamGia) < Number(detail.giaBan))
      const reductions = [...nestedDiscounts, ...(discountMap.get(Number(item.id)) || [])]
      const best = reductions.sort((a, b) => Number(a.giaGiamGia) - Number(b.giaGiamGia))[0]
      return {
        ...product,
        price: best ? Number(best.giaGiamGia) : product.price,
        originalPrice: best ? Number(best.giaBan) : null,
        hasDiscount: Boolean(best),
        campaignName: best?.tenDotGiamGia || product.campaignName || null
      }
    })

    const ids = await favorites.refresh({ force: true })
    products.value = catalogProducts.value.filter(product => ids.includes(Number(product.id)))
    currentPage.value = 1
  } catch (cause) {
    console.error('Không tải được danh sách yêu thích:', cause)
    loadError.value = cause?.response?.data?.message || cause?.message || 'Không tải được danh sách yêu thích. Vui lòng thử lại.'
  } finally {
    loading.value = false
  }
}
const removeFavorite = async product => {
  try {
    await favorites.toggle(product.id)
    products.value = products.value.filter(item => Number(item.id) !== Number(product.id))
    currentPage.value = Math.min(currentPage.value, Math.max(1, totalPages.value))
    success('Đã bỏ sản phẩm khỏi danh sách yêu thích.')
  } catch (cause) {
    showError(cause?.response?.data?.message || cause?.message || 'Không thể cập nhật danh sách yêu thích.')
  }
}

watch([searchQuery, selectedCategories, selectedColors, selectedSizes, selectedMaterials, selectedBrands, priceMin, priceMax], () => { currentPage.value = 1 }, { deep: true })
onMounted(loadFavorites)
</script>
