<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useToast } from 'vue-toastification'
import { productAPI, imageUrl, mapBackendToFrontend } from '../services/productAPI.js'
import { cartService } from '../services/cartAPI.js'
import { useConfirm } from '@/composables/useConfirm.js'
import { useModalBehavior } from '@/composables/useModalBehavior.js'
import { useFavorites } from '@/composables/useFavorites.js'

const route = useRoute()
const router = useRouter()
const toast = useToast()
const { confirm } = useConfirm()
const favorites = useFavorites()

const loading = ref(true)
const notFound = ref(false)
const info = ref(null)        // thông tin chung (SanPhamResponse)
const variants = ref([])      // mọi biến thể đang hoạt động, kể cả hết hàng
const selectedColor = ref(null)
const selectedSizeId = ref(null)
const quantity = ref(1)
const adding = ref(false)
const favoriteBusy = ref(false)
const relatedProducts = ref([])
const showSizeGuide = ref(false)
useModalBehavior(showSizeGuide, () => { showSizeGuide.value = false })
const activeInfoTab = ref('description')
const galleryIndex = ref(0)
const bodyHeight = ref(170)
const bodyWeight = ref(70)

const SIZE_ORDER = ['XS', 'S', 'M', 'L', 'XL', 'XXL', '2XL', '3XL', '4XL', '5XL']
const sizeRank = (s) => { const i = SIZE_ORDER.indexOf(String(s).toUpperCase()); return i === -1 ? 99 : i }
const canonicalSizeName = (value) => String(value || '').toUpperCase().replace(/^2XL$/, 'XXL')
const money = (v) => new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(v || 0)

/** Giữ cả màu đã hết để khách vẫn thấy đúng tình trạng kho của từng lựa chọn. */
const colors = computed(() => {
  const m = new Map()
  variants.value.forEach((v) => {
    if (!m.has(v.idMauSac)) m.set(v.idMauSac, { id: v.idMauSac, name: v.tenMauSac, code: v.maMauSac, hex: v.maMauSacHex, stock: 0 })
    m.get(v.idMauSac).stock += Number(v.soLuongTonKho) || 0
  })
  return [...m.values()]
})
const hetHang = computed(() => !loading.value && variants.value.length > 0 && variants.value.every((v) => !(v.soLuongTonKho > 0)))

/** Mọi size của màu đang chọn; size hết hàng vẫn hiện nhưng không chọn được. */
const sizes = computed(() => variants.value
  .filter((v) => v.idMauSac === selectedColor.value?.id)
  .map((v) => ({ id: v.idKichCo, name: v.tenKichCo, stock: Number(v.soLuongTonKho) || 0, variant: v }))
  .sort((a, b) => sizeRank(a.name) - sizeRank(b.name)))

const selectedVariant = computed(() => sizes.value.find((s) => s.id === selectedSizeId.value)?.variant || null)
const selectedStock = computed(() => Number(selectedVariant.value?.soLuongTonKho) || 0)
const isFavorite = computed(() => favorites.isFavorite(info.value?.id))
const colorSwatch = (color) => {
  const hex = String(color?.hex || '').trim()
  return /^#[\da-f]{6}$/i.test(hex) ? hex : '#b8b8b5'
}
const price = computed(() => {
  const v = selectedVariant.value
  if (v) return { now: v.hasDiscount && v.giaGiamGia ? v.giaGiamGia : v.giaBan, was: v.hasDiscount ? v.giaBan : null, deal: v.tenDotGiamGia }
  const ps = variants.value.map((x) => (x.hasDiscount && x.giaGiamGia ? x.giaGiamGia : x.giaBan)).filter(Boolean)
  return { now: ps.length ? Math.min(...ps) : 0, was: null, deal: null, from: ps.length > 1 }
})
const galleryImages = computed(() => {
  const candidates = [
    { url: info.value?.urlAnhDaiDien, label: 'Ảnh đại diện' },
    ...variants.value.map((v) => ({ url: v.urlAnhSanPham || v.anhSanPham, label: `${v.tenMauSac || ''} ${v.tenKichCo || ''}`.trim() }))
  ]
  const unique = new Map()
  candidates.forEach((item) => {
    if (!item.url) return
    const src = imageUrl(item.url)
    if (!unique.has(src)) unique.set(src, { src, label: item.label || info.value?.tenSanPham || 'Ảnh sản phẩm' })
  })
  return [...unique.values()]
})
const image = computed(() => galleryImages.value[galleryIndex.value]?.src || imageUrl(info.value?.urlAnhDaiDien))
const onImageError = (event) => {
  if (event.target.dataset.fallbackApplied) return
  event.target.dataset.fallbackApplied = 'true'
  event.target.src = '/placeholder-product.svg'
}

const selectColor = (c) => {
  selectedColor.value = c
  const first = sizes.value.find((s) => s.stock > 0) || sizes.value[0]
  selectedSizeId.value = first ? first.id : null
  quantity.value = 1
  const variantImage = first?.variant?.urlAnhSanPham
  const imageIndex = galleryImages.value.findIndex((item) => item.src === imageUrl(variantImage))
  if (imageIndex >= 0) galleryIndex.value = imageIndex
}
const selectSize = (s) => {
  if (s.stock <= 0) {
    toast.warning(`Màu ${selectedColor.value?.name || 'đang chọn'} · size ${s.name} hiện đã hết hàng.`)
    return
  }
  selectedSizeId.value = s.id
  quantity.value = 1
}
const setGalleryImage = (index) => { galleryIndex.value = (index + galleryImages.value.length) % galleryImages.value.length }
const toggleFavorite = async () => {
  if (!info.value || favoriteBusy.value) return
  favoriteBusy.value = true
  try {
    const added = await favorites.toggle(info.value.id)
    toast.success(added ? 'Đã thêm vào yêu thích' : 'Đã xóa khỏi yêu thích')
  } catch (e) {
    toast.info(e?.message || 'Không thể cập nhật danh sách yêu thích')
  } finally {
    favoriteBusy.value = false
  }
}
const sizeChart = [
  { name: 'S', minHeight: 155, maxHeight: 164, minWeight: 50, maxWeight: 57, chest: 88, length: 66, eu: '36 / 38' },
  { name: 'M', minHeight: 163, maxHeight: 170, minWeight: 57, maxWeight: 65, chest: 94, length: 69, eu: '40' },
  { name: 'L', minHeight: 168, maxHeight: 175, minWeight: 65, maxWeight: 73, chest: 100, length: 72, eu: '42' },
  { name: 'XL', minHeight: 173, maxHeight: 180, minWeight: 72, maxWeight: 82, chest: 106, length: 75, eu: '44' },
  { name: 'XXL', minHeight: 178, maxHeight: 190, minWeight: 82, maxWeight: 95, chest: 112, length: 78, eu: '46' }
]
const matchingBodySizes = computed(() => sizeChart
  .filter((row) => bodyHeight.value >= row.minHeight && bodyHeight.value <= row.maxHeight
    && bodyWeight.value >= row.minWeight && bodyWeight.value <= row.maxWeight)
  .map((row) => ({
    ...row,
    distance: Math.abs(bodyHeight.value - (row.minHeight + row.maxHeight) / 2) / 10
      + Math.abs(bodyWeight.value - (row.minWeight + row.maxWeight) / 2) / 8
  }))
  .sort((a, b) => {
    const aStock = sizes.value.find((s) => canonicalSizeName(s.name) === canonicalSizeName(a.name))?.stock || 0
    const bStock = sizes.value.find((s) => canonicalSizeName(s.name) === canonicalSizeName(b.name))?.stock || 0
    return Number(bStock > 0) - Number(aStock > 0) || a.distance - b.distance
  }))
const suggestedSize = computed(() => matchingBodySizes.value[0] || null)
const suggestedSizeInventory = computed(() => {
  if (!suggestedSize.value) return null
  return sizes.value.find((s) => canonicalSizeName(s.name) === canonicalSizeName(suggestedSize.value.name)) || null
})
const sizeAvailability = (name) => {
  const item = sizes.value.find((s) => canonicalSizeName(s.name) === canonicalSizeName(name))
  if (!item) return { label: `Không bán size ${name}`, className: 'is-unavailable' }
  if (item.stock <= 0) return { label: 'Hết hàng', className: 'is-out-of-stock' }
  return { label: `Còn ${item.stock} sản phẩm`, className: 'is-in-stock' }
}
const chooseSuggestedSize = () => {
  if (!suggestedSize.value) {
    toast.info('Số đo hiện tại nằm ngoài phạm vi của các size trong bảng.')
    return
  }
  const matchingSize = suggestedSizeInventory.value
  if (!matchingSize) {
    toast.info(`Màu ${selectedColor.value?.name || 'đang chọn'} không kinh doanh size ${suggestedSize.value.name}.`)
    return
  }
  if (matchingSize.stock <= 0) {
    toast.warning(`Màu ${selectedColor.value?.name || 'đang chọn'} · size ${matchingSize.name} hiện đã hết hàng.`)
    return
  }
  selectSize(matchingSize)
  showSizeGuide.value = false
}
watch(quantity, (q) => {
  const max = selectedVariant.value?.soLuongTonKho || 1
  if (!Number.isInteger(q) || q < 1) quantity.value = 1
  else if (q > max) quantity.value = max
})

const addToCart = async (goToCart) => {
  const v = selectedVariant.value
  if (!v) { toast.info('Vui lòng chọn màu và size'); return }
  const ok = await confirm({
    title: goToCart ? 'Mua ngay sản phẩm này?' : 'Thêm vào giỏ hàng?',
    details: [`${info.value.tenSanPham}`, `Mã: ${v.ma} · ${v.tenMauSac} / ${v.tenKichCo}`, `Số lượng: ${quantity.value}`, `Đơn giá: ${money(price.value.now)}`],
    confirmText: goToCart ? 'Mua ngay' : 'Thêm vào giỏ'
  })
  if (!ok) return
  adding.value = true
  try {
    await cartService.addToCart(v.id, quantity.value, price.value.now)
    toast.success('Đã thêm vào giỏ hàng')
    if (goToCart) router.push('/cart')
  } catch (e) {
    toast.error(e?.response?.data || e.message || 'Chưa thêm được vào giỏ hàng')
  } finally {
    adding.value = false
  }
}

const load = async () => {
  loading.value = true
  notFound.value = false
  relatedProducts.value = []
  try {
    const id = route.params.id
    const [p, d, catalog] = await Promise.all([
      productAPI.getProductInfo(id),
      productAPI.getProductDetailsWithDiscount(id),
      productAPI.getProducts({ page: 0, size: 100 }).catch(() => ({ content: [] }))
    ])
    info.value = p
    variants.value = d
    relatedProducts.value = (catalog?.content || [])
      .filter((item) => item.id !== p.id && item.idDanhMuc === p.idDanhMuc)
      .slice(0, 4)
      .map((item) => {
        const product = mapBackendToFrontend.product(item)
        const onSale = product.hasDiscount && Number(product.discountPrice) > 0
          && Number(product.discountPrice) < Number(product.price)
        return {
          ...product,
          displayPrice: onSale ? Number(product.discountPrice) : Number(product.price),
          originalPrice: onSale ? Number(product.discountOriginalPrice) : null
        }
      })
    galleryIndex.value = 0
    if (colors.value.length) selectColor(colors.value[0])
  } catch (e) {
    notFound.value = true
  } finally {
    loading.value = false
  }
}

watch(() => route.params.id, load)
onMounted(() => {
  favorites.refresh().catch((e) => console.warn('Không tải được yêu thích:', e))
  load()
})
</script>

<template>
  <main class="fg-product-page">
    <div v-if="loading" class="fg-product-state">Đang tải thông tin sản phẩm…</div>
    <div v-else-if="notFound" class="fg-product-state">
      <h1>Sản phẩm không khả dụng</h1><router-link class="fg-button fg-button--dark" to="/products">Quay lại danh sách</router-link>
    </div>
    <template v-else>
      <section class="fg-product-main">
        <div class="fg-product-gallery">
          <div class="fg-gallery-stage">
            <div class="fg-product-image"><img :src="image" :alt="galleryImages[galleryIndex]?.label || info.tenSanPham" @error="onImageError" /><span class="fg-gallery-label">{{ galleryImages[galleryIndex]?.label || 'Ảnh sản phẩm' }}</span></div>
            <div v-if="galleryImages.length > 1" class="fg-gallery-nav"><button aria-label="Ảnh trước" @click="setGalleryImage(galleryIndex - 1)">‹</button><button aria-label="Ảnh tiếp theo" @click="setGalleryImage(galleryIndex + 1)">›</button></div>
          </div>
          <div v-if="galleryImages.length" class="fg-product-thumbs"><button v-for="(galleryImage, index) in galleryImages" :key="galleryImage.src" :class="{ 'is-selected': galleryIndex === index }" :aria-label="galleryImage.label" @click="setGalleryImage(index)"><img :src="galleryImage.src" :alt="galleryImage.label" @error="onImageError" /></button></div>
        </div>
        <div class="fg-product-info">
          <p class="fg-product-category">{{ info.tenDanhMuc || 'STRIKER' }}</p>
          <h1>{{ info.tenSanPham }}</h1>
          <p class="fg-product-meta">Đã bán {{ info.tongSoLuongDaBan || 0 }}</p>
          <div class="fg-product-price"><strong>{{ price.from ? 'Từ ' : '' }}{{ money(price.now) }}</strong><s v-if="price.was">{{ money(price.was) }}</s><span v-if="price.deal">{{ price.deal }}</span></div>
          <p v-if="info.moTaNgan" class="fg-product-summary">{{ info.moTaNgan }}</p>
          <div v-if="!variants.length" class="fg-product-out" role="status">Thông tin màu sắc, kích cỡ và tồn kho đang được cập nhật.</div>
          <div v-else-if="hetHang" class="fg-product-out" role="status">Sản phẩm hiện đã hết hàng ở tất cả màu và kích cỡ.</div>
          <template v-if="colors.length">
            <div class="fg-option">
              <div class="fg-option__heading"><strong>Màu sắc</strong><span>{{ selectedColor?.name }}</span></div>
              <div class="fg-color-swatches" role="group" aria-label="Chọn màu sắc">
                <button v-for="c in colors" :key="c.id" type="button" :class="['fg-color-swatch', { 'is-selected': selectedColor?.id === c.id, 'is-out': c.stock === 0 }]" :style="{ '--product-swatch': colorSwatch(c) }" :aria-label="`${c.name}${c.stock > 0 ? `, còn ${c.stock} sản phẩm` : ', hết hàng'}`" :aria-pressed="selectedColor?.id === c.id" :title="c.name" @click="selectColor(c)"><span></span></button>
                <span class="fg-color-name">{{ selectedColor?.name }}</span>
              </div>
            </div>
            <div class="fg-option">
              <div class="fg-option__heading"><strong>Kích cỡ</strong><button type="button" class="fg-text-button" @click="showSizeGuide = true">Bảng hướng dẫn chọn size</button></div>
              <div class="fg-option-list"><button v-for="s in sizes" :key="s.id" :class="['fg-size-chip', { 'is-selected': selectedSizeId === s.id, 'is-disabled': s.stock === 0 }]" :aria-label="`Size ${s.name}: ${s.stock > 0 ? `còn ${s.stock} sản phẩm` : 'hết hàng, nhấn để xem thông báo'}`" :title="s.stock === 0 ? 'Hết hàng — nhấn để xem thông báo' : `Còn ${s.stock}`" @click="selectSize(s)">{{ s.name }}</button></div>
              <small v-if="selectedVariant && selectedStock === 0" class="fg-stock-warning" role="status">Màu {{ selectedColor?.name }} · size {{ selectedVariant.tenKichCo }} hiện đã hết hàng.</small>
              <small v-else-if="selectedVariant" class="fg-stock-ok" role="status">Còn hàng — {{ selectedStock }} sản phẩm</small>
            </div>
            <div class="fg-quantity-row"><strong>Số lượng</strong><div class="fg-quantity"><button aria-label="Giảm số lượng" :disabled="quantity <= 1" @click="quantity--">−</button><input v-model.number="quantity" type="number" min="1" :max="selectedStock || 1" aria-label="Số lượng" /><button aria-label="Tăng số lượng" :disabled="!selectedStock || quantity >= selectedStock" @click="quantity++">+</button></div></div>
            <div class="fg-buy-row">
              <button class="fg-button fg-button--outline" :disabled="!selectedVariant || !selectedStock || adding" @click="addToCart(false)"><svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor"><path d="M3 3h2l2.2 11.2a2 2 0 0 0 2 1.6h7.8a2 2 0 0 0 1.9-1.4L21 8H6" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/><circle cx="10" cy="20" r="1"/><circle cx="18" cy="20" r="1"/></svg>Thêm vào giỏ</button>
              <button class="fg-button fg-button--dark" :disabled="!selectedVariant || !selectedStock || adding" @click="addToCart(true)">{{ adding ? 'Đang xử lý…' : 'Mua ngay' }}</button>
              <button class="fg-button fg-button--favorite" :class="{ 'is-favorite': isFavorite }" :disabled="favoriteBusy" :aria-pressed="isFavorite" :aria-label="isFavorite ? 'Bỏ yêu thích' : 'Thêm vào yêu thích'" @click="toggleFavorite"><svg viewBox="0 0 24 24" :fill="isFavorite ? 'currentColor' : 'none'" stroke="currentColor" aria-hidden="true"><path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8l1.1 1.1L12 21l7.8-7.5 1.1-1.1a5.5 5.5 0 0 0-.1-7.8Z" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg></button>
            </div>
          </template>
          <div class="fg-product-assurance" aria-label="Thông tin mua hàng">
            <div><span aria-hidden="true">↗</span><p>Giao hàng toàn quốc, miễn phí cho đơn từ 500.000đ</p></div>
            <div><span aria-hidden="true">↻</span><p>Đổi trả trong 7 ngày theo chính sách</p></div>
            <div><span aria-hidden="true">✓</span><p>Sản phẩm STRIKER chính hãng</p></div>
          </div>
        </div>
      </section>

      <section class="fg-product-details">
        <div class="fg-product-tabs" role="tablist">
          <button :class="{ 'is-active': activeInfoTab === 'description' }" @click="activeInfoTab = 'description'">Mô tả & công nghệ vải</button>
          <button :class="{ 'is-active': activeInfoTab === 'size' }" @click="activeInfoTab = 'size'">Bảng quy đổi kích cỡ</button>
          <button :class="{ 'is-active': activeInfoTab === 'reviews' }" @click="activeInfoTab = 'reviews'">Đánh giá</button>
        </div>
        <div v-if="activeInfoTab === 'description'" class="fg-product-detail-body">
          <h2>Thông tin sản phẩm</h2>
          <p>{{ info.moTa || 'Thông tin chi tiết đang được cập nhật.' }}</p>
          <dl><template v-for="row in [['Mã sản phẩm', info.ma], ['Thương hiệu', info.tenThuongHieu], ['Thể loại', info.tenDanhMuc], ['Chất liệu', info.tenChatLieu]].filter((entry) => entry[1])" :key="row[0]"><dt>{{ row[0] }}</dt><dd>{{ row[1] }}</dd></template></dl>
        </div>
        <div v-else-if="activeInfoTab === 'size'" class="fg-product-detail-body fg-size-conversion">
          <h2>Bảng quy đổi kích cỡ</h2>
          <p>Thông số dưới đây mang tính tham khảo; tồn kho theo màu và size được hiển thị ở phần chọn sản phẩm phía trên.</p>
          <div class="fg-size-table-wrap"><table class="fg-size-table"><thead><tr><th>SIZE</th><th>CHIỀU CAO (CM)</th><th>CÂN NẶNG (KG)</th><th>NGỰC (CM)</th><th>DÀI ÁO (CM)</th><th>QUY ĐỔI EU</th><th>TỒN KHO · {{ selectedColor?.name || 'MÀU' }}</th></tr></thead><tbody><tr v-for="row in sizeChart" :key="row.name"><td>{{ row.name }}</td><td>{{ row.minHeight }} – {{ row.maxHeight }}</td><td>{{ row.minWeight }} – {{ row.maxWeight }}</td><td>{{ row.chest }}</td><td>{{ row.length }}</td><td>{{ row.eu }}</td><td><span :class="['fg-size-inventory', sizeAvailability(row.name).className]">{{ sizeAvailability(row.name).label }}</span></td></tr></tbody></table></div>
          <button class="fg-button fg-button--outline" @click="showSizeGuide = true">Mở bảng hướng dẫn chọn size</button>
        </div>
        <div v-else class="fg-product-detail-body fg-review-section">
          <h2>Đánh giá khách hàng</h2>
          <div class="fg-review-empty" role="status">
            <div class="fg-review-empty__score"><strong>—</strong><span aria-hidden="true">☆☆☆☆☆</span><small>Chưa có số liệu</small></div>
            <div class="fg-review-empty__message"><h3>Chưa có dữ liệu đánh giá</h3><p>Hệ thống hiện chưa cung cấp đánh giá hoặc số sao cho sản phẩm này. Phần nhận xét sẽ hiển thị khi có dữ liệu thật; không dùng đánh giá mẫu.</p></div>
          </div>
        </div>
      </section>

      <section v-if="relatedProducts.length" class="fg-related-products" aria-labelledby="fg-related-title">
        <div class="fg-related-products__heading"><p class="fg-product-category">GỢI Ý CHO BẠN</p><h2 id="fg-related-title">Có thể bạn <em>cũng thích</em></h2></div>
        <div class="fg-related-products__grid">
          <router-link v-for="item in relatedProducts" :key="item.id" :to="`/product/${item.id}`" class="fg-related-card">
            <div class="fg-related-card__image"><img :src="item.imageUrl" :alt="item.title" loading="lazy" @error="onImageError" /></div>
            <p class="fg-related-card__category">{{ item.danhMuc }}</p><h3>{{ item.title }}</h3>
            <div class="fg-related-card__price"><strong>{{ money(item.displayPrice) }}</strong><s v-if="item.originalPrice">{{ money(item.originalPrice) }}</s></div>
            <div v-if="item.colors?.length" class="fg-card-colors" aria-label="Màu sản phẩm"><span v-for="color in item.colors.slice(0, 5)" :key="color" class="fg-card-color" :style="{ '--swatch-display': colorSwatch(color) }" :title="color"></span></div>
          </router-link>
        </div>
      </section>
    </template>

    <Transition name="store-modal">
    <div v-if="showSizeGuide" class="fg-modal-backdrop" @click.self="showSizeGuide = false">
      <section class="fg-size-modal" role="dialog" aria-modal="true" aria-labelledby="fg-size-title">
        <div class="fg-size-modal__head"><h2 id="fg-size-title">Bảng hướng dẫn chọn size</h2><button aria-label="Đóng bảng size" @click="showSizeGuide = false">×</button></div>
        <div class="fg-size-guide-controls">
          <label class="fg-size-guide-control"><span>Chiều cao <strong>{{ bodyHeight }} cm</strong></span><input v-model.number="bodyHeight" type="range" min="140" max="195" aria-label="Chiều cao của bạn" /></label>
          <label class="fg-size-guide-control"><span>Cân nặng <strong>{{ bodyWeight }} kg</strong></span><input v-model.number="bodyWeight" type="range" min="35" max="120" aria-label="Cân nặng của bạn" /></label>
          <div class="fg-size-suggestion" aria-live="polite"><small>SIZE GỢI Ý</small><strong>{{ suggestedSize?.name || '—' }}</strong><span v-if="!suggestedSize" class="fg-size-suggestion__state is-unavailable">Số đo chưa phù hợp với các size đang kinh doanh</span><span v-else-if="!suggestedSizeInventory" class="fg-size-suggestion__state is-unavailable">Màu {{ selectedColor?.name || 'đang chọn' }} không kinh doanh size {{ suggestedSize.name }}</span><span v-else-if="suggestedSizeInventory.stock === 0" class="fg-size-suggestion__state is-out-of-stock">Size {{ suggestedSizeInventory.name }} hiện đã hết hàng</span><span v-else class="fg-size-suggestion__state is-in-stock">Còn {{ suggestedSizeInventory.stock }} sản phẩm</span></div>
        </div>
        <div class="fg-size-table-wrap"><table class="fg-size-table"><thead><tr><th>SIZE</th><th>CHIỀU CAO (CM)</th><th>CÂN NẶNG (KG)</th><th>NGỰC (CM)</th><th>DÀI ÁO (CM)</th><th>QUY ĐỔI EU</th><th>TỒN KHO · {{ selectedColor?.name || 'MÀU' }}</th></tr></thead><tbody><tr v-for="row in sizeChart" :key="row.name" :class="{ 'is-suggested': row.name === suggestedSize?.name }"><td>{{ row.name }}</td><td>{{ row.minHeight }} – {{ row.maxHeight }}</td><td>{{ row.minWeight }} – {{ row.maxWeight }}</td><td>{{ row.chest }}</td><td>{{ row.length }}</td><td>{{ row.eu }}</td><td><span :class="['fg-size-inventory', sizeAvailability(row.name).className]">{{ sizeAvailability(row.name).label }}</span></td></tr></tbody></table></div>
        <p class="fg-size-modal__note">Bảng số đo chỉ mang tính tham khảo. Tình trạng còn hàng được đối chiếu theo dữ liệu tồn kho của màu đang chọn; số đo ngoài mọi khoảng size sẽ không tự gợi ý size gần nhất.</p>
        <div class="fg-size-modal__actions"><button class="fg-button fg-button--outline" @click="showSizeGuide = false">Đóng</button><button class="fg-button fg-button--dark" @click="chooseSuggestedSize">{{ suggestedSize ? `Chọn size ${suggestedSize.name}` : 'Kiểm tra số đo' }}</button></div>
      </section>
    </div>
    </Transition>
  </main>
</template>
