<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useToast } from 'vue-toastification'
import { imageUrl, productAPI } from '../services/productAPI.js'

const router = useRouter()
const toast = useToast()

const loading = ref(false)
const error = ref('')
const discountedDetails = ref([])
const copiedCode = ref('')
const promoCodes = ref([])
const voucherLoading = ref(false)
const voucherError = ref('')

// Ảnh dự phòng khi ảnh áo bị lỗi
const FALLBACK_IMAGE =
  'data:image/svg+xml;charset=UTF-8,' +
  encodeURIComponent(`
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120">
      <rect width="120" height="120" fill="#eef1f5"/>
      <path d="M45 32 L34 38 L38 51 L44 49 L44 88 L76 88 L76 49 L82 51 L86 38 L75 32 L66 36 A10 7 0 0 1 54 36 Z"
            fill="none" stroke="#a8372a" stroke-width="3" stroke-linejoin="round"/>
    </svg>
  `)

const onImageError = (event) => {
  if (event.target.dataset.fallbackApplied) return
  event.target.dataset.fallbackApplied = 'true'
  event.target.src = FALLBACK_IMAGE
}

const formatPrice = (price) => {
  return new Intl.NumberFormat('vi-VN', {
    style: 'currency',
    currency: 'VND'
  }).format(price || 0)
}

const voucherDescription = (voucher) => {
  const terms = [
    voucher.moTa || (voucher.phanTramGiamGia ? `Giảm ${voucher.phanTramGiamGia}%` : voucher.tenPhieuGiamGia),
    Number(voucher.hoaDonToiThieu) > 0 ? `Đơn từ ${formatPrice(voucher.hoaDonToiThieu)}` : '',
    voucher.soLuongDung != null ? `Còn ${Number(voucher.soLuongDung)} lượt` : '',
    voucher.ngayKetThuc ? `Hạn dùng ${new Date(voucher.ngayKetThuc).toLocaleDateString('vi-VN')}` : ''
  ].filter(Boolean)
  return terms.join(' · ') || 'Phiếu giảm giá đang có hiệu lực'
}

const isUsablePublicVoucher = (voucher) => {
  if (!voucher || !voucher.ma || voucher.trangThai === false || voucher.deleted) return false
  if (voucher.soLuongDung != null && Number(voucher.soLuongDung) <= 0) return false
  if (voucher.ngayKetThuc) {
    const end = String(voucher.ngayKetThuc)
    const today = new Date()
    const todayLocal = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
    if (end.length <= 10 ? end.slice(0, 10) < todayLocal : new Date(end).getTime() < Date.now()) return false
  }
  return true
}

const discountPercent = (original, discounted) => {
  const originalPrice = Number(original)
  const salePrice = Number(discounted)
  if (originalPrice <= 0 || salePrice <= 0 || salePrice >= originalPrice) return 0
  return Math.round(((originalPrice - salePrice) / originalPrice) * 100)
}

const hasValidDiscount = (detail) => {
  const originalPrice = Number(detail?.giaBan)
  const salePrice = Number(detail?.giaGiamGia)
  return detail?.hasDiscount === true && originalPrice > 0 && salePrice > 0 && salePrice < originalPrice
}

// Gom các sản phẩm đang giảm theo từng đợt giảm giá
const campaigns = computed(() => {
  const map = new Map()

  discountedDetails.value.forEach(detail => {
    const name = detail.tenDotGiamGia || 'Ưu đãi khác'
    const percent = discountPercent(detail.giaBan, detail.giaGiamGia)

    if (!map.has(name)) {
      map.set(name, { name, items: [], maxPercent: 0 })
    }

    const campaign = map.get(name)
    campaign.items.push(detail)
    if (percent > campaign.maxPercent) campaign.maxPercent = percent
  })

  return Array.from(map.values()).sort((a, b) => b.maxPercent - a.maxPercent)
})

// Mỗi sản phẩm chỉ hiện một lần, lấy biến thể giảm sâu nhất
const bestDeals = computed(() => {
  const map = new Map()

  discountedDetails.value.forEach(detail => {
    const productId = detail.idSanPham
    if (!productId) return

    const percent = discountPercent(detail.giaBan, detail.giaGiamGia)
    const existing = map.get(productId)

    if (!existing || percent > existing.percent) {
      map.set(productId, {
        productId,
        name: detail.tenSanPham,
        image: imageUrl(detail.urlAnhSanPham) || FALLBACK_IMAGE,
        originalPrice: Number(detail.giaBan),
        salePrice: Number(detail.giaGiamGia),
        campaign: detail.tenDotGiamGia,
        percent
      })
    }
  })

  return Array.from(map.values()).sort((a, b) => b.percent - a.percent)
})

const topPercent = computed(() => {
  return bestDeals.value.reduce((max, deal) => Math.max(max, deal.percent), 0)
})

const loadDiscounts = async () => {
  try {
    loading.value = true
    error.value = ''

    const details = await productAPI.getAllProductDetailsWithDiscount()

    discountedDetails.value = (details || []).filter(hasValidDiscount)
  } catch (err) {
    console.error('Error loading discounts:', err)
    error.value = 'Không tải được danh sách khuyến mãi. Bấm Tải lại để thử lại.'
    discountedDetails.value = []
  } finally {
    loading.value = false
  }
}

const loadPublicVouchers = async () => {
  try {
    voucherLoading.value = true
    voucherError.value = ''
    const vouchers = await productAPI.getActivePublicVouchers()
    promoCodes.value = (vouchers || []).filter(isUsablePublicVoucher)
  } catch (err) {
    console.error('Error loading public vouchers:', err)
    voucherError.value = 'Không tải được mã giảm giá. Bấm Tải lại để thử lại.'
    promoCodes.value = []
  } finally {
    voucherLoading.value = false
  }
}

const reloadPromotions = () => Promise.all([loadDiscounts(), loadPublicVouchers()])

const copyCode = async (code) => {
  try {
    await navigator.clipboard.writeText(code)
    copiedCode.value = code
    toast.success(`Đã sao chép mã ${code}`)
    setTimeout(() => {
      if (copiedCode.value === code) copiedCode.value = ''
    }, 2000)
  } catch (err) {
    toast.error('Trình duyệt không cho sao chép. Bạn chép tay mã này nhé.')
  }
}

const goToProduct = (productId) => {
  router.push(`/product/${productId}`)
}

const goToProducts = () => {
  router.push('/products')
}

onMounted(reloadPromotions)
</script>

<template>
  <div class="st-page fg-discounts">
    <!-- Hero -->
    <header class="st-hero">
      <div class="st-container">
        <div class="st-eyebrow">
          <span class="st-eyebrow__bar"></span>
          <span>Ưu đãi đang chạy</span>
        </div>

        <div class="st-hero__grid">
          <div>
            <h1 class="st-display">Ưu đãi <em>đang chạy</em></h1>
            <p class="st-lead">
              Khám phá các sản phẩm ưu đãi và mã giảm giá công khai đang có hiệu lực tại STRIKER.
            </p>
          </div>

          <div v-if="topPercent > 0" class="st-hero__badge">
            <span class="st-hero__num">{{ topPercent }}%</span>
            <span class="st-hero__label">Giảm sâu nhất</span>
          </div>
        </div>
      </div>
    </header>

    <div class="st-container st-body">
      <!-- Lỗi -->
      <div v-if="error" class="st-alert" role="alert">
        <span>{{ error }}</span>
        <button @click="loadDiscounts" class="st-btn">Tải lại</button>
      </div>

      <!-- Đang tải -->
      <div v-if="loading" class="st-loading">
        <span class="st-spinner" aria-hidden="true"></span>
        <p>Đang tải khuyến mãi...</p>
      </div>

      <template v-else>
        <!-- Các đợt giảm giá -->
        <section v-if="campaigns.length > 0" class="st-section">
          <h2 class="st-section__title">Đợt giảm giá</h2>
          <div class="st-campaigns">
            <article v-for="campaign in campaigns" :key="campaign.name" class="st-campaign">
              <span class="st-campaign__percent">-{{ campaign.maxPercent }}%</span>
              <h3 class="st-campaign__name">{{ campaign.name }}</h3>
              <p class="st-campaign__count">{{ campaign.items.length }} phiên bản áo đang giảm</p>
              <button @click="goToProducts" class="st-btn st-btn--primary">Xem sản phẩm</button>
            </article>
          </div>
        </section>

        <!-- Áo đang giảm -->
        <section class="st-section">
          <h2 class="st-section__title">Áo đang giảm giá</h2>

          <div v-if="!error && bestDeals.length === 0" class="st-empty">
            <p class="st-empty__title">Hiện chưa có sản phẩm giảm giá</p>
            <p class="st-empty__hint">
              Ưu đãi sản phẩm sẽ xuất hiện tại đây khi có chương trình đang hiệu lực. Bạn vẫn có thể xem các mã giảm giá công khai bên dưới.
            </p>
            <button @click="goToProducts" class="st-btn st-btn--primary">Xem áo thể thao</button>
          </div>

          <div v-else-if="bestDeals.length > 0" class="st-deals">
            <article v-for="deal in bestDeals" :key="deal.productId" class="st-deal" @click="goToProduct(deal.productId)">
              <div class="st-deal__media">
                <img :src="deal.image" :alt="deal.name" @error="onImageError" />
                <span class="st-deal__tag">-{{ deal.percent }}%</span>
              </div>
              <div class="st-deal__body">
                <p v-if="deal.campaign" class="st-deal__campaign">{{ deal.campaign }}</p>
                <h3 class="st-deal__name">{{ deal.name }}</h3>
                <div class="st-deal__price">
                  <span class="st-deal__now">{{ formatPrice(deal.salePrice) }}</span>
                  <span class="st-deal__was">{{ formatPrice(deal.originalPrice) }}</span>
                </div>
              </div>
            </article>
          </div>
        </section>

        <!-- Mã giảm giá -->
        <section class="st-section">
          <h2 class="st-section__title">Mã giảm giá</h2>
          <div v-if="voucherError" class="st-alert" role="alert">
            <span>{{ voucherError }}</span>
            <button @click="loadPublicVouchers" class="st-btn">Tải lại</button>
          </div>
          <div v-else-if="voucherLoading" class="st-loading st-loading--compact">
            <span class="st-spinner" aria-hidden="true"></span>
            <p>Đang tải mã giảm giá...</p>
          </div>
          <div v-else-if="promoCodes.length === 0" class="st-empty st-empty--compact">
            <p class="st-empty__title">Hiện chưa có mã giảm giá công khai</p>
            <p class="st-empty__hint">Mã riêng dành cho tài khoản sẽ được hiển thị trong giỏ hàng khi đủ điều kiện.</p>
          </div>
          <div v-else class="st-codes">
            <div v-for="promo in promoCodes" :key="promo.id || promo.ma" class="st-code">
              <div class="st-code__info">
                <p class="st-code__value">{{ promo.ma }}</p>
                <p class="st-code__desc">{{ voucherDescription(promo) }}</p>
              </div>
              <button @click="copyCode(promo.ma)" class="st-btn st-btn--primary">
                {{ copiedCode === promo.ma ? 'Đã chép' : 'Sao chép' }}
              </button>
            </div>
          </div>
        </section>
      </template>
    </div>
  </div>
</template>

<style scoped>
/* Font Nunito đã được tải chung ở index.html, không cần @import font riêng ở đây nữa. */

.st-page {
  --ink: #1c1917;
  --strike: #a8372a;
  --cobalt: #a8372a;
  --chalk: #ffffff;
  --mist: #f5f5f4;
  --line: #e7e5e4;
  --steel: #78716c;
  --slate: #57534e;
  min-height: 100vh;
  background: var(--mist);
}

.st-container {
  width: 100%;
  max-width: 1240px;
  margin: 0 auto;
  padding: 0 1.25rem;
}

/* ===== Hero ===== */
.st-hero {
  background: var(--strike);
  color: var(--chalk);
  padding: 3rem 0 3.25rem;
  border-bottom: 5px solid var(--ink);
}

.st-eyebrow {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 1rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.85rem;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: var(--ink);
}

.st-eyebrow__bar {
  width: 2.5rem;
  height: 3px;
  background: var(--ink);
}

.st-hero__grid {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: 2rem;
}

.st-display {
  font-family: 'Playfair Display', Georgia, serif;
  font-weight: 600;
  font-size: clamp(2.75rem, 7vw, 5rem);
  line-height: 1.05;
  text-transform: uppercase;
  color: var(--chalk);
  margin: 0 0 0.7rem;
}

.st-lead {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 1.05rem;
  line-height: 1.55;
  color: rgba(255, 255, 255, 0.88);
  max-width: 34rem;
  margin: 0;
}

.st-hero__badge {
  text-align: center;
  background: var(--ink);
  padding: 1.1rem 1.75rem;
}

.st-hero__num {
  display: block;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: clamp(2.5rem, 6vw, 3.75rem);
  line-height: 1;
  color: var(--chalk);
}

.st-hero__label {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.78rem;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: var(--strike);
}

/* ===== Body ===== */
.st-body { padding: 3rem 1.25rem 4rem; }

.st-alert {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  background: #f8efec;
  border-left: 4px solid var(--strike);
  padding: 0.9rem 1.1rem;
  margin-bottom: 1.5rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.92rem;
  color: #9a2410;
}

.st-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1rem;
  padding: 5rem 1rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  color: var(--slate);
}

.st-spinner {
  width: 2.5rem;
  height: 2.5rem;
  border: 3px solid var(--line);
  border-top-color: var(--strike);
  border-radius: 50%;
  animation: st-spin 0.8s linear infinite;
}

@keyframes st-spin { to { transform: rotate(360deg); } }

.st-loading p { margin: 0; }
.st-loading--compact { padding: 2rem 1rem; }

/* ===== Section ===== */
.st-section { margin-bottom: 3rem; }

.st-section__title {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.6rem;
  letter-spacing: 0.05em;
  text-transform: uppercase;
  color: var(--ink);
  margin: 0 0 1.25rem;
  padding-bottom: 0.7rem;
  border-bottom: 2px solid var(--ink);
}

/* ===== Đợt giảm giá ===== */
.st-campaigns {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(16rem, 1fr));
  gap: 1rem;
}

.st-campaign {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 0.5rem;
  background: var(--mist);
  border: 1px solid var(--line);
  border-top: 4px solid var(--strike);
  padding: 1.4rem 1.25rem;
}

.st-campaign__percent {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 2.75rem;
  line-height: 1;
  color: var(--strike);
}

.st-campaign__name {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.25rem;
  letter-spacing: 0.03em;
  text-transform: uppercase;
  color: var(--ink);
  margin: 0;
}

.st-campaign__count {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.88rem;
  color: var(--slate);
  margin: 0 0 0.5rem;
}

/* ===== Áo đang giảm ===== */
.st-deals {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(14rem, 1fr));
  gap: 1.25rem;
}

.st-deal {
  background: var(--chalk);
  border: 1px solid var(--line);
  cursor: pointer;
  transition: border-color 0.2s ease, transform 0.2s ease;
}

.st-deal:hover {
  border-color: var(--ink);
  transform: translateY(-3px);
}

.st-deal__media {
  position: relative;
  aspect-ratio: 1;
  overflow: hidden;
  background: var(--mist);
}

.st-deal__media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.35s ease;
}

.st-deal:hover .st-deal__media img { transform: scale(1.06); }

.st-deal__tag {
  position: absolute;
  top: 0;
  left: 0;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1rem;
  letter-spacing: 0.04em;
  color: var(--chalk);
  background: var(--strike);
  padding: 0.3rem 0.65rem;
}

.st-deal__body { padding: 0.9rem 1rem 1.1rem; }

.st-deal__campaign {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.75rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--strike);
  margin: 0 0 0.3rem;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.st-deal__name {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 600;
  font-size: 0.98rem;
  line-height: 1.35;
  color: var(--ink);
  margin: 0 0 0.6rem;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.st-deal__price {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.st-deal__now {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.3rem;
  color: var(--strike);
}

.st-deal__was {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.85rem;
  color: var(--steel);
  text-decoration: line-through;
}

/* ===== Mã giảm giá ===== */
.st-codes {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(19rem, 1fr));
  gap: 1rem;
}

.st-code {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  background: var(--chalk);
  border: 2px dashed var(--line);
  border-left: 4px solid var(--ink);
  padding: 1.1rem 1.25rem;
}

.st-code__value {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.35rem;
  letter-spacing: 0.1em;
  color: var(--ink);
  margin: 0 0 0.2rem;
}

.st-code__desc {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.85rem;
  color: var(--slate);
  margin: 0;
}

/* ===== Trạng thái rỗng ===== */
.st-empty {
  text-align: center;
  border: 1px dashed var(--line);
  padding: 3.5rem 1.5rem;
}

.st-empty--compact { padding: 2rem 1.5rem; }

.st-empty__title {
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: 1.6rem;
  text-transform: uppercase;
  color: var(--ink);
  margin: 0 0 0.4rem;
}

.st-empty__hint {
  font-family: 'Be Vietnam Pro', sans-serif;
  color: var(--slate);
  max-width: 30rem;
  margin: 0 auto 1.5rem;
}

/* ===== Nút ===== */
.st-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.92rem;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 0.6rem 1.25rem;
  cursor: pointer;
  background: var(--chalk);
  color: var(--ink);
  transition: all 0.2s ease;
  white-space: nowrap;
}

.st-btn:hover { border-color: var(--ink); }

.st-btn--primary {
  background: var(--ink);
  border-color: var(--ink);
  color: var(--chalk);
}

.st-btn--primary:hover {
  background: var(--strike);
  border-color: var(--strike);
}

/* ===== Focus bàn phím ===== */
.st-btn:focus-visible,
.st-deal:focus-visible {
  outline: 3px solid var(--cobalt);
  outline-offset: 2px;
}

/* ===== Responsive ===== */
@media (max-width: 640px) {
  .st-hero__grid { flex-direction: column; align-items: flex-start; }
  .st-code { flex-direction: column; align-items: flex-start; }
  .st-deals { grid-template-columns: repeat(auto-fill, minmax(12rem, 1fr)); }
}

/* ===== Giảm chuyển động ===== */
@media (prefers-reduced-motion: reduce) {
  .st-deal,
  .st-deal__media img,
  .st-btn { transition: none; }
  .st-deal:hover { transform: none; }
  .st-deal:hover .st-deal__media img { transform: none; }
  .st-spinner { animation: none; }
}

/* Figma visual direction: warm paper, restrained red accents, editorial headings. */
.fg-discounts.st-page { color: var(--fg-ink); background: var(--fg-paper); }
.fg-discounts .st-container { max-width: 1280px; }
.fg-discounts .st-hero { padding: clamp(30px, 5vw, 58px) 0 24px; color: var(--fg-ink); background: var(--fg-paper); border: 0; }
.fg-discounts .st-eyebrow { color: var(--fg-red); font-size: 11px; letter-spacing: .2em; }
.fg-discounts .st-eyebrow__bar { height: 2px; background: var(--fg-red); }
.fg-discounts .st-display { margin-bottom: 10px; color: var(--fg-ink); font: 500 clamp(36px, 5vw, 58px)/1.08 var(--fg-serif); letter-spacing: -.035em; text-transform: none; }
.fg-discounts .st-display em { color: var(--fg-red); font-weight: 500; }
.fg-discounts .st-lead { max-width: 620px; color: var(--fg-muted); font-size: 14px; line-height: 1.7; }
.fg-discounts .st-hero__badge { padding: 16px 22px; border: 1px solid var(--fg-line); border-radius: 6px; background: #fff; }
.fg-discounts .st-hero__num { color: var(--fg-red); font: 500 42px/1 var(--fg-serif); }
.fg-discounts .st-hero__label { color: var(--fg-muted); font-size: 9px; letter-spacing: .12em; }
.fg-discounts .st-body { padding: 12px 20px 64px; }
.fg-discounts .st-section { margin-bottom: clamp(28px, 4vw, 48px); }
.fg-discounts .st-section__title { margin-bottom: 14px; padding: 0; border: 0; color: var(--fg-ink); font: 500 24px/1.3 var(--fg-serif); letter-spacing: 0; text-transform: none; }
.fg-discounts .st-campaign { gap: 8px; min-height: 178px; padding: 20px; border: 1px solid var(--fg-line); border-top: 2px solid var(--fg-red); border-radius: 6px; background: #fff; }
.fg-discounts .st-campaign__percent { color: var(--fg-red); font: 500 38px/1 var(--fg-serif); }
.fg-discounts .st-campaign__name { color: var(--fg-ink); font: 500 17px/1.35 var(--fg-serif); letter-spacing: 0; text-transform: none; }
.fg-discounts .st-campaign__count { color: var(--fg-muted); font-size: 12px; }
.fg-discounts .st-deals { grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 14px; }
.fg-discounts .st-deal { overflow: hidden; border: 1px solid var(--fg-line); border-radius: 6px; background: #fff; }
.fg-discounts .st-deal:hover { border-color: #c7b6af; }
.fg-discounts .st-deal__media { aspect-ratio: 4 / 4.5; background: #efedea; }
.fg-discounts .st-deal__tag { top: 10px; left: 10px; border-radius: 3px; font-size: 11px; letter-spacing: .04em; }
.fg-discounts .st-deal__body { padding: 13px; }
.fg-discounts .st-deal__campaign { font-size: 9px; letter-spacing: .12em; }
.fg-discounts .st-deal__name { font-size: 13px; font-weight: 500; }
.fg-discounts .st-deal__now { color: var(--fg-red); font-size: 15px; }
.fg-discounts .st-deal__was { color: var(--fg-muted); font-size: 11px; }
.fg-discounts .st-codes { grid-template-columns: repeat(auto-fit, minmax(min(100%, 320px), 1fr)); gap: 12px; }
.fg-discounts .st-code { align-items: center; padding: 15px; border: 1px solid var(--fg-line); border-left: 3px solid var(--fg-red); border-radius: 6px; background: #fff; }
.fg-discounts .st-code__value { color: var(--fg-red); font-size: 16px; letter-spacing: .07em; }
.fg-discounts .st-code__desc { color: var(--fg-muted); font-size: 11px; line-height: 1.6; }
.fg-discounts .st-empty { padding: clamp(24px, 4vw, 40px) 18px; border: 1px solid var(--fg-line); border-radius: 7px; background: #fff; }
.fg-discounts .st-empty__title { color: var(--fg-ink); font: 500 20px/1.35 var(--fg-serif); text-transform: none; }
.fg-discounts .st-empty__hint { max-width: 520px; color: var(--fg-muted); font-size: 12px; line-height: 1.7; }
.fg-discounts .st-btn { min-height: 40px; padding: 9px 15px; border: 1px solid var(--fg-line); border-radius: 4px; color: var(--fg-ink); background: #fff; font-size: 11px; font-weight: 600; letter-spacing: 0; text-transform: none; }
.fg-discounts .st-btn:hover { border-color: var(--fg-red); color: var(--fg-red); }
.fg-discounts .st-btn--primary, .fg-discounts .st-btn--primary:hover { border-color: var(--fg-ink); color: #fff; background: var(--fg-ink); }
.fg-discounts .st-alert { border: 1px solid #f0c8c1; border-left: 3px solid var(--fg-red); border-radius: 5px; color: #873328; background: #fff8f6; }

@media (max-width: 640px) {
  .fg-discounts .st-hero { padding: 24px 0 16px; }
  .fg-discounts .st-body { padding: 8px 16px 42px; }
  .fg-discounts .st-hero__grid { gap: 16px; }
  .fg-discounts .st-section__title { font-size: 21px; }
  .fg-discounts .st-deals { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 9px; }
  .fg-discounts .st-deal__body { padding: 10px; }
  .fg-discounts .st-deal__name { font-size: 11px; }
  .fg-discounts .st-deal__now { font-size: 13px; }
  .fg-discounts .st-code { align-items: flex-start; flex-direction: column; }
}
</style>
