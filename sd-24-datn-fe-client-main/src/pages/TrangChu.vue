<script setup>
import { inject, ref, reactive, watch, onMounted, onUnmounted, computed, nextTick } from 'vue'
import CardList from '../components/CardList.vue'
import Banner from '../components/Banner.vue'
import { productAPI, mapBackendToFrontend } from '../services/productAPI.js'
import { useFavorites } from '@/composables/useFavorites.js'
import { useNotification } from '@/composables/useNotification.js'
import { useRouter } from 'vue-router'

const favorites = useFavorites()
const { success, error: showError, info } = useNotification()
const router = useRouter()

// Bộ sưu tập theo danh mục áo thể thao.
// categoryName phải trùng với ten_danh_muc trong bảng danh_muc của database STRIKER.
const collections = ref([
  {
    title: 'ÁO BÓNG ĐÁ',
    categoryName: 'Áo bóng đá',
    jersey: '09',
    tagline: 'Sân cỏ · Thi đấu',
    interval: 6000
  },
  {
    title: 'ÁO CHẠY BỘ',
    categoryName: 'Áo chạy bộ',
    jersey: '21',
    tagline: 'Đường chạy · Bền bỉ',
    interval: 7000
  },
  {
    title: 'ÁO TẬP GYM',
    categoryName: 'Áo tập gym',
    jersey: '07',
    tagline: 'Phòng tập · Sức mạnh',
    interval: 8000
  }
])

// Injection for cart actions
const { addToCart, removeFromCart, cart } = inject('cartActions')

// Reactive object for filters
const filters = reactive({
  sortBy: 'tenSanPham',
  searchQuery: ''
})

// Pagination state for 'Tất cả sản phẩm' section
const currentPage = ref(0)
const totalPages = ref(0)
const itemsPerPage = 10
const allItems = ref([])
const flashSaleItems = computed(() => allItems.value
  .filter((item) => item.hasDiscount
    && Number(item.price) > 0
    && Number(item.originalPrice) > Number(item.price)
    && Number(item.totalStock) > 0))
const bestSellerItems = computed(() => [...allItems.value]
  .sort((a, b) => (b.soLuongDaBan || 0) - (a.soLuongDaBan || 0))
  .slice(0, 12))
// Endpoint này trả về danh sách sản phẩm đang kinh doanh; lấy số thực từ toàn bộ trang đã tải.
const activeProductCount = computed(() => allItems.value.length)
const sportCategoryCards = computed(() => {
  const categories = new Map()
  allItems.value.forEach((item) => {
    const name = String(item.danhMuc || '').trim()
    if (!name) return
    if (!categories.has(name)) categories.set(name, { name, count: 0, image: item.imageUrl || item.urlAnhDaiDien })
    categories.get(name).count += 1
  })
  return [...categories.values()]
})
const sortedAndFilteredItems = ref([])
const isProductsLoading = ref(true)
const productsLoadError = ref('')
const isCollectionsLoading = ref(true)
const collectionErrors = reactive({})
const isAllItemsFading = ref(false)
const autoplayInterval = ref(null)

// Khởi tạo state cho từng bộ sưu tập theo danh sách collections
const collectionItems = reactive({})
const collectionPagination = reactive({})

collections.value.forEach((collection) => {
  collectionItems[collection.title] = []
  collectionErrors[collection.title] = ''
  collectionPagination[collection.title] = {
    currentPage: 0,
    itemsPerPage: 4,
    isFading: false,
    totalPages: 0
  }
})

const collectionAutoplayIntervals = reactive({})

// Reference for scrolling to the products section
const productsSection = ref(null)

// Function to convert a string to a URL-friendly slug
const slugify = (text) => {
  return text
    .toString()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .trim()
    .replace(/\s+/g, '-')
    .replace(/[^\w-]+/g, '')
    .replace(/--+/g, '-')
}

// Handler for select element change
const onChangeSelect = (event) => {
  filters.sortBy = event.target.value
  currentPage.value = 0
  sortAndFilterAllItems()
  startAutoplay()
}

// Handler for search input change
const onChangeSearchInput = (event) => {
  filters.searchQuery = event.target.value
  currentPage.value = 0
  sortAndFilterAllItems()
  startAutoplay()
}

// Handler for adding/removing items from the cart
const onClickAddPlus = (item) => {
  if (!item.isAdded) {
    addToCart(item)
  } else {
    removeFromCart(item)
  }
}

// Đồng bộ trạng thái trái tim trên mọi bản sao sản phẩm trong trang chủ.
const setFavoriteFlag = (productId, value) => {
  for (const item of allItems.value) if (Number(item.id) === Number(productId)) item.isFavorite = value
  for (const items of Object.values(collectionItems)) {
    for (const item of items) if (Number(item.id) === Number(productId)) item.isFavorite = value
  }
}

const onToggleFavorite = async (item) => {
  try {
    const isFavorite = await favorites.toggle(item.id)
    setFavoriteFlag(item.id, isFavorite)
    success(isFavorite ? 'Đã thêm vào danh sách yêu thích.' : 'Đã bỏ khỏi danh sách yêu thích.')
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

// Function to sort and filter all items based on status and user's sort preference
const sortAndFilterAllItems = () => {
  // Ẩn các sản phẩm có trạng thái 'Ngừng kinh doanh' (idTrangThai === 4)
  let filteredList = allItems.value.filter(item => item.idTrangThai !== 4 &&
    (item.tenSanPham || '').toLowerCase().includes(filters.searchQuery.toLowerCase())
  )

  // Sắp xếp ưu tiên: 'Đang kinh doanh' (3) lên đầu, 'Hết hàng' (5) xuống cuối
  const statusOrder = { '3': 1, '5': 2 }
  filteredList.sort((a, b) => {
    const statusA = statusOrder[a.idTrangThai] || 99
    const statusB = statusOrder[b.idTrangThai] || 99

    if (statusA !== statusB) {
      return statusA - statusB
    }

    if (filters.sortBy === 'price-desc') {
      return b.giaBanThapNhat - a.giaBanThapNhat
    }
    if (filters.sortBy === 'price-asc') {
      return a.giaBanThapNhat - b.giaBanThapNhat
    }
    return a.tenSanPham.localeCompare(b.tenSanPham)
  })

  totalPages.value = Math.ceil(filteredList.length / itemsPerPage)
  sortedAndFilteredItems.value = filteredList
}

// Function to fetch all items for the main section
const fetchAllItems = async () => {
  isProductsLoading.value = true
  productsLoadError.value = ''
  try {
    const response = await productAPI.getProducts({ page: 0, size: 9999 })

    // Enrich product variants from the canonical discount endpoint. Keep the
    // full variant payload so each sale price remains paired with its base price.
    try {
      const allProductDetails = await productAPI.getAllProductDetailsWithDiscount()
      const discountMap = new Map()
      allProductDetails.forEach((detail) => {
        const basePrice = Number(detail.giaBan)
        const salePrice = Number(detail.giaGiamGia)
        const isValidActiveDiscount = detail.hasDiscount === true
          && Number.isFinite(basePrice)
          && Number.isFinite(salePrice)
          && basePrice > 0
          && salePrice > 0
          && salePrice < basePrice

        if (!detail.idSanPham || detail.id == null || !isValidActiveDiscount) return
        if (!discountMap.has(detail.idSanPham)) discountMap.set(detail.idSanPham, [])
        discountMap.get(detail.idSanPham).push(detail)
      })

      response.content.forEach((product) => {
        const variants = Array.isArray(product.chiTietSanPhams) ? product.chiTietSanPhams : []
        const variantKey = (variant) => variant.id != null
          ? `id:${variant.id}`
          : `variant:${variant.idMauSac ?? variant.tenMauSac ?? ''}:${variant.idKichCo ?? variant.tenKichCo ?? ''}`
        const mergedVariants = new Map(variants.map((variant) => [variantKey(variant), variant]))

        ;(discountMap.get(product.id) || []).forEach((discountedVariant) => {
          const key = variantKey(discountedVariant)
          mergedVariants.set(key, {
            ...(mergedVariants.get(key) || {}),
            ...discountedVariant
          })
        })

        product.chiTietSanPhams = [...mergedVariants.values()]
      })
    } catch (discountError) {
      console.warn('Failed to enrich homepage products with discount, using regular products:', discountError)
    }

    const statusOrder = { '3': 1, '5': 2 }
    const sortedData = response.content.filter(item => item.idTrangThai !== 4).sort((a, b) => {
      const statusA = statusOrder[a.idTrangThai] || 99
      const statusB = statusOrder[b.idTrangThai] || 99

      if (statusA !== statusB) {
        return statusA - statusB
      }
      return new Date(b.ngayTao) - new Date(a.ngayTao)
    })

    allItems.value = sortedData.map(item => {
      const mappedProduct = mapBackendToFrontend.product(item)
      const salePrice = Number(mappedProduct.discountPrice)
      const originalPrice = Number(mappedProduct.discountOriginalPrice)
      const isDiscounted = Boolean(mappedProduct.hasDiscount
        && salePrice > 0
        && originalPrice > salePrice)
      return {
        ...mappedProduct,
        price: isDiscounted ? salePrice : mappedProduct.price,
        originalPrice: isDiscounted ? originalPrice : null,
        hasDiscount: isDiscounted,
        discount: isDiscounted ? Math.round((1 - salePrice / originalPrice) * 100) : null,
        isFavorite: favorites.isFavorite(mappedProduct.id)
      }
    })
    sortAndFilterAllItems()
  } catch (err) {
    console.error('Lỗi khi lấy dữ liệu sản phẩm từ API:', err)
    productsLoadError.value = 'Không thể tải kho sản phẩm. Vui lòng thử lại.'
    allItems.value = []
    sortAndFilterAllItems()
  } finally {
    isProductsLoading.value = false
  }
}

// Dùng chung tập dữ liệu toàn kho để bộ sưu tập không phụ thuộc endpoint danh mục
// riêng vốn có thể không đồng bộ quyền truy cập hoặc tên thể loại.
const fetchAllCollections = async () => {
  isCollectionsLoading.value = true
  try {
    collections.value.forEach(collection => {
      const categoryKey = slugify(collection.categoryName)
      collectionErrors[collection.title] = productsLoadError.value
        ? 'Chưa thể tải sản phẩm thuộc danh mục này.'
        : ''
      collectionItems[collection.title] = allItems.value
        .filter(item => slugify(item.danhMuc || '') === categoryKey)
        .map(item => ({ ...item, isFavorite: favorites.isFavorite(item.id) }))
      collectionPagination[collection.title].currentPage = 0
      collectionPagination[collection.title].totalPages = Math.ceil(
        collectionItems[collection.title].length / collectionPagination[collection.title].itemsPerPage
      )
    })
  } finally {
    isCollectionsLoading.value = false
  }
}

const retryProductLoad = async () => {
  await fetchAllItems()
  await fetchAllCollections()
}

// Autoplay logic for main product list
const startAutoplay = () => {
  if (totalPages.value <= 1) {
    if (autoplayInterval.value) {
      clearInterval(autoplayInterval.value)
    }
    return
  }

  if (autoplayInterval.value) {
    clearInterval(autoplayInterval.value)
  }
  autoplayInterval.value = setInterval(() => {
    nextPageAutoPlay()
  }, 5000)
}

// Autoplay logic for collections
const startCollectionAutoplay = (collection) => {
  if (!collection) return

  if (collectionPagination[collection.title].totalPages <= 1) {
    if (collectionAutoplayIntervals[collection.title]) {
      clearInterval(collectionAutoplayIntervals[collection.title])
    }
    return
  }

  if (collectionAutoplayIntervals[collection.title]) {
    clearInterval(collectionAutoplayIntervals[collection.title])
  }
  collectionAutoplayIntervals[collection.title] = setInterval(() => {
    nextCollectionPageAutoPlay(collection.title)
  }, collection.interval)
}

onMounted(async () => {
  await favorites.refresh().catch((cause) => console.warn('Không thể tải yêu thích, tiếp tục hiển thị sản phẩm:', cause))
  await fetchAllItems()
})

onUnmounted(() => {
  clearInterval(autoplayInterval.value)
  for (const key in collectionAutoplayIntervals) {
    clearInterval(collectionAutoplayIntervals[key])
  }
})

// Computed property for main section pagination
const paginatedItems = computed(() => {
  const start = currentPage.value * itemsPerPage
  const end = start + itemsPerPage
  return sortedAndFilteredItems.value.slice(start, end)
})

// Computed property for collection section pagination
const paginatedCollectionItems = (collectionTitle) => {
  const collection = collectionItems[collectionTitle]
  if (!collection) {
    return []
  }
  const start = collectionPagination[collectionTitle].currentPage * collectionPagination[collectionTitle].itemsPerPage
  const end = start + collectionPagination[collectionTitle].itemsPerPage
  return collection.slice(start, end)
}

const nextCollectionPageAutoPlay = async (collectionTitle) => {
  const currentCollection = collectionPagination[collectionTitle]
  if (currentCollection.currentPage < currentCollection.totalPages - 1) {
    currentCollection.isFading = true
    await nextTick()
    setTimeout(() => {
      currentCollection.currentPage++
      currentCollection.isFading = false
    }, 200)
  } else {
    currentCollection.isFading = true
    await nextTick()
    setTimeout(() => {
      currentCollection.currentPage = 0
      currentCollection.isFading = false
    }, 200)
  }
}

const nextPageAutoPlay = async () => {
  if (currentPage.value < totalPages.value - 1) {
    isAllItemsFading.value = true
    await nextTick()
    setTimeout(() => {
      currentPage.value++
      isAllItemsFading.value = false
    }, 200)
  } else {
    isAllItemsFading.value = true
    await nextTick()
    setTimeout(() => {
      isAllItemsFading.value = false
    }, 200)
  }
}

const nextPage = async () => {
  if (currentPage.value < totalPages.value - 1) {
    startAutoplay()
    isAllItemsFading.value = true
    await nextTick()
    setTimeout(() => {
      currentPage.value++
      isAllItemsFading.value = false
      scrollToProducts('Tất cả sản phẩm')
    }, 200)
  }
}

const prevPage = async () => {
  if (currentPage.value > 0) {
    startAutoplay()
    isAllItemsFading.value = true
    await nextTick()
    setTimeout(() => {
      currentPage.value--
      isAllItemsFading.value = false
      scrollToProducts('Tất cả sản phẩm')
    }, 200)
  }
}

const scrollToProducts = (collectionTitle) => {
  router.push('/products')
}

const onPageClick = (page) => {
  currentPage.value = page - 1
  scrollToProducts('Tất cả sản phẩm')
  startAutoplay()
}

const nextCollectionPage = async (collectionTitle) => {
  const currentCollection = collectionPagination[collectionTitle]
  const collection = collections.value.find(c => c.title === collectionTitle)
  if (currentCollection.currentPage < currentCollection.totalPages - 1) {
    startCollectionAutoplay(collection)
    currentCollection.isFading = true
    await nextTick()
    setTimeout(() => {
      currentCollection.currentPage++
      currentCollection.isFading = false
      scrollToProducts(collectionTitle)
    }, 200)
  }
}

const prevCollectionPage = async (collectionTitle) => {
  const currentCollection = collectionPagination[collectionTitle]
  const collection = collections.value.find(c => c.title === collectionTitle)
  if (currentCollection.currentPage > 0) {
    startCollectionAutoplay(collection)
    currentCollection.isFading = true
    await nextTick()
    setTimeout(() => {
      currentCollection.currentPage--
      currentCollection.isFading = false
      scrollToProducts(collectionTitle)
    }, 200)
  }
}

const openCategory = (categoryName) => router.push({ path: '/products', query: { category: categoryName } })

watch(cart, () => {
  allItems.value = allItems.value.map((obj) => ({
    ...obj,
    isAdded: cart.value.some((cartItem) => cartItem.id === obj.id)
  }))
  collections.value.forEach(collection => {
    collectionItems[collection.title] = collectionItems[collection.title].map((obj) => ({
      ...obj,
      isAdded: cart.value.some((cartItem) => cartItem.id === obj.id)
    }))
  })
})
</script>

<template>
  <main class="fg-home">
  <!-- Banner Section -->
  <Banner @scroll-to-products="scrollToProducts" :collections="collections" :active-product-count="activeProductCount" />

  <div class="st-ticker" aria-hidden="true">
    <div class="st-ticker__track">
      <span v-for="n in 2" :key="n" class="st-ticker__group">
        <span class="st-ticker__item">ĐỔI TRẢ 7 NGÀY</span>
        <span class="st-ticker__dot"></span>
        <span class="st-ticker__item">HOÀN TIỀN THEO CHÍNH SÁCH</span>
        <span class="st-ticker__dot"></span>
        <span class="st-ticker__item">STRIKER SPORTSWEAR</span>
        <span class="st-ticker__dot"></span>
        <span class="st-ticker__item">THANH TOÁN COD · VNPAY</span>
        <span class="st-ticker__dot"></span>
        <span class="st-ticker__item">GIAO HÀNG TOÀN QUỐC</span>
        <span class="st-ticker__dot"></span>
        <span class="st-ticker__item">ĐỔI SIZE THEO CHÍNH SÁCH</span>
        <span class="st-ticker__dot"></span>
      </span>
    </div>
  </div>

  <section class="fg-home-service" aria-label="Quyền lợi mua sắm">
    <article><span class="fg-home-service__icon">↻</span><div><strong>Đổi trả trong 7 ngày</strong><small>Gửi yêu cầu theo chính sách của cửa hàng</small></div></article>
    <article><span class="fg-home-service__icon">♧</span><div><strong>Giao hàng toàn quốc</strong><small>Nhận hàng 1–3 ngày, freeship từ 500K</small></div></article>
    <article><span class="fg-home-service__icon">▤</span><div><strong>Thanh toán VNPay / COD</strong><small>Bảo mật, linh hoạt, kiểm hàng khi nhận</small></div></article>
    <article><span class="fg-home-service__icon">◇</span><div><strong>Cam kết chính hãng</strong><small>Sản phẩm STRIKER chính hãng</small></div></article>
  </section>

  <section class="fg-home-categories">
    <div class="fg-home-section-head"><div><p class="fg-eyebrow">MUA SẮM THEO MÔN</p><h2>Mua theo <em>môn thể thao</em></h2></div><router-link to="/products">Xem tất cả <span aria-hidden="true">→</span></router-link></div>
    <div v-if="sportCategoryCards.length" class="fg-home-categories__grid">
      <button v-for="category in sportCategoryCards" :key="category.name" class="fg-home-category" :style="category.image ? { backgroundImage: `linear-gradient(0deg, rgb(20 18 17 / 82%), rgb(20 18 17 / 3%) 75%), url('${category.image}')` } : undefined" @click="openCategory(category.name)">
        <span><small>{{ category.name }}</small><strong>{{ category.name }}</strong><em>{{ category.count }} sản phẩm</em></span><i aria-hidden="true">→</i>
      </button>
    </div>
    <div v-else-if="isProductsLoading" class="fg-home-empty">Đang tải danh mục sản phẩm…</div>
    <div v-else class="fg-home-empty">Chưa có danh mục sản phẩm để hiển thị.</div>
  </section>

  <section class="fg-home-flash">
    <div class="fg-home-section-head fg-home-flash__head">
      <div><p class="fg-eyebrow">ƯU ĐÃI ĐANG ÁP DỤNG</p><h2>Flash <em>Sale</em></h2></div>
      <router-link to="/discounts">Xem tất cả ưu đãi <span aria-hidden="true">→</span></router-link>
    </div>
    <div v-if="flashSaleItems.length" class="fg-home-flash__products">
      <CardList :items="flashSaleItems" label="Sản phẩm Flash Sale" @toggle-favorite="onToggleFavorite" />
    </div>
    <div v-else class="fg-home-empty fg-home-empty--flash">
      <span>Hiện chưa có sản phẩm trong đợt giảm giá đang áp dụng.</span>
      <router-link to="/discounts">Xem mã ưu đãi <span aria-hidden="true">→</span></router-link>
    </div>
  </section>

  <section class="fg-home-bestsellers">
    <div class="fg-home-section-head">
      <div><p class="fg-eyebrow">ĐƯỢC YÊU THÍCH NHẤT</p><h2>Sản phẩm <em>bán chạy</em></h2></div>
      <router-link to="/products">Tất cả sản phẩm <span aria-hidden="true">→</span></router-link>
    </div>
    <div v-if="bestSellerItems.length" class="fg-home-bestsellers__products">
      <CardList :items="bestSellerItems" label="Sản phẩm bán chạy" @toggle-favorite="onToggleFavorite" />
    </div>
    <div v-else-if="isProductsLoading" class="fg-home-empty">Đang tải sản phẩm…</div>
    <div v-else class="fg-home-empty">Chưa có dữ liệu sản phẩm để hiển thị.</div>
  </section>

  <section class="fg-home-promo" aria-label="Khám phá sản phẩm STRIKER">
    <div class="fg-home-promo__content">
      <p class="fg-eyebrow">STRIKER SPORTSWEAR</p>
      <h2>Tìm chiếc áo hợp <em>nhịp vận động của bạn</em></h2>
      <p>Khám phá các sản phẩm đang kinh doanh, chọn theo bộ môn và xem thông tin từng mẫu tại cửa hàng.</p>
      <router-link to="/products">Khám phá sản phẩm <span aria-hidden="true">→</span></router-link>
    </div>
  </section>
  </main>
</template>

<style scoped>
/* ===== Bảng màu STRIKER ===== */
.st-ticker,
.st-dark,
.st-all {
  --ink: #1c1917;
  --ink-soft: #292524;
  --strike: #a8372a;
  --cobalt: #a8372a;
  --chalk: #ffffff;
  --mist: #f5f5f4;
  --steel: #78716c;
}

.st-container {
  width: 100%;
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 1.25rem;
}

/* ===== Ticker LED ===== */
.st-ticker {
  background: var(--strike);
  color: var(--chalk);
  overflow: hidden;
}
.st-ticker__track {
  display: flex;
  width: max-content;
  animation: st-ticker-marquee 30s linear infinite;
  will-change: transform;
}

.st-ticker__group {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 1.5rem;
  padding: 0.6rem 0.75rem;
}

.st-ticker__item {
  font-family: var(--fg-sans, 'Be Vietnam Pro', sans-serif);
  font-weight: 800;
  font-size: 0.9rem;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  white-space: nowrap;
}

.st-ticker__dot {
  width: 6px;
  height: 6px;
  background: currentColor;
  opacity: 0.75;
  transform: rotate(45deg);
  flex-shrink: 0;
}

:deep(.fg-home-service) { margin-top: 0; }

@keyframes st-ticker-marquee {
  from { transform: translateX(0); }
  to { transform: translateX(-50%); }
}

/* ===== Khối bộ sưu tập nền tối ===== */
.st-dark {
  background: var(--ink);
  background-image:
    repeating-linear-gradient(
      115deg,
      rgba(255, 255, 255, 0.022) 0 2px,
      transparent 2px 74px
    );
  padding: 4.5rem 0 5rem;
}

.st-collection {
  position: relative;
  padding: 3.5rem 0;
}

.st-collection + .st-collection {
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

/* Số áo khổng lồ - dấu ấn riêng của STRIKER */
.st-jersey {
  position: absolute;
  top: 1.5rem;
  right: 2rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: clamp(7rem, 20vw, 17rem);
  line-height: 0.8;
  letter-spacing: -0.04em;
  color: transparent;
  -webkit-text-stroke: 2px rgba(255, 255, 255, 0.09);
  pointer-events: none;
  user-select: none;
}

.st-collection__head {
  position: relative;
  z-index: 1;
  max-width: 46rem;
  margin-bottom: 2.75rem;
}

.st-eyebrow {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 1rem;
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

.st-eyebrow--light {
  color: var(--cobalt);
}

.st-eyebrow--light .st-eyebrow__bar {
  background: var(--cobalt);
}

.st-display {
  font-family: 'Playfair Display', Georgia, serif;
  font-weight: 600;
  font-size: clamp(2.75rem, 7vw, 5rem);
  line-height: 1.05;
  letter-spacing: -0.015em;
  text-transform: uppercase;
  color: var(--chalk);
  margin: 0 0 1rem;
}

.st-display--ink {
  color: var(--ink);
}

.st-lead {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 1.05rem;
  line-height: 1.65;
  color: var(--steel);
  margin: 0;
}

.st-lead--ink {
  color: #4a5563;
}

/* ===== Khung sản phẩm ===== */
.st-panel {
  position: relative;
  background: rgba(255, 255, 255, 0.035);
  border: 1px solid rgba(255, 255, 255, 0.09);
  border-radius: 4px;
  padding: 2rem 1.5rem 1.5rem;
}

.st-panel--light {
  background: var(--mist);
  border: 1px solid #dde3ea;
}

.st-collection-status,
.st-product-status {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0.75rem;
  text-align: center;
}

.st-collection-status {
  min-height: 8rem;
  color: #b6c0cc;
}

.st-collection-link {
  color: #ff7358;
  font-weight: 700;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.st-product-status {
  min-height: 18rem;
  padding: 2rem 1rem;
  color: #4a5563;
}

.st-product-status__title,
.st-product-status__hint {
  margin: 0;
}

.st-product-status__title {
  color: var(--ink);
  font-size: 1.1rem;
  font-weight: 800;
}

.st-product-status__hint {
  max-width: 34rem;
}

@keyframes st-spin {
  to { transform: rotate(360deg); }
}

.st-spinner {
  width: 1.6rem;
  height: 1.6rem;
  border: 3px solid rgba(16, 20, 26, 0.15);
  border-top-color: var(--strike);
  border-radius: 50%;
  animation: st-spin 0.8s linear infinite;
}

.st-product-retry {
  padding: 0.65rem 1rem;
  background: var(--ink);
  color: var(--chalk);
  border: 0;
  border-radius: 3px;
  font-weight: 700;
  cursor: pointer;
}

.st-product-retry:hover { background: var(--strike); }

.st-fade {
  transition: opacity 0.25s ease, transform 0.25s ease;
}

.st-fade.is-hidden {
  opacity: 0;
  transform: translateY(6px);
}

/* Nút điều hướng */
.st-nav {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 3rem;
  height: 3rem;
  display: grid;
  place-items: center;
  background: var(--strike);
  color: var(--chalk);
  border: none;
  border-radius: 2px;
  cursor: pointer;
  opacity: 0;
  transition: opacity 0.25s ease, background 0.25s ease;
  z-index: 20;
}

.st-nav svg {
  width: 1.5rem;
  height: 1.5rem;
}

.group:hover .st-nav,
.st-nav:focus-visible {
  opacity: 1;
}

.st-nav:hover {
  background: var(--ink);
}

.st-panel--light .st-nav:hover {
  background: var(--cobalt);
}

.st-nav--prev { left: -1.5rem; }
.st-nav--next { right: -1.5rem; }

/* Chấm chỉ trang */
.st-dots {
  display: flex;
  justify-content: center;
  gap: 0.4rem;
  margin-top: 1.75rem;
}

.st-dot {
  width: 1.5rem;
  height: 3px;
  background: rgba(255, 255, 255, 0.2);
  transition: background 0.3s ease, width 0.3s ease;
}

.st-dot.is-active {
  width: 3rem;
  background: var(--strike);
}

/* ===== Khối tất cả sản phẩm ===== */
.st-all {
  background: var(--chalk);
  padding: 5rem 0 6rem;
}

.st-all__head {
  max-width: 48rem;
  margin-bottom: 2.5rem;
}

.st-controls {
  display: flex;
  flex-wrap: wrap;
  align-items: stretch;
  gap: 0.75rem;
  padding: 1rem;
  margin-bottom: 2rem;
  background: var(--ink);
  border-radius: 4px;
}

.st-field {
  position: relative;
  display: flex;
  align-items: center;
  flex: 1 1 16rem;
}

.st-field__icon {
  position: absolute;
  left: 0.9rem;
  width: 1.15rem;
  height: 1.15rem;
  color: var(--steel);
  pointer-events: none;
}

.st-input,
.st-select {
  width: 100%;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.98rem;
  color: var(--chalk);
  background: var(--ink-soft);
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 3px;
  padding: 0.85rem 1rem 0.85rem 2.75rem;
  transition: border-color 0.2s ease;
}

.st-select {
  padding-left: 1rem;
  padding-right: 2.5rem;
  appearance: none;
  cursor: pointer;
}

.st-input::placeholder {
  color: var(--steel);
}

.st-input:focus,
.st-select:focus {
  outline: none;
  border-color: var(--strike);
}

.st-field--select {
  flex: 0 1 15rem;
}

.st-field__caret {
  position: absolute;
  right: 0.9rem;
  width: 1.1rem;
  height: 1.1rem;
  color: var(--strike);
  pointer-events: none;
}

.st-count {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  padding: 0 1.25rem;
  background: var(--strike);
  border-radius: 3px;
}

.st-count__num {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.9rem;
  line-height: 1;
  color: var(--chalk);
}

.st-count__label {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.8rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.85);
  max-width: 5rem;
  line-height: 1.15;
}

/* ===== Phân trang ===== */
.st-pager {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1.25rem;
  margin-top: 2.5rem;
}

.st-pager__info {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 600;
  font-size: 0.95rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: #4a5563;
  margin: 0;
}

.st-pager__info strong {
  color: var(--strike);
}

.st-pager__list {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 0.4rem;
}

.st-page {
  min-width: 2.75rem;
  height: 2.75rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 1.05rem;
  color: var(--ink);
  background: var(--chalk);
  border: 1px solid #d5dbe3;
  border-radius: 2px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.st-page:hover {
  border-color: var(--ink);
}

.st-page.is-active {
  background: var(--ink);
  border-color: var(--ink);
  color: var(--chalk);
}

/* ===== Focus rõ ràng cho bàn phím ===== */
.st-nav:focus-visible,
.st-page:focus-visible,
.st-input:focus-visible,
.st-select:focus-visible {
  outline: 3px solid var(--cobalt);
  outline-offset: 2px;
}

/* ===== Responsive ===== */
@media (max-width: 768px) {
  .st-nav--prev { left: 0.25rem; }
  .st-nav--next { right: 0.25rem; }
  .st-nav { opacity: 1; }
  .st-jersey { opacity: 0.5; }
  .st-controls { padding: 0.75rem; }
  .st-count { flex: 1 1 100%; justify-content: center; padding: 0.75rem; }
  .st-count__label { max-width: none; }
}

/* ===== Tôn trọng thiết lập giảm chuyển động ===== */
@media (prefers-reduced-motion: reduce) {
  .st-spinner { animation: none; }
  .st-fade,
  .st-nav,
  .st-dot,
  .st-page { transition: none; }
}

.fg-home-promo {
  display: flex;
  align-items: center;
  width: min(1280px, calc(100% - 40px));
  min-height: 250px;
  margin: 0 auto 64px;
  padding: clamp(26px, 5vw, 58px);
  overflow: hidden;
  color: #fff;
  background-color: #30251f;
  background-image: linear-gradient(90deg, rgb(37 26 20 / 92%) 0%, rgb(37 26 20 / 78%) 44%, rgb(37 26 20 / 10%) 100%), url('/hero-running-group-real.jpg');
  background-position: center, center 20%;
  background-size: cover;
}

.fg-home-promo__content { width: min(100%, 620px); }
.fg-home-promo .fg-eyebrow { margin: 0 0 10px; color: #f0b2a7; }
.fg-home-promo h2 { margin: 0; color: #fff; font: 500 clamp(28px, 4vw, 46px)/1.12 var(--fg-serif); }
.fg-home-promo h2 em { color: #f0b2a7; font-weight: 500; }
.fg-home-promo__content > p:not(.fg-eyebrow) { max-width: 480px; margin: 14px 0 22px; color: rgb(255 255 255 / 82%); font-size: 14px; line-height: 1.7; }
.fg-home-promo a { display: inline-flex; align-items: center; gap: 14px; min-height: 44px; padding: 0 18px; color: var(--fg-ink); background: #fff; font-size: 13px; font-weight: 600; text-decoration: none; transition: background .18s ease, color .18s ease; }
.fg-home-promo a:hover { color: #fff; background: var(--fg-red); }
.fg-home-flash .fg-home-empty--flash { display: flex; align-items: center; justify-content: center; flex-wrap: wrap; gap: 14px 22px; border-color: rgb(255 255 255 / 16%); color: rgb(255 255 255 / 72%); background: rgb(255 255 255 / 5%); }
.fg-home-flash .fg-home-empty--flash a { color: #f0b2a7; font-size: 12px; text-decoration: none; white-space: nowrap; }
.fg-home-flash .fg-home-empty--flash a:hover { color: #fff; text-decoration: underline; }

@media (max-width: 600px) {
  .fg-home-promo { width: calc(100% - 28px); min-height: 270px; margin-bottom: 36px; padding: 24px 18px; background-image: linear-gradient(90deg, rgb(37 26 20 / 90%) 0%, rgb(37 26 20 / 70%) 100%), url('/hero-running-group-real.jpg'); }
}
</style>
