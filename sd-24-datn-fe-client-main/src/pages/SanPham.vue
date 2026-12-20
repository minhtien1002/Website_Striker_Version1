<template>
  <div class="st-page fg-catalog">
    <!-- Header Section -->
    <header class="st-hero">
      <span class="st-hero__jersey" aria-hidden="true">10</span>
      <div class="st-container st-hero__inner fg-catalog__head">
        <div class="fg-catalog__title">
          <div class="st-eyebrow">
            <span class="st-eyebrow__bar"></span>
            <span>{{ isSalePage ? 'ƯU ĐÃI ĐANG CHẠY' : 'BỘ SƯU TẬP' }}</span>
          </div>
          <h1 class="st-display">{{ isSalePage ? 'Đang giảm giá' : 'Tất cả sản phẩm' }}</h1>
          <p class="st-lead">{{ isLoading ? 'Đang tải sản phẩm…' : `${filteredProducts.length} sản phẩm phù hợp` }}</p>
        </div>
        <div class="fg-sort-controls" role="group" aria-label="Sắp xếp sản phẩm">
          <span>Sắp xếp</span>
          <button v-for="option in sortOptions" :key="option.value" type="button"
            :class="{ 'is-active': sortBy === option.value }" :aria-pressed="sortBy === option.value"
            @click="setSortBy(option.value)">{{ option.label }}</button>
        </div>
      </div>
    </header>

    <div class="st-container st-body">
      <div class="st-layout">
        <!-- Filter Sidebar -->
        <aside :class="['st-sidebar', { 'is-open': sidebarOpen }]">
          <div class="st-sidebar__inner">
            <!-- Filter Header -->
            <div class="st-sidebar__head">
              <h2 class="st-sidebar__title">
                <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
                  <path stroke-linecap="round" stroke-linejoin="round" d="M4 7h9m4 0h3M4 17h3m4 0h9M13 4v6M7 14v6" />
                </svg>
                Bộ lọc
              </h2>
              <button @click="clearAllFilters" class="st-clear">Xóa tất cả</button>
            </div>

            <!-- Search Filter -->
            <div class="st-group">
              <label class="st-label" for="st-search">Tìm kiếm</label>
              <div class="st-field">
                <svg class="st-field__icon" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
                    d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"></path>
                </svg>
                <input id="st-search" v-model="searchQuery" @input="filterProducts" class="st-input" type="text"
                  placeholder="Tên áo hoặc mã sản phẩm..." />
              </div>
            </div>

            <!-- Danh mục: giới hạn số dòng ban đầu để bộ lọc đầy đủ nhưng không dày đặc. -->
            <details v-if="availableSports.length > 0" class="st-group fg-category-filter" open>
              <summary class="st-label">Danh mục</summary>
              <div class="fg-category-list">
                <label v-for="sport in visibleSports" :key="sport" class="st-check fg-category-option">
                  <input type="checkbox" :checked="selectedSports.includes(sport)" @change="toggleSportFilter(sport)" />
                  <span>{{ formatCategory(sport) }}</span>
                  <small>{{ categoryCount(sport) }}</small>
                </label>
              </div>
              <button v-if="availableSports.length > categoryPreviewCount" class="fg-filter-more" type="button" @click="showAllSports = !showAllSports">
                {{ showAllSports ? 'Thu gọn danh mục' : `Xem tất cả ${availableSports.length} danh mục` }}
              </button>
            </details>

            <!-- Price Range Filter -->
            <div class="st-group">
              <span class="st-label">Khoảng giá</span>
              <div class="fg-price-slider" aria-label="Điều chỉnh khoảng giá">
                <input type="range" :min="priceFloor" :max="priceCeiling" :value="giaTu === '' ? priceFloor : giaTu" aria-label="Giá thấp nhất" @input="onSliderPrice('min', $event.target.value)" />
                <input type="range" :min="priceFloor" :max="priceCeiling" :value="giaDen === '' ? priceCeiling : giaDen" aria-label="Giá cao nhất" @input="onSliderPrice('max', $event.target.value)" />
              </div>
              <div class="st-price-range">
                <input v-model="giaTu" type="number" min="0" step="10000" class="st-search__input" placeholder="Từ (đ)"
                  @input="onCustomPrice" />
                <span>–</span>
                <input v-model="giaDen" type="number" min="0" step="10000" class="st-search__input" placeholder="Đến (đ)"
                  @input="onCustomPrice" />
              </div>
              <span v-if="giaError" class="st-price-error">{{ giaError }}</span>
            </div>

            <!-- Color Filter -->
            <div class="st-group fg-color-filter">
              <span class="st-label">Màu sắc</span>
              <div class="st-chips">
                <button v-for="color in availableColors" :key="color.code" @click="toggleColorFilter(color.code)"
                  :class="['st-chip', { 'is-active': selectedColors.includes(color.code) }]"
                  :style="{ '--swatch-display': getSwatchColor(color.code) }" :aria-pressed="selectedColors.includes(color.code)"
                  :aria-label="`Lọc màu ${color.name}`" :title="color.name"></button>
              </div>
              <div v-if="selectedColors.length > 0" class="st-tags">
                <span v-for="colorCode in selectedColors" :key="colorCode" class="st-tag">
                  {{ getColorName(colorCode) }}
                  <button @click="toggleColorFilter(colorCode)" :aria-label="`Bỏ lọc màu ${getColorName(colorCode)}`">×</button>
                </span>
              </div>
            </div>

            <!-- Size Filter -->
            <div class="st-group">
              <span class="st-label">Size áo</span>
              <div class="st-sizes">
                <button v-for="size in availableSizes" :key="size" @click="toggleSizeFilter(size)"
                  :class="['st-size', { 'is-active': selectedSizes.includes(size) }]">
                  {{ size }}
                </button>
              </div>
            </div>

            <details v-if="availableMaterials.length > 0" class="st-group fg-material-filter" open>
              <summary class="st-label">Chất liệu</summary>
              <div class="st-checklist">
                <label v-for="material in availableMaterials" :key="material" class="st-check">
                  <input type="checkbox" :checked="selectedMaterials.includes(material)" @change="toggleMaterialFilter(material)" />
                  <span>{{ material }}</span>
                  <small>{{ materialCount(material) }}</small>
                </label>
              </div>
            </details>

            <!-- Thương hiệu là bộ lọc bổ sung, giữ khả năng lọc nhưng để gọn khỏi bố cục Figma mặc định. -->
            <details class="st-group fg-brand-filter">
              <summary class="st-label">Thương hiệu</summary>
              <div class="st-checklist">
                <label class="st-check">
                  <input type="checkbox" v-model="selectedBrands" value="" @change="filterProducts" />
                  <span>Tất cả thương hiệu</span>
                </label>
                <label v-for="brand in brands" :key="brand" class="st-check">
                  <input type="checkbox" :value="brand" v-model="selectedBrands" @change="filterProducts" />
                  <span>{{ brand }}</span>
                </label>
              </div>
            </details>

          </div>
        </aside>

        <!-- Products Grid -->
        <div class="st-main">
          <!-- Results Header -->
          <div class="st-results">
            <p class="st-results__text">
              <strong>{{ Math.min((currentPage - 1) * itemsPerPage + 1, filteredProducts.length) }}–{{ Math.min(currentPage * itemsPerPage, filteredProducts.length) }}</strong>
              trên <strong>{{ filteredProducts.length }}</strong> áo
            </p>
            <button @click="toggleSidebar" class="st-filter-toggle">
              {{ sidebarOpen ? 'Đóng bộ lọc' : 'Mở bộ lọc' }}
            </button>
          </div>

          <!-- Empty state -->
          <div v-if="isLoading" class="st-empty" role="status">
            <p class="st-empty__title">Đang tải sản phẩm</p>
            <p class="st-empty__hint">Danh sách sẽ xuất hiện ngay sau khi tải xong.</p>
          </div>
          <div v-else-if="loadError" class="st-empty" role="alert">
            <p class="st-empty__title">Không tải được sản phẩm</p>
            <p class="st-empty__hint">{{ loadError }}</p>
            <button @click="fetchProducts" class="st-btn st-btn--primary">Thử tải lại</button>
          </div>
          <div v-else-if="filteredProducts.length === 0" class="st-empty">
            <p class="st-empty__title">Không có áo nào khớp bộ lọc</p>
            <p class="st-empty__hint">Bỏ bớt một vài điều kiện, hoặc xóa tất cả để xem lại toàn bộ kho áo.</p>
            <button @click="clearAllFilters" class="st-btn st-btn--primary">Xóa tất cả bộ lọc</button>
          </div>

          <!-- Grid -->
          <TransitionGroup v-else name="store-list" tag="div" class="st-grid">
            <article v-for="product in paginatedProducts" :key="product.id" class="st-card"
              @click="goToProductDetail(product.id)">
              <!-- Product Image -->
              <div class="st-card__media">
                <img :src="product.imageUrl" :alt="product.name" class="st-card__img" @error="handleImageError" />

                <span v-if="product.stock === 0" class="st-badge st-badge--off">
                  Hết hàng
                </span>
                <span v-else-if="product.stock <= 5" class="st-badge st-badge--stock-low">
                  Sắp hết hàng
                </span>

                <span v-if="hasPriceReduction(product)" class="st-badge st-badge--deal" :title="product.campaignName || 'Đang giảm giá'">
                  -{{ discountPercent(product) }}%
                </span>
                <span v-else-if="product.hasDiscount && product.campaignName" class="st-badge st-badge--deal" :title="product.campaignName">
                  Ưu đãi
                </span>
                <button @click.stop="toggleFavorite(product)"
                  :class="['st-card-favorite', { 'is-fav': product.isFavorite }]"
                  :aria-label="product.isFavorite ? 'Bỏ khỏi yêu thích' : 'Thêm vào yêu thích'">
                  <svg :fill="product.isFavorite ? 'currentColor' : 'none'" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
                      d="M4.318 6.318a4.5 4.5 0 000 6.364L12 20.364l7.682-7.682a4.5 4.5 0 00-6.364-6.364L12 7.636l-1.318-1.318a4.5 4.5 0 00-6.364 0z">
                    </path>
                  </svg>
                </button>
              </div>

              <!-- Product Info -->
              <div class="st-card__body">
                <p class="st-card__brand">
                  {{ formatCategory(product.danhMuc) }}<span v-if="product.brand"> · {{ product.brand }}</span>
                </p>
                <h3 class="st-card__name">{{ product.name }}</h3>

                <!-- Price -->
                <div class="st-price">
                  <span :class="['st-price__now', { 'is-discounted': hasPriceReduction(product) }]">{{ formatPrice(product.price) }}</span>
                  <span v-if="hasPriceReduction(product)" class="st-price__was">
                    {{ formatPrice(product.originalPrice) }}
                  </span>
                </div>

                <!-- Colors -->
                <div v-if="product.colors && product.colors.length > 0" class="fg-card-colors" aria-label="Màu có sẵn">
                  <span v-for="color in product.colors.slice(0, 5)" :key="color" class="fg-card-color"
                    :style="{ '--swatch-display': getSwatchColor(color) }" :title="color" :aria-label="color"></span>
                  <span v-if="product.colors.length > 5" class="fg-card-colors__more">+{{ product.colors.length - 5 }}</span>
                </div>

                <!-- Stock Info -->
                <p :class="['st-stock', stockClass(product.stock)]">
                  {{ product.stock > 0 ? `Còn ${product.stock} áo` : 'Hết hàng' }}
                </p>

                <!-- Actions -->
                <div class="st-card__actions">
                  <template v-if="product.stock === 0">
                    <button disabled class="st-btn st-btn--muted">Hết hàng</button>
                  </template>
                  <template v-else>
                    <button @click.stop="addToCart(product)" class="st-btn st-btn--icon" title="Thêm vào giỏ hàng"
                      aria-label="Thêm vào giỏ hàng">
                      <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
                          d="M3 3h2l.4 2M7 13h10l4-8H5.4m0 0L7 13m0 0l-1.5 6M7 13l-1.5-6m0 0h15M17 21a2 2 0 100-4 2 2 0 000 4zM9 21a2 2 0 100-4 2 2 0 000 4z">
                        </path>
                      </svg>
                    </button>
                    <button @click.stop="buyNow(product)" class="st-btn st-btn--primary">Mua ngay</button>
                  </template>

                </div>
              </div>
            </article>
          </TransitionGroup>

          <!-- Pagination -->
          <nav v-if="totalPages > 1" class="st-pager" aria-label="Phân trang sản phẩm">
            <button @click="goToPage(currentPage - 1)" :disabled="currentPage === 1" class="st-page-num st-page-num--step">
              Trước
            </button>
            <button v-for="page in visiblePages" :key="page" @click="goToPage(page)"
              :class="['st-page-num', { 'is-active': page === currentPage }]">
              {{ page }}
            </button>
            <button @click="goToPage(currentPage + 1)" :disabled="currentPage === totalPages"
              class="st-page-num st-page-num--step">
              Sau
            </button>
          </nav>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { productAPI, mapBackendToFrontend } from '../services/productAPI.js'
import { useFavorites } from '@/composables/useFavorites.js'
import { useNotification } from '@/composables/useNotification.js'

const router = useRouter()
const route = useRoute()
const favorites = useFavorites()
const { success, error: showError, info } = useNotification()

// Reactive data
const products = ref([])
const filteredProducts = ref([])
const isLoading = ref(true)
const loadError = ref('')
const searchQuery = ref(String(route.query.q || ''))
const selectedBrands = ref([])
const priceRange = ref('')
const giaTu = ref('')
const giaDen = ref('')
const giaError = computed(() => {
  if ((giaTu.value !== '' && Number(giaTu.value) < 0) || (giaDen.value !== '' && Number(giaDen.value) < 0)) return 'Giá không được âm'
  if (giaTu.value !== '' && giaDen.value !== '' && Number(giaTu.value) > Number(giaDen.value)) return 'Giá từ phải nhỏ hơn hoặc bằng giá đến'
  return ''
})
const priceFloor = computed(() => Math.floor(Math.min(0, ...products.value.map(product => Number(product.price) || 0))))
const priceCeiling = computed(() => Math.max(1, ...products.value.map(product => Number(product.originalPrice || product.price) || 0)))
let giaTimer = null
const onCustomPrice = () => {
  priceRange.value = ''
  clearTimeout(giaTimer)
  giaTimer = setTimeout(() => { if (!giaError.value) filterProducts() }, 350)
}
const onSliderPrice = (edge, value) => {
  const amount = Number(value)
  priceRange.value = ''
  if (edge === 'min') giaTu.value = String(Math.min(amount, giaDen.value === '' ? priceCeiling.value : Number(giaDen.value)))
  else giaDen.value = String(Math.max(amount, giaTu.value === '' ? priceFloor.value : Number(giaTu.value)))
  filterProducts()
}
const selectedColors = ref([])
const selectedSizes = ref([])
const selectedSports = ref([])
const selectedMaterials = ref([])
const saleOnly = ref(route.name === 'discounts' || route.query.sale === '1')
const isSalePage = computed(() => route.name === 'discounts' || route.query.sale === '1')
const sidebarOpen = ref(false)
const showAllSports = ref(false)
const categoryPreviewCount = 5
const currentPage = ref(1)
const itemsPerPage = 12
const sortBy = ref('newest')
const sortOptions = [
  { value: 'newest', label: 'Mới nhất' },
  { value: 'best-selling', label: 'Bán chạy' },
  { value: 'price-asc', label: 'Giá tăng dần' },
  { value: 'price-desc', label: 'Giá giảm dần' }
]
const brands = ref([])
// Tên/mã màu thật từ dữ liệu sản phẩm, gom lại sau khi tải.
const colorNameByCode = ref({})
const colorHexByName = ref({})
const availableColors = ref([])
const availableSizes = ref([])
const availableSports = ref([])
const availableMaterials = ref([])
const categoryCount = (sport) => products.value.filter(product => product.danhMuc === sport).length
const materialCount = (material) => products.value.filter(product => (product.materials || []).includes(material)).length
const visibleSports = computed(() => {
  if (showAllSports.value) return availableSports.value
  const preview = availableSports.value.slice(0, categoryPreviewCount)
  const selectedOutsidePreview = selectedSports.value.filter(sport => !preview.includes(sport))
  return [...preview, ...selectedOutsidePreview]
})
const formatCategory = (name) => String(name || '').toLocaleLowerCase('vi-VN').replace(/(^|\s)\p{L}/gu, letter => letter.toLocaleUpperCase('vi-VN'))

// Thứ tự size áo chuẩn STRIKER
const SIZE_ORDER = ['XS', 'S', 'M', 'L', 'XL', 'XXL', '2XL', '3XL', '4XL', '5XL']

const sortSizes = (a, b) => {
  const indexA = SIZE_ORDER.indexOf(String(a).toUpperCase())
  const indexB = SIZE_ORDER.indexOf(String(b).toUpperCase())
  if (indexA !== -1 && indexB !== -1) return indexA - indexB
  if (indexA !== -1) return -1
  if (indexB !== -1) return 1
  return String(a).localeCompare(String(b))
}

// Computed properties
const totalPages = computed(() => Math.ceil(filteredProducts.value.length / itemsPerPage))

const paginatedProducts = computed(() => {
  const start = (currentPage.value - 1) * itemsPerPage
  const end = start + itemsPerPage
  return filteredProducts.value.slice(start, end)
})

const visiblePages = computed(() => {
  const pages = []
  const start = Math.max(1, currentPage.value - 2)
  const end = Math.min(totalPages.value, currentPage.value + 2)

  for (let i = start; i <= end; i++) {
    pages.push(i)
  }
  return pages
})

const stockClass = (stock) => {
  if (stock > 10) return 'is-good'
  if (stock > 0) return 'is-low'
  return 'is-out'
}

// Methods
const fetchProducts = async () => {
  isLoading.value = true
  loadError.value = ''
  try {
    const response = await productAPI.getProducts({ page: 0, size: 9999 })

    // Try to enrich with discount information
    try {
      const allProductDetails = await productAPI.getAllProductDetailsWithDiscount()

      const discountMap = new Map()
      allProductDetails.forEach(detail => {
        const productId = detail.idSanPham
        if (productId && detail.hasDiscount && Number(detail.giaBan) > 0 && Number(detail.giaGiamGia) > 0 && Number(detail.giaGiamGia) < Number(detail.giaBan)) {
          if (!discountMap.has(productId)) {
            discountMap.set(productId, [])
          }
          discountMap.get(productId).push({
            giaBan: detail.giaBan,
            giaGiamGia: detail.giaGiamGia,
            tenDotGiamGia: detail.tenDotGiamGia,
            hasDiscount: detail.hasDiscount
          })
        }
      })

      response.content.forEach(product => {
        const discountInfo = discountMap.get(product.id)
        if (discountInfo && discountInfo.length > 0) {
          const variantsWithDiscount = discountInfo.filter(info => info.hasDiscount && info.giaGiamGia)
          if (variantsWithDiscount.length > 0) {
            if (!product.chiTietSanPhams) product.chiTietSanPhams = []
            variantsWithDiscount.forEach(discount => {
              product.chiTietSanPhams.push({
                giaBan: discount.giaBan,
                giaGiamGia: discount.giaGiamGia,
                tenDotGiamGia: discount.tenDotGiamGia,
                hasDiscount: discount.hasDiscount
              })
            })
          }
        }
      })

      console.log('Products enriched with discount info')
    } catch (discountError) {
      console.warn('Failed to enrich products with discount, using regular products:', discountError)
    }

    products.value = response.content
      .filter(item => item.idTrangThai !== 4)
      .map((obj) => {
        const mappedProduct = mapBackendToFrontend.product(obj)
        // Có đợt giảm giá: hiện giá sau giảm, giá gốc gạch ngang
        const coGiam = mappedProduct.hasDiscount && Number(mappedProduct.discountPrice) > 0
        return {
          ...mappedProduct,
          price: coGiam ? mappedProduct.discountPrice : mappedProduct.price,
          originalPrice: coGiam ? (mappedProduct.discountOriginalPrice || mappedProduct.price) : null,
          discount: null,
          isFavorite: favorites.isFavorite(mappedProduct.id)
        }
      })

    // Thương hiệu
    brands.value = [...new Set(products.value.map(p => p.brand).filter(Boolean))].sort()

    // Môn thể thao (chỉ hiện khi backend có trả về)
    const sportSet = new Set()
    products.value.forEach(product => {
      if (product.danhMuc) sportSet.add(product.danhMuc)
    })
    availableSports.value = Array.from(sportSet).sort((a, b) => categoryCount(b) - categoryCount(a) || a.localeCompare(b))
    const categoryFromRoute = String(route.query.category || '')
    selectedSports.value = categoryFromRoute && availableSports.value.includes(categoryFromRoute) ? [categoryFromRoute] : []
    showAllSports.value = selectedSports.value.some(sport => !availableSports.value.slice(0, categoryPreviewCount).includes(sport))
    saleOnly.value = isSalePage.value

    const materialSet = new Set()
    products.value.forEach(product => (product.materials || []).forEach(material => materialSet.add(material)))
    availableMaterials.value = Array.from(materialSet).sort((a, b) => a.localeCompare(b, 'vi'))

    // Tên và mã hiển thị màu đều lấy từ DB; không suy đoán mã HEX từ tên.
    const colorSet = new Set()
    const colorHexByNameNext = {}
    const colorNameByCodeNext = {}
    products.value.forEach(product => {
      (product.colors || []).forEach(color => colorSet.add(color))
      ;(product.colorDetails || []).forEach(color => {
        if (!color.name) return
        const hex = String(color.hex || '').trim()
        colorHexByNameNext[color.name] = /^#[\da-f]{6}$/i.test(hex) ? hex.toUpperCase() : null
        colorNameByCodeNext[color.name] = color.name
        if (color.code) colorNameByCodeNext[color.code] = color.name
      })
    })
    colorHexByName.value = colorHexByNameNext
    colorNameByCode.value = colorNameByCodeNext
    availableColors.value = Array.from(colorSet).map(colorName => ({ name: colorName, code: colorName }))
      .sort((a, b) => a.name.localeCompare(b.name))

    // Size áo
    const sizeSet = new Set()
    products.value.forEach(product => {
      (product.sizes || []).forEach(size => sizeSet.add(size))
    })
    availableSizes.value = Array.from(sizeSet).sort(sortSizes)

    filterProducts()
  } catch (err) {
    console.error('Lỗi khi lấy dữ liệu sản phẩm từ API:', err)
    products.value = []
    brands.value = []
    availableSports.value = []
    loadError.value = err?.response?.data?.message || err?.message || 'Vui lòng kiểm tra kết nối rồi thử lại.'
    filterProducts()
  } finally {
    isLoading.value = false
  }
}

const filterProducts = () => {
  let filtered = [...products.value]

  // Filter by search query
  if (searchQuery.value) {
    const keyword = searchQuery.value.toLowerCase()
    filtered = filtered.filter(product =>
      (product.tenSanPham || product.name || '').toLowerCase().includes(keyword) ||
      (product.brand || '').toLowerCase().includes(keyword) ||
      (product.ma || '').toLowerCase().includes(keyword) ||
      (product.danhMuc || '').toLowerCase().includes(keyword) ||
      (product.colors || []).some(color => String(color).toLowerCase().includes(keyword)) ||
      (product.materials || []).some(material => String(material).toLowerCase().includes(keyword))
    )
  }

  // Filter by sports
  if (selectedSports.value.length > 0) {
    filtered = filtered.filter(product =>
      selectedSports.value.includes(product.danhMuc)
    )
  }

  // Filter by brands (multiple selection)
  if (selectedBrands.value.length > 0 && !selectedBrands.value.includes('')) {
    filtered = filtered.filter(product => selectedBrands.value.includes(product.brand))
  }

  // Filter by colors
  if (selectedColors.value.length > 0) {
    filtered = filtered.filter(product =>
      (product.colors || []).some(color => selectedColors.value.includes(color))
    )
  }

  // Filter by sizes
  if (selectedSizes.value.length > 0) {
    filtered = filtered.filter(product =>
      (product.sizes || []).some(size => selectedSizes.value.includes(size))
    )
  }

  if (selectedMaterials.value.length > 0) {
    filtered = filtered.filter(product =>
      (product.materials || []).some(material => selectedMaterials.value.includes(material))
    )
  }

  if (saleOnly.value) filtered = filtered.filter(product => Boolean(product.hasDiscount || product.originalPrice))

  // Filter by price range
  if (priceRange.value) {
    const [min, max] = priceRange.value.split('-').map(Number)
    filtered = filtered.filter(product => product.price >= min && product.price <= max)
  } else if (!giaError.value && (giaTu.value !== '' || giaDen.value !== '')) {
    const min = giaTu.value !== '' ? Number(giaTu.value) : 0
    const max = giaDen.value !== '' ? Number(giaDen.value) : Infinity
    filtered = filtered.filter(product => product.price >= min && product.price <= max)
  }

  filtered.sort((a, b) => {
    if (sortBy.value === 'price-asc') return Number(a.price || 0) - Number(b.price || 0)
    if (sortBy.value === 'price-desc') return Number(b.price || 0) - Number(a.price || 0)
    if (sortBy.value === 'best-selling') {
      return Number(b.soLuongDaBan || 0) - Number(a.soLuongDaBan || 0)
        || new Date(b.createdAt || 0) - new Date(a.createdAt || 0)
    }
    return new Date(b.createdAt || 0) - new Date(a.createdAt || 0)
  })

  filteredProducts.value = filtered
  currentPage.value = 1
}

const formatPrice = (price) => {
  return `${new Intl.NumberFormat('vi-VN').format(Number(price) || 0)}đ`
}

const setSortBy = (value) => {
  if (sortBy.value === value) return
  sortBy.value = value
  filterProducts()
}

const addToCart = (product) => {
  if (product.stock > 0) {
    // Chuyển sang trang chi tiết để khách chọn màu và size trước khi thêm vào giỏ
    router.push(`/product/${product.id}?action=add-to-cart`)
  }
}

const buyNow = (product) => {
  if (product.stock > 0) {
    router.push(`/product/${product.id}?action=buy-now`)
  }
}

const toggleFavorite = async (product) => {
  try {
    product.isFavorite = await favorites.toggle(product.id)
    success(product.isFavorite ? 'Đã thêm vào danh sách yêu thích.' : 'Đã bỏ khỏi danh sách yêu thích.')
  } catch (cause) {
    const message = cause?.response?.data?.message || cause?.message
    if (cause?.response?.status === 401) {
      info('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại để lưu sản phẩm yêu thích.')
      router.push({ path: '/auth', query: { redirect: router.currentRoute.value.fullPath } })
      return
    }
    if (message?.includes('đăng nhập')) {
      info('Vui lòng đăng nhập để lưu sản phẩm yêu thích.')
      router.push({ path: '/auth', query: { redirect: router.currentRoute.value.fullPath } })
      return
    }
    showError(message || 'Không thể cập nhật danh sách yêu thích.')
  }
}

// Ảnh dự phòng khi link ảnh áo bị hỏng
const FALLBACK_IMAGE =
  'data:image/svg+xml;charset=UTF-8,' +
  encodeURIComponent(`
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 300">
      <rect width="400" height="300" fill="#10141a"/>
      <path d="M150 90 L120 105 L132 140 L148 134 L148 215 L252 215 L252 134 L268 140 L280 105 L250 90 L225 100 A28 20 0 0 1 175 100 Z"
            fill="none" stroke="#a8372a" stroke-width="4" stroke-linejoin="round"/>
      <text x="200" y="262" fill="#8c98a8" font-family="Arial, sans-serif" font-size="17"
            font-weight="bold" letter-spacing="4" text-anchor="middle">STRIKER</text>
    </svg>
  `)

const handleImageError = (event) => {
  if (event.target.dataset.fallbackApplied) return
  event.target.dataset.fallbackApplied = 'true'
  event.target.src = FALLBACK_IMAGE
}

const goToProductDetail = (productId) => {
  router.push(`/product/${productId}`)
}

const hasPriceReduction = (product) => Number(product?.originalPrice) > 0 && Number(product?.price) > 0 && Number(product.originalPrice) > Number(product.price)
const discountPercent = (product) => hasPriceReduction(product)
  ? Math.round((1 - Number(product.price) / Number(product.originalPrice)) * 100)
  : 0

const getSwatchColor = (value) => {
  const raw = String(value || '').trim()
  if (/^#[\da-f]{6}$/i.test(raw)) return raw
  return colorHexByName.value[raw] || '#b8b8b5'
}

const getColorName = (color) => {
  const raw = String(color || '').trim()
  const realName = colorNameByCode.value[raw]
    || Object.entries(colorNameByCode.value).find(([code]) => code?.toLowerCase() === raw.toLowerCase())?.[1]
  if (realName) return realName
  return /^#/i.test(raw) ? 'Màu chưa đặt tên' : (raw || 'Màu khác')
}

// Toggle functions for filters
const toggleColorFilter = (colorCode) => {
  const index = selectedColors.value.indexOf(colorCode)
  if (index > -1) {
    selectedColors.value.splice(index, 1)
  } else {
    selectedColors.value.push(colorCode)
  }
  filterProducts()
}

const toggleSizeFilter = (size) => {
  const index = selectedSizes.value.indexOf(size)
  if (index > -1) {
    selectedSizes.value.splice(index, 1)
  } else {
    selectedSizes.value.push(size)
  }
  filterProducts()
}

const toggleSportFilter = (sport) => {
  const index = selectedSports.value.indexOf(sport)
  if (index > -1) {
    selectedSports.value.splice(index, 1)
  } else {
    selectedSports.value.push(sport)
  }
  filterProducts()
}

const toggleSidebar = () => {
  sidebarOpen.value = !sidebarOpen.value
}

const goToPage = (page) => {
  if (page < 1 || page > totalPages.value) return
  currentPage.value = page
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const toggleMaterialFilter = (material) => {
  const index = selectedMaterials.value.indexOf(material)
  if (index > -1) selectedMaterials.value.splice(index, 1)
  else selectedMaterials.value.push(material)
  filterProducts()
}

const clearAllFilters = () => {
  searchQuery.value = ''
  selectedBrands.value = []
  selectedColors.value = []
  selectedSizes.value = []
  selectedSports.value = []
  selectedMaterials.value = []
  showAllSports.value = false
  saleOnly.value = isSalePage.value
  priceRange.value = ''
  giaTu.value = ''
  giaDen.value = ''
  filterProducts()
}

watch(() => route.query.q, (query) => {
  searchQuery.value = String(query || '')
  filterProducts()
})

watch(() => [route.name, route.query.sale], () => {
  saleOnly.value = isSalePage.value
  filterProducts()
})

watch(() => route.query.category, (category) => {
  const name = String(category || '')
  selectedSports.value = name && availableSports.value.includes(name) ? [name] : []
  filterProducts()
})

onMounted(() => {
  favorites.refresh()
    .catch((cause) => console.warn('Không thể tải yêu thích, tiếp tục tải sản phẩm:', cause))
    .finally(fetchProducts)
})
</script>

<style scoped>
/* Font Nunito đã được tải chung ở index.html, không cần @import font riêng ở đây nữa. */
.st-price-range { display: flex; align-items: center; gap: 6px; margin-top: 10px; }
.st-price-range input { width: 100%; min-width: 0; height: 38px; padding: 0 10px; border: 1px solid #d7dde5; background: #fff; font: inherit; font-size: .88rem; color: #10141a; }
.st-price-range input:focus { outline: none; border-color: #10141a; }
.st-price-error { display: block; margin-top: 6px; font-size: .78rem; color: #a8372a; }

.st-page {
  --ink: #1c1917;
  --ink-soft: #292524;
  --strike: #a8372a;
  --cobalt: #a8372a;
  --chalk: #ffffff;
  --mist: #f5f5f4;
  --line: #e7e5e4;
  --steel: #78716c;
  --slate: #57534e;
  background: var(--mist);
  min-height: 100vh;
}

.st-container {
  width: 100%;
  max-width: 1360px;
  margin: 0 auto;
  padding: 0 1.25rem;
}

/* ===== Hero ===== */
.st-hero {
  position: relative;
  overflow: hidden;
  background: var(--ink);
  background-image: repeating-linear-gradient(115deg, rgba(255, 255, 255, 0.022) 0 2px, transparent 2px 74px);
  padding: 3.5rem 0 3rem;
  margin-bottom: 2.5rem;
}

.st-hero__jersey {
  position: absolute;
  top: 50%;
  right: 3rem;
  transform: translateY(-50%);
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: clamp(8rem, 18vw, 15rem);
  line-height: 0.8;
  color: transparent;
  -webkit-text-stroke: 2px rgba(255, 255, 255, 0.09);
  pointer-events: none;
  user-select: none;
}

.st-eyebrow {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 0.9rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.9rem;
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
  font-size: clamp(2.5rem, 6vw, 4.5rem);
  line-height: 1.05;
  text-transform: uppercase;
  color: var(--chalk);
  margin: 0 0 0.9rem;
}

.st-lead {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 1.05rem;
  line-height: 1.6;
  color: var(--steel);
  max-width: 40rem;
  margin: 0;
}

/* ===== Layout ===== */
.st-body { padding-bottom: 4rem; }

.st-layout {
  display: grid;
  grid-template-columns: 17rem 1fr;
  gap: 2rem;
  align-items: start;
}

/* ===== Sidebar ===== */
.st-sidebar__inner {
  position: sticky;
  top: 1.5rem;
  background: var(--chalk);
  border: 1px solid var(--line);
  border-top: 4px solid var(--ink);
  padding: 1.5rem 1.25rem;
}

.st-sidebar__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding-bottom: 1rem;
  margin-bottom: 1.25rem;
  border-bottom: 1px solid var(--line);
}

.st-sidebar__title {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.4rem;
  letter-spacing: 0.05em;
  text-transform: uppercase;
  color: var(--ink);
  margin: 0;
}

.st-clear {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--strike);
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
}

.st-clear:hover { text-decoration: underline; }

.st-group {
  padding-bottom: 1.25rem;
  margin-bottom: 1.25rem;
  border-bottom: 1px solid var(--line);
}

.st-group--last {
  padding-bottom: 0;
  margin-bottom: 0;
  border-bottom: none;
}

.st-label {
  display: block;
  margin-bottom: 0.7rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.85rem;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--ink);
}

/* Ô nhập */
.st-field {
  position: relative;
  display: flex;
  align-items: center;
}

.st-field__icon {
  position: absolute;
  left: 0.75rem;
  width: 1.05rem;
  height: 1.05rem;
  color: var(--steel);
  pointer-events: none;
}

.st-input,
.st-select {
  width: 100%;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.92rem;
  color: var(--ink);
  background: var(--mist);
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 0.65rem 0.75rem 0.65rem 2.4rem;
}

.st-select {
  padding-left: 0.75rem;
  padding-right: 2.25rem;
  appearance: none;
  cursor: pointer;
}

.st-input:focus,
.st-select:focus {
  outline: none;
  border-color: var(--strike);
  background: var(--chalk);
}

.st-field__caret {
  position: absolute;
  right: 0.7rem;
  width: 1rem;
  height: 1rem;
  color: var(--strike);
  pointer-events: none;
}

/* Chip môn thể thao */
.st-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
}

.st-chip {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.85rem;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--ink);
  background: var(--mist);
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 0.4rem 0.7rem;
  cursor: pointer;
  transition: all 0.2s ease;
}

.st-chip:hover { border-color: var(--ink); }

.st-chip.is-active {
  background: var(--ink);
  border-color: var(--ink);
  color: var(--chalk);
}

/* Checkbox / radio */
.st-checklist {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  max-height: 13rem;
  overflow-y: auto;
}

.st-check {
  display: flex;
  align-items: center;
  gap: 0.55rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.9rem;
  color: var(--slate);
  cursor: pointer;
}

.st-check input {
  width: 1rem;
  height: 1rem;
  accent-color: var(--strike);
  cursor: pointer;
  flex-shrink: 0;
}

.st-check:hover { color: var(--ink); }

/* Ô màu */
.st-swatches {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 0.4rem;
}

.st-swatch {
  aspect-ratio: 1;
  border: 1px solid var(--line);
  border-radius: 2px;
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}

.st-swatch:hover { transform: scale(1.12); }

.st-swatch.is-active {
  box-shadow: 0 0 0 2px var(--chalk), 0 0 0 4px var(--strike);
}

.st-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.3rem;
  margin-top: 0.7rem;
}

.st-tag {
  display: inline-flex;
  align-items: center;
  gap: 0.3rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.78rem;
  color: var(--ink);
  background: var(--mist);
  border: 1px solid var(--line);
  padding: 0.15rem 0.45rem;
}

.st-tag button {
  background: none;
  border: none;
  color: var(--strike);
  font-size: 1rem;
  line-height: 1;
  cursor: pointer;
  padding: 0;
}

/* Size */
.st-sizes {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 0.4rem;
}

.st-size {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.9rem;
  color: var(--ink);
  background: var(--chalk);
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 0.5rem 0;
  cursor: pointer;
  transition: all 0.2s ease;
}

.st-size:hover { border-color: var(--ink); }

.st-size.is-active {
  background: var(--strike);
  border-color: var(--strike);
  color: var(--chalk);
}

/* ===== Kết quả ===== */
.st-results {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding-bottom: 1rem;
  margin-bottom: 1.5rem;
  border-bottom: 2px solid var(--ink);
}

.st-results__text {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 600;
  font-size: 1rem;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--slate);
  margin: 0;
}

.st-results__text strong { color: var(--strike); }

.st-filter-toggle {
  display: none;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.9rem;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--chalk);
  background: var(--ink);
  border: none;
  border-radius: 2px;
  padding: 0.55rem 1rem;
  cursor: pointer;
}

/* ===== Lưới sản phẩm ===== */
.st-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(15rem, 1fr));
  gap: 1.25rem;
}

.st-card {
  display: flex;
  flex-direction: column;
  background: var(--chalk);
  border: 1px solid var(--line);
  cursor: pointer;
  transition: border-color 0.2s ease, transform 0.2s ease;
}

.st-card:hover {
  border-color: var(--ink);
  transform: translateY(-3px);
}

.st-card__media {
  position: relative;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  background: var(--mist);
}

.st-card__img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.35s ease;
}

.st-card:hover .st-card__img { transform: scale(1.06); }

.st-badge {
  position: absolute;
  top: 0.6rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.72rem;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  padding: 0.25rem 0.55rem;
  max-width: 60%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.st-badge--live { right: 0.6rem; background: #0f7a3d; color: var(--chalk); }
.st-badge--off { right: 0.6rem; background: var(--slate); color: var(--chalk); }
.st-badge--deal { left: 0.6rem; background: var(--strike); color: var(--chalk); }

.st-card__body {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 0.9rem 1rem 1rem;
}

.st-card__brand {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.78rem;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--steel);
  margin: 0 0 0.3rem;
}

.st-card__name {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 600;
  font-size: 1rem;
  line-height: 1.35;
  color: var(--ink);
  margin: 0 0 0.6rem;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.st-price {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-bottom: 0.7rem;
}

.st-price__now {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.35rem;
  color: var(--ink);
}

.st-price__was {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.85rem;
  color: var(--steel);
  text-decoration: line-through;
}

.st-card__colors {
  display: flex;
  align-items: center;
  gap: 0.3rem;
  margin-bottom: 0.6rem;
}

.st-card__color {
  width: 1.05rem;
  height: 1.05rem;
  border: 1px solid var(--line);
  border-radius: 2px;
}

.st-card__more {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.75rem;
  color: var(--steel);
}

.st-stock {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.85rem;
  font-weight: 500;
  margin: 0 0 0.85rem;
}

.st-stock.is-good { color: #0f7a3d; }
.st-stock.is-low { color: #b45309; }
.st-stock.is-out { color: var(--strike); }

.st-card__actions {
  display: flex;
  gap: 0.4rem;
  margin-top: auto;
}

/* ===== Nút ===== */
.st-btn {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.95rem;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 0.6rem 0.9rem;
  cursor: pointer;
  transition: all 0.2s ease;
  background: var(--chalk);
  color: var(--ink);
}

.st-btn--primary {
  flex: 1;
  background: var(--ink);
  border-color: var(--ink);
  color: var(--chalk);
}

.st-btn--primary:hover {
  background: var(--strike);
  border-color: var(--strike);
}

.st-btn--muted {
  flex: 1;
  background: var(--mist);
  color: var(--steel);
  cursor: not-allowed;
}

.st-btn--icon {
  display: grid;
  place-items: center;
  padding: 0.6rem;
  flex-shrink: 0;
}

.st-btn--icon svg {
  width: 1.2rem;
  height: 1.2rem;
}

.st-btn--icon:hover { border-color: var(--ink); }

.st-btn--icon.is-fav {
  color: var(--strike);
  border-color: var(--strike);
}

/* ===== Trạng thái rỗng ===== */
.st-empty {
  text-align: center;
  padding: 4rem 1rem;
  border: 1px dashed var(--line);
}

.st-empty__title {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.6rem;
  text-transform: uppercase;
  color: var(--ink);
  margin: 0 0 0.5rem;
}

.st-empty__hint {
  font-family: 'Be Vietnam Pro', sans-serif;
  color: var(--slate);
  margin: 0 0 1.5rem;
}

/* ===== Phân trang ===== */
.st-pager {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 0.4rem;
  margin-top: 2.5rem;
}

.st-page-num {
  min-width: 2.75rem;
  height: 2.75rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 1rem;
  letter-spacing: 0.06em;
  color: var(--ink);
  background: var(--chalk);
  border: 1px solid var(--line);
  border-radius: 2px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.st-page-num--step {
  padding: 0 1rem;
  text-transform: uppercase;
}

.st-page-num:hover:not(:disabled) { border-color: var(--ink); }

.st-page-num.is-active {
  background: var(--ink);
  border-color: var(--ink);
  color: var(--chalk);
}

.st-page-num:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* ===== Focus bàn phím ===== */
.st-btn:focus-visible,
.st-page-num:focus-visible,
.st-chip:focus-visible,
.st-size:focus-visible,
.st-swatch:focus-visible,
.st-input:focus-visible,
.st-select:focus-visible,
.st-clear:focus-visible,
.st-filter-toggle:focus-visible {
  outline: 3px solid var(--cobalt);
  outline-offset: 2px;
}

/* ===== Responsive ===== */
@media (max-width: 1024px) {
  .st-layout { grid-template-columns: 1fr; }

  .st-sidebar {
    display: none;
  }

  .st-sidebar.is-open {
    display: block;
  }

  .st-sidebar__inner { position: static; }

  .st-filter-toggle { display: block; }

  .st-hero__jersey { opacity: 0.5; }
}

@media (max-width: 520px) {
  .st-grid { grid-template-columns: repeat(auto-fill, minmax(13rem, 1fr)); }
  .st-results { flex-direction: column; align-items: flex-start; }
}

/* ===== Giảm chuyển động ===== */
@media (prefers-reduced-motion: reduce) {
  .st-card,
  .st-card__img,
  .st-btn,
  .st-page-num,
  .st-chip,
  .st-size,
  .st-swatch {
    transition: none;
  }
  .st-card:hover { transform: none; }
  .st-card:hover .st-card__img { transform: none; }
}
</style>
