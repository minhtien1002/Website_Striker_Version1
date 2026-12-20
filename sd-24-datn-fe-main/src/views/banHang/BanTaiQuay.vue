<template>
  <div class="ui-page pos">
    <div class="ui-header pos-page-heading">
      <div>
        <span class="pos-eyebrow">BÁN HÀNG</span>
        <h1 class="ui-title">Bán tại <em>quầy</em></h1>
        <p class="ui-sub">Nhân viên: {{ nhanVienLabel }} · Hóa đơn chờ không giới hạn, tự động xóa lúc 0h hằng ngày.</p>
      </div>
      <button class="ui-btn primary" :disabled="busy" @click="createInvoice">
        <iconify-icon icon="solar:add-square-linear"></iconify-icon> Tạo hóa đơn chờ
      </button>
    </div>

    <!-- Hóa đơn chờ -->
    <div class="tabs">
      <div v-for="inv in invoices" :key="inv.id" class="tab" :class="{ active: inv.id === activeId }" @click="selectInvoice(inv.id)">
        <span>{{ inv.ma }}</span>
        <span class="ui-hint">{{ inv.tenKhachHang || 'Khách lẻ' }}</span>
        <button class="close" title="Hủy hóa đơn chờ" @click.stop="removeInvoice(inv)">×</button>
      </div>
      <span v-if="!invoices.length" class="ui-hint" style="padding:10px">Chưa có hóa đơn chờ. Bấm "Tạo hóa đơn chờ" để bắt đầu bán.</span>
    </div>

    <div v-if="activeInvoice" class="pos-grid">
      <section class="pos-catalog-column">
        <div class="ui-panel pos-products-panel">
          <div class="pos-panel-heading">
            <div><span class="pos-eyebrow">DANH MỤC</span><h3 class="ui-panel-title">Chọn sản phẩm</h3></div>
            <span class="pos-result-count">{{ filteredProducts.length }} sản phẩm</span>
          </div>
          <label class="pos-search">
            <iconify-icon icon="solar:magnifer-linear"></iconify-icon>
            <input v-model="productKeyword" class="ui-input" placeholder="Quét mã vạch hoặc tìm tên / mã sản phẩm" @keyup.enter="onProductEnter" />
          </label>
          <div v-if="categoryOptions.length" class="pos-category-filters" aria-label="Lọc theo danh mục">
            <button class="pos-category-chip" :class="{ active: selectedCategory === '' }" :aria-pressed="selectedCategory === ''" @click="selectCategory('')">Tất cả</button>
            <button v-for="category in categoryOptions" :key="category" class="pos-category-chip" :class="{ active: selectedCategory === category }" :aria-pressed="selectedCategory === category" @click="selectCategory(category)">{{ category }}</button>
          </div>
          <div v-if="loadingProducts" class="pos-product-grid"><div class="pos-catalog-empty">Đang tải danh sách sản phẩm…</div></div>
          <div v-else-if="!products.length" class="pos-catalog-empty">Không tìm thấy sản phẩm còn hàng phù hợp.</div>
          <div v-else-if="!filteredProducts.length" class="pos-catalog-empty">Không có sản phẩm trong danh mục này.</div>
          <div v-else class="pos-product-grid">
            <article v-for="p in visibleProducts" :key="p.idSanPham" class="pos-product-card">
              <div class="pos-product-main">
                <div class="pos-product-image-wrap">
                  <img :src="imageUrl(productImage(p)) || '/placeholder-product.svg'" class="pos-product-image" :alt="p.tenSanPham" @error="onProductImageError" />
                </div>
                <div class="pos-product-body">
                  <h4>{{ p.tenSanPham }}</h4>
                  <strong class="pos-product-price" :class="{ discounted: productPriceSummary(p).discountedAtStartingPrice }">{{ productPriceSummary(p).label }}</strong>
                  <span class="pos-product-code">{{ p.maSanPham || '—' }}</span>
                </div>
              </div>
              <div class="pos-option-group pos-color-group">
                <span class="pos-option-label">Màu</span>
                <div class="pos-color-options">
                  <button
                    v-for="color in productColors(p)"
                    :key="color.key"
                    type="button"
                    class="pos-color-button"
                    :class="{ active: selectedColorKey(p) === color.key }"
                    :disabled="!color.available"
                    :aria-label="`Màu ${color.name}${color.available ? '' : ' — hết hàng'}`"
                    :aria-pressed="selectedColorKey(p) === color.key"
                    :title="`${color.name}${color.available ? '' : ' — hết hàng'}`"
                    @click="selectProductColor(p, color)"
                  >
                    <span class="pos-color-swatch" :style="{ backgroundColor: colorSwatch(color.hex, color.name) }"></span>
                  </button>
                  <span class="pos-selected-color">{{ selectedColorName(p) }}</span>
                </div>
              </div>
              <div class="pos-option-group pos-size-group">
                <span class="pos-option-label">Size</span>
                <div class="pos-size-options">
                  <button
                    v-for="variant in selectedColorVariants(p)"
                    :key="variant.id"
                    type="button"
                    class="pos-size-button"
                    :class="{ selected: selectedSizeByProduct[p.idSanPham] === variant.id }"
                    :disabled="Number(variant.soLuongTonKho) <= 0 || busy"
                    :title="sizePriceHint(variant)"
                    :aria-label="`${variant.tenKichCo}, ${Number(variant.soLuongTonKho) > 0 ? `còn ${variant.soLuongTonKho}` : 'hết hàng'}, giá ${formatMoney(priceOf(variant))}${isVariantDiscounted(variant) ? ', đã áp dụng đợt giảm giá' : ''}`"
                    @click="addVariant(p, variant)"
                  >{{ variant.tenKichCo || '—' }}</button>
                  <span v-if="!selectedColorVariants(p).length" class="pos-no-size">Không có size đang bán</span>
                </div>
              </div>
              <div class="pos-product-meta">
                <span>{{ availableSizeCount(p) }} size còn hàng</span>
                <span v-if="productPriceSummary(p).discountedSizeCount" class="pos-discount-note" :title="productPriceSummary(p).campaignNames.join(' · ')">
                  <iconify-icon icon="solar:tag-price-linear"></iconify-icon>
                  {{ productPriceSummary(p).discountedSizeCount }} size có giá ưu đãi
                </span>
              </div>
            </article>
          </div>
          <div class="ui-pager pos-pager" v-if="productPages > 1">
            <span>Trang {{ productPage + 1 }} / {{ productPages }} · {{ filteredProducts.length }} sản phẩm</span>
            <div class="pages">
              <button class="ui-btn sm" :disabled="productPage === 0" @click="productPage--">Trước</button>
              <button class="ui-btn sm" :disabled="productPage + 1 >= productPages" @click="productPage++">Sau</button>
            </div>
          </div>
        </div>
      </section>

      <aside class="pos-checkout-column">
        <div class="ui-panel pos-cart-panel">
          <div class="pos-panel-heading">
            <div><span class="pos-eyebrow">{{ activeInvoice.ma }}</span><h3 class="ui-panel-title">Giỏ hàng</h3></div>
            <span class="pos-cart-count">{{ totalQty }} món</span>
          </div>
          <div v-if="!cart.items.length" class="pos-cart-empty"><iconify-icon icon="solar:bag-4-linear"></iconify-icon><span>Chọn màu và size để thêm vào hóa đơn</span></div>
          <div v-else class="pos-cart-list">
            <article v-for="it in cart.items" :key="it.id" class="pos-cart-item">
              <div class="pos-cart-item-heading">
                <div class="pos-cart-item-info"><strong>{{ it.tenSanPham }}</strong><span>{{ it.maSanPham }} · {{ it.tenMauSac }} / {{ it.tenKichCo }}</span></div>
                <button class="ui-btn icon pos-remove-item" title="Xóa khỏi giỏ" :disabled="busy" @click="removeItem(it)"><iconify-icon icon="solar:trash-bin-minimalistic-linear"></iconify-icon></button>
              </div>
              <div class="pos-cart-item-footer">
                <div class="pos-quantity-control">
                  <button class="ui-btn sm" :disabled="it.soLuong <= 1 || busy" @click="changeQty(it, it.soLuong - 1)">−</button>
                  <input :value="it.soLuong" type="number" min="1" :max="it.soLuongTonKho" class="ui-input" :aria-label="`Số lượng ${it.tenSanPham}`" @change="changeQty(it, Number($event.target.value), $event)" />
                  <button class="ui-btn sm" :disabled="it.soLuong >= it.soLuongTonKho || busy" @click="changeQty(it, it.soLuong + 1)">+</button>
                </div>
                <strong>{{ formatMoney(it.thanhTien) }}</strong>
              </div>
              <span class="ui-hint">Đơn giá áp dụng: {{ formatMoney(it.gia) }} / sản phẩm · còn {{ it.soLuongTonKho }} trong kho</span>
            </article>
          </div>
        </div>

        <div class="ui-panel pos-customer-panel">
          <details class="pos-customer-lookup">
            <summary>{{ hasCustomer ? `Khách hàng: ${activeInvoice.tenKhachHang}` : 'Chọn khách hàng có sẵn' }}</summary>
            <div class="ui-field" style="position:relative">
              <input v-model="customerKeyword" class="ui-input" placeholder="Tìm theo tên / SĐT / mã" @focus="customerOpen = true" @input="searchCustomers" />
              <div v-if="customerOpen && customers.length" class="dropdown">
                <div v-for="c in customers" :key="c.id" class="dropdown-item" @mousedown.prevent="chooseCustomer(c)">
                  <strong>{{ c.ten }}</strong> · {{ c.soDienThoai || '—' }} <span class="ui-hint">{{ c.ma }}</span>
                </div>
              </div>
            </div>
            <button v-if="hasCustomer" class="ui-btn sm pos-clear-customer" @click="chooseCustomer(null)">Bỏ chọn khách hàng</button>
          </details>
          <div class="ui-field pos-phone-field">
            <input
              id="invoice-contact-phone"
              v-model="invoicePhone"
              class="ui-input"
              type="tel"
              inputmode="numeric"
              autocomplete="tel"
              maxlength="10"
              placeholder="SĐT khách hàng (bắt buộc)"
              aria-label="Số điện thoại liên hệ bắt buộc"
              :aria-invalid="!!invoicePhone.trim() && !!invoicePhoneError"
            />
            <span v-if="invoicePhone.trim() && invoicePhoneError" class="ui-error">{{ invoicePhoneError }}</span>
            <span v-else-if="!invoicePhone.trim() && cart.items.length" class="ui-hint pos-phone-hint">Nhập số điện thoại để hoàn tất hóa đơn.</span>
            <div v-if="invoicePhone.trim() && !invoicePhoneError && !invoicePhoneSaved" class="pos-phone-save">
              <button class="ui-btn sm" :disabled="busy" @click="saveInvoicePhone()">Lưu SĐT</button>
            </div>
          </div>
        </div>

        <div class="ui-panel pos-payment-panel">
          <h3 class="ui-panel-title">Thanh toán</h3>
          <div class="ui-field pos-payment-methods" aria-label="Phương thức thanh toán">
              <button v-for="m in METHODS" :key="m" class="ui-btn sm" :class="{ primary: method === m }" @click="method = m">{{ m }}</button>
          </div>
          <div v-if="method === 'Kết hợp'" class="ui-field pos-payment-extra">
            <label>Tiền chuyển khoản (đ) <span class="req">*</span></label>
            <CurrencyInput v-model="tienChuyenKhoan" class="ui-input" placeholder="Ví dụ: 250.000" aria-label="Tiền chuyển khoản, đơn vị đồng" />
          </div>
          <div class="pos-cash-row">
            <div v-if="method !== 'Chuyển khoản'" class="ui-field">
              <label>Tiền khách đưa (đ)</label>
              <CurrencyInput v-model="tienKhachDua" class="ui-input" aria-label="Tiền khách đưa, đơn vị đồng" placeholder="Để trống nếu vừa đủ" />
            </div>
            <div class="pos-change-row"><span>Tiền thừa</span><strong>{{ tienThua > 0 ? formatMoney(tienThua) : '—' }}</strong></div>
          </div>
          <div v-if="paymentError" class="ui-error pos-payment-error">{{ paymentError }}</div>
          <details class="pos-note-details">
            <summary>Thêm ghi chú hóa đơn</summary>
            <textarea v-model="ghiChu" class="ui-textarea" rows="2" maxlength="255" aria-label="Ghi chú hóa đơn"></textarea>
          </details>
          <div class="pos-total-row">
            <span>Khách cần trả</span><strong class="pos-total-amount">{{ formatMoney(total) }}</strong>
          </div>
          <button class="ui-btn primary pos-pay-button" :disabled="busy || !cart.items.length || !!paymentError || !!invoicePhoneError" @click="pay">
            Thanh toán &amp; in bill
          </button>
        </div>
      </aside>
    </div>

  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useToast } from 'vue-toastification'
import authService from '@/services/authService.js'
import cartAPI from '@/services/api/cartAPI.js'
import { downloadInvoicePDF } from '@/services/api/APIHoaDon/HoaDonAPI.js'
import { useConfirm } from '@/composables/useConfirm.js'
import { productService, errorMessage, formatMoney, imageUrl } from '@/services/api/productAPI.js'
import CurrencyInput from '@/components/CurrencyInput.vue'

const METHODS = ['Tiền mặt', 'Chuyển khoản', 'Kết hợp']
const toast = useToast()
const { confirm } = useConfirm()
const user = authService.getUser()
const nhanVienId = authService.getNhanVienId()
const nhanVienLabel = user?.tenNhanVien ? `${user.tenNhanVien} (${user.maNhanVien})` : (user?.username || '—')

const busy = ref(false)
const invoices = ref([])
const activeId = ref(null)
const activeInvoice = computed(() => invoices.value.find((i) => i.id === activeId.value) || null)
const invoicePhone = ref('')
const invoicePhoneError = computed(() => {
  if (!activeInvoice.value) return ''
  if (!invoicePhone.value.trim()) return 'Vui lòng nhập số điện thoại liên hệ'
  return /^0\d{9}$/.test(invoicePhone.value.trim())
    ? ''
    : 'Số điện thoại phải gồm đúng 10 chữ số và bắt đầu bằng số 0'
})
const invoicePhoneSaved = computed(() =>
  !!activeInvoice.value && !invoicePhoneError.value
    && invoicePhone.value.trim() === String(activeInvoice.value.soDienThoaiKhachHang || '').trim()
)
watch(activeInvoice, (invoice) => {
  invoicePhone.value = invoice?.soDienThoaiKhachHang || ''
}, { immediate: true })
const cart = reactive({ items: [], tongTien: 0 })
const onProductImageError = (event) => {
  if (event.target.getAttribute('src') !== '/placeholder-product.svg') {
    event.target.src = '/placeholder-product.svg'
  }
}

// ---------- Hóa đơn chờ ----------
const loadInvoices = async () => {
  const { data } = await productService.getPendingInvoices()
  invoices.value = data.sort((a, b) => a.id - b.id)
  if (!invoices.value.find((i) => i.id === activeId.value)) activeId.value = invoices.value[0]?.id || null
}

const createInvoice = async () => {
  busy.value = true
  try {
    const { data } = await productService.createPendingInvoice(nhanVienId)
    await loadInvoices()
    activeId.value = data.id
    toast.success(`Đã tạo hóa đơn ${data.ma}`)
  } catch (e) { toast.error(errorMessage(e)) } finally { busy.value = false }
}

const removeInvoice = async (inv) => {
  const ok = await confirm({ title: `Hủy hóa đơn chờ ${inv.ma}?`, message: 'Giỏ hàng sẽ bị xóa và số lượng đã giữ được trả lại kho.', confirmText: 'Hủy hóa đơn', tone: 'danger' })
  if (!ok) return
  try {
    await productService.deletePendingInvoice(inv.id)
    toast.success(`Đã hủy hóa đơn chờ ${inv.ma}`)
    await loadInvoices()
    await loadProducts()
  } catch (e) { toast.error(errorMessage(e)) }
}

const selectInvoice = (id) => { activeId.value = id }

// ---------- Giỏ hàng ----------
const loadCart = async () => {
  if (!activeId.value) { cart.items = []; cart.tongTien = 0; return }
  try {
    const data = await cartAPI.getCartByInvoiceId(activeId.value)
    cart.items = data.items || []
    cart.tongTien = Number(data.tongTien || 0)
  } catch (e) { toast.error(errorMessage(e, 'Không tải được giỏ hàng')) }
}
const totalQty = computed(() => cart.items.reduce((s, i) => s + i.soLuong, 0))
const selectedColorByProduct = reactive({})
const selectedSizeByProduct = reactive({})

const addVariant = async (product, variant) => {
  if (busy.value || !activeId.value || Number(variant.soLuongTonKho) <= 0) return
  selectedSizeByProduct[product.idSanPham] = variant.id
  busy.value = true
  try {
    const item = await cartAPI.addProductToCart(activeId.value, { idChiTietSanPham: variant.id, soLuong: 1 })
    syncCartItem(item)
  } catch (e) {
    toast.error(errorMessage(e))
    await loadProducts({ showLoading: false })
  } finally { busy.value = false }
}

const changeQty = async (it, qty, event) => {
  if (!Number.isInteger(qty) || qty < 1) { toast.error('Số lượng phải là số nguyên ≥ 1'); if (event) event.target.value = it.soLuong; return }
  if (qty > it.soLuongTonKho) { toast.error(`Chỉ còn ${it.soLuongTonKho} sản phẩm trong kho`); if (event) event.target.value = it.soLuong; return }
  busy.value = true
  try { syncCartItem(await cartAPI.updateCartItem(activeId.value, it.id, qty)) }
  catch (e) { toast.error(errorMessage(e)); if (event) event.target.value = it.soLuong }
  finally { busy.value = false }
}

const removeItem = async (it) => {
  if (busy.value) return
  busy.value = true
  try {
    await cartAPI.removeCartItem(activeId.value, it.id)
    cart.items = cart.items.filter((item) => Number(item.id) !== Number(it.id))
    cart.tongTien = cart.items.reduce((sum, item) => sum + cartLineTotal(item), 0)
    setListedVariantStock(it.idChiTietSanPham, Number(it.soLuongTonKho || 0))
    clearSelectedSizeForVariant(it.idChiTietSanPham)
  } catch (e) { toast.error(errorMessage(e)) }
  finally { busy.value = false }
}

// ---------- Sản phẩm ----------
const products = ref([])
const loadingProducts = ref(false)
const productKeyword = ref('')
const productPage = ref(0)
const pageSize = 12
const selectedCategory = ref('')
const categoryOptions = computed(() => [...new Set(products.value.map((product) => product.tenDanhMuc).filter(Boolean))].sort((a, b) => a.localeCompare(b, 'vi')))
const filteredProducts = computed(() => selectedCategory.value
  ? products.value.filter((product) => product.tenDanhMuc === selectedCategory.value)
  : products.value)
const productPages = computed(() => Math.max(1, Math.ceil(filteredProducts.value.length / pageSize)))
const visibleProducts = computed(() => filteredProducts.value.slice(productPage.value * pageSize, (productPage.value + 1) * pageSize))
const selectCategory = (category) => { selectedCategory.value = category; productPage.value = 0 }
const cartLineTotal = (item) => Number(item.thanhTien ?? (Number(item.gia || 0) * Number(item.soLuong || 0)))
const setListedVariantStock = (variantId, stock) => {
  for (const product of products.value) {
    const variant = product.variants.find((entry) => Number(entry.id) === Number(variantId))
    if (variant) {
      variant.soLuongTonKho = Math.max(0, Number(stock) || 0)
      return
    }
  }
}
const clearSelectedSizeForVariant = (variantId) => {
  for (const productId of Object.keys(selectedSizeByProduct)) {
    if (Number(selectedSizeByProduct[productId]) === Number(variantId)) {
      selectedSizeByProduct[productId] = null
      return
    }
  }
}
const syncCartItem = (savedItem) => {
  if (!savedItem) return
  const index = cart.items.findIndex((item) =>
    Number(item.id) === Number(savedItem.id)
    || Number(item.idChiTietSanPham) === Number(savedItem.idChiTietSanPham)
  )
  if (index === -1) cart.items.push(savedItem)
  else cart.items[index] = savedItem
  cart.tongTien = cart.items.reduce((sum, item) => sum + cartLineTotal(item), 0)
  // CartItemResponse returns available stock plus this invoice's reserved quantity.
  setListedVariantStock(savedItem.idChiTietSanPham, Number(savedItem.soLuongTonKho || 0) - Number(savedItem.soLuong || 0))
}

const variantColorKey = (variant) => variant.idMauSac != null ? String(variant.idMauSac) : `name:${variant.tenMauSac || 'unknown'}`
const productColors = (product) => {
  const colors = new Map()
  for (const variant of product.variants || []) {
    const key = variantColorKey(variant)
    if (!colors.has(key)) colors.set(key, { key, id: variant.idMauSac, name: variant.tenMauSac || 'Chưa phân màu', hex: variant.maMauSacHex, variants: [] })
    colors.get(key).variants.push(variant)
  }
  return [...colors.values()].map((color) => ({
    ...color,
    available: color.variants.some((variant) => Number(variant.soLuongTonKho) > 0)
  }))
}
const selectedColorKey = (product) => {
  const colors = productColors(product)
  const selected = selectedColorByProduct[product.idSanPham]
  if (colors.some((color) => color.key === selected)) return selected
  return colors.find((color) => color.available)?.key || colors[0]?.key || ''
}
const selectedColorVariants = (product) => {
  const color = productColors(product).find((item) => item.key === selectedColorKey(product))
  return color?.variants || []
}
const selectedColorName = (product) => productColors(product).find((color) => color.key === selectedColorKey(product))?.name || '—'
const selectProductColor = (product, color) => {
  if (!color.available) return
  selectedColorByProduct[product.idSanPham] = color.key
  selectedSizeByProduct[product.idSanPham] = null
}
const colorSwatch = (hex, name) => {
  const value = String(hex || '').trim()
  if (/^#(?:[0-9a-f]{3}|[0-9a-f]{6})$/i.test(value)) return value
  const normalized = String(name || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('vi-VN')
  if (normalized.includes('trang')) return '#ffffff'
  if (normalized.includes('den')) return '#1c1917'
  if (normalized.includes('do')) return '#b23a2b'
  if (normalized.includes('navy')) return '#263b5a'
  if (normalized.includes('xanh ngoc')) return '#43a79c'
  if (normalized.includes('xanh la')) return '#6f8c49'
  if (normalized.includes('xanh')) return '#315fc0'
  if (normalized.includes('vang')) return '#d0ad34'
  if (normalized.includes('cam')) return '#dd7936'
  if (normalized.includes('xam')) return '#85888d'
  if (normalized.includes('tim')) return '#8660a5'
  if (normalized.includes('hong')) return '#d58d9d'
  return '#b9b2aa'
}
const productImage = (product) => {
  const variants = selectedColorVariants(product)
  return variants.find((variant) => Number(variant.soLuongTonKho) > 0 && variant.urlAnhSanPham)?.urlAnhSanPham
    || variants.find((variant) => variant.urlAnhSanPham)?.urlAnhSanPham
    || product.urlAnhSanPham
}
const priceOf = (variant) => Number(variant.hasDiscount && variant.giaGiamGia != null ? variant.giaGiamGia : variant.giaBan || 0)
const isVariantDiscounted = (variant) => variant?.hasDiscount === true
  && Number.isFinite(Number(variant.giaGiamGia))
  && Number(variant.giaGiamGia) < Number(variant.giaBan)
const sizePriceHint = (variant) => {
  if (Number(variant.soLuongTonKho) <= 0) return `${variant.tenKichCo} · hết hàng · ${variant.ma}`
  const campaign = isVariantDiscounted(variant) && variant.tenDotGiamGia ? ` · ${variant.tenDotGiamGia}` : ''
  return `${variant.tenKichCo} · còn ${variant.soLuongTonKho} · ${variant.ma} · giá áp dụng ${formatMoney(priceOf(variant))}${isVariantDiscounted(variant) ? ` (đã giảm${campaign})` : ''}`
}
const productPriceSummary = (product) => {
  const available = selectedColorVariants(product).filter((variant) => Number(variant.soLuongTonKho) > 0)
  const priced = available
    .map((variant) => ({ variant, price: priceOf(variant), originalPrice: Number(variant.giaBan) }))
    .filter(({ price }) => Number.isFinite(price) && price > 0)
  if (!priced.length) return { label: '—', discountedAtStartingPrice: false, originalPrice: null, discountedSizeCount: 0, campaignNames: [] }

  const minEntry = priced.reduce((lowest, entry) => entry.price < lowest.price ? entry : lowest)
  const maxPrice = Math.max(...priced.map(({ price }) => price))
  const discounted = priced.filter(({ variant }) => isVariantDiscounted(variant))
  const allPricesEqual = priced.every(({ price }) => price === minEntry.price)
  const allOriginalPricesEqual = priced.every(({ originalPrice }) => originalPrice === priced[0].originalPrice)
  const canShowOneOriginalPrice = discounted.length === priced.length && allPricesEqual && allOriginalPricesEqual
  const campaignNames = [...new Set(discounted.map(({ variant }) => variant.tenDotGiamGia).filter(Boolean))]
  const discountedAtStartingPrice = isVariantDiscounted(minEntry.variant)
  const rangePrefix = minEntry.price === maxPrice ? '' : 'từ '

  return {
    label: `${discountedAtStartingPrice ? 'Sau giảm ' : ''}${rangePrefix}${formatMoney(minEntry.price)}`,
    discountedAtStartingPrice,
    originalPrice: canShowOneOriginalPrice ? priced[0].originalPrice : null,
    discountedSizeCount: discounted.length,
    campaignNames
  }
}
const availableSizeCount = (product) => selectedColorVariants(product).filter((variant) => Number(variant.soLuongTonKho) > 0).length

let productRequestId = 0
const loadProducts = async ({ showLoading = true } = {}) => {
  const requestId = ++productRequestId
  if (showLoading) loadingProducts.value = true
  try {
    // Endpoint sales trả đúng sản phẩm/biến thể còn bán và giá khuyến mãi thật.
    // Lấy toàn bộ biến thể đang hoạt động của từng sản phẩm để render cả size hết hàng ở trạng thái disabled.
    const { data } = await productService.getSalesProductDetails({ keyword: productKeyword.value.trim(), page: 0, size: 1000 })
    const saleVariants = Array.isArray(data?.content) ? data.content : []
    const grouped = new Map()
    for (const variant of saleVariants) {
      const productId = Number(variant.idSanPham)
      if (!productId) continue
      if (!grouped.has(productId)) {
        grouped.set(productId, {
          idSanPham: productId,
          tenSanPham: variant.tenSanPham,
          maSanPham: variant.maSanPham,
          tenDanhMuc: variant.tenDanhMuc,
          tenThuongHieu: variant.tenThuongHieu,
          urlAnhSanPham: variant.urlAnhSanPham,
          variants: []
        })
      }
      grouped.get(productId).variants.push(variant)
    }

    const nextProducts = [...grouped.values()]
    await Promise.all(nextProducts.map(async (product) => {
      const saleById = new Map(product.variants.map((variant) => [Number(variant.id), variant]))
      try {
        const { data: detailPage } = await productService.getProductDetailsPaged(product.idSanPham, { page: 0, size: 1000, status: 'active' })
        const activeVariants = Array.isArray(detailPage?.content) ? detailPage.content : []
        if (activeVariants.length) {
          product.variants = activeVariants.map((variant) => ({
            ...saleById.get(Number(variant.id)),
            ...variant,
            hasDiscount: saleById.get(Number(variant.id))?.hasDiscount || false,
            giaGiamGia: saleById.get(Number(variant.id))?.giaGiamGia ?? null,
            tenDotGiamGia: saleById.get(Number(variant.id))?.tenDotGiamGia ?? null
          })).sort((a, b) => Number(a.id) - Number(b.id))
        }
      } catch {
        // Nếu tài khoản chỉ có quyền gọi API bán hàng, vẫn giữ được toàn bộ biến thể có thể bán.
      }
    }))

    if (requestId !== productRequestId) return
    products.value = nextProducts
    if (productPage.value >= productPages.value) productPage.value = 0
  } catch (e) {
    if (requestId === productRequestId) toast.error(errorMessage(e, 'Không tải được sản phẩm'))
  } finally {
    if (requestId === productRequestId) loadingProducts.value = false
  }
}
let pTimer = null
watch(productKeyword, () => { clearTimeout(pTimer); pTimer = setTimeout(() => { productPage.value = 0; loadProducts() }, 300) })
const onProductEnter = async () => {
  clearTimeout(pTimer)
  await loadProducts()
  const k = productKeyword.value.trim().toUpperCase()
  const exact = products.value.flatMap((product) => product.variants.map((variant) => ({ product, variant })))
    .find(({ variant }) => String(variant.ma || '').toUpperCase() === k)
  if (exact) {
    if (Number(exact.variant.soLuongTonKho) <= 0) toast.info('Biến thể đã hết hàng, vui lòng chọn size khác.')
    else await addVariant(exact.product, exact.variant)
    return
  }
  if (products.value.length === 1) toast.info('Hãy chọn màu và size để thêm đúng biến thể vào hóa đơn.')
}

// ---------- Khách hàng ----------
const customers = ref([])
const customerKeyword = ref('')
const customerOpen = ref(false)
const hasCustomer = computed(() => activeInvoice.value && activeInvoice.value.tenKhachHang && activeInvoice.value.tenKhachHang !== 'Khách lẻ')
let cTimer = null
const searchCustomers = () => {
  clearTimeout(cTimer)
  cTimer = setTimeout(async () => {
    try { customers.value = (await productService.getActiveCustomersForSales({ keyword: customerKeyword.value.trim(), size: 8 })).data.content } catch { customers.value = [] }
  }, 250)
}
document.addEventListener('click', (e) => { if (!e.target.closest?.('.ui-field')) customerOpen.value = false })

const chooseCustomer = async (c) => {
  customerOpen.value = false
  if (busy.value) return
  busy.value = true
  try {
    await productService.updatePendingInvoiceCustomer(activeId.value, c
      ? { khachHangId: c.id, tenKhachHang: c.ten, soDienThoaiKhachHang: c.soDienThoai || '', email: c.email || null }
      : { tenKhachHang: 'Khách lẻ', soDienThoaiKhachHang: '', diaChiKhachHang: '' })
    customerKeyword.value = ''
    await loadInvoices()
  } catch (e) { toast.error(errorMessage(e)) } finally { busy.value = false }
}

const saveInvoicePhone = async ({ silent = false } = {}) => {
  const invoice = activeInvoice.value
  if (!invoice) return false
  if (invoicePhoneError.value) {
    if (!silent) toast.error(invoicePhoneError.value)
    return false
  }

  const phone = invoicePhone.value.trim()
  if (phone === String(invoice.soDienThoaiKhachHang || '').trim()) return true

  busy.value = true
  try {
    await productService.updatePendingInvoiceCustomer(invoice.id, {
      khachHangId: invoice.idKhachHang?.id ?? null,
      tenKhachHang: invoice.tenKhachHang || 'Khách lẻ',
      soDienThoaiKhachHang: phone
    })
    await loadInvoices()
    if (!silent) toast.success('Đã lưu số điện thoại liên hệ trên hóa đơn')
    return true
  } catch (e) {
    if (!silent) toast.error(errorMessage(e, 'Không lưu được số điện thoại'))
    return false
  } finally {
    busy.value = false
  }
}

// POS không áp dụng phiếu giảm giá: tổng thanh toán bám theo giỏ hàng backend.
const total = computed(() => Number(cart.tongTien || 0))

// ---------- Thanh toán ----------
const method = ref('Tiền mặt')
const tienKhachDua = ref('')
const tienChuyenKhoan = ref('')
const ghiChu = ref('')
const amountOrZero = (value) => {
  const parsed = Number(value || 0)
  return Number.isFinite(parsed) ? parsed : 0
}
const canTraTienMat = computed(() => method.value === 'Kết hợp'
  ? Math.max(0, total.value - amountOrZero(tienChuyenKhoan.value))
  : total.value)
const tienThua = computed(() => tienKhachDua.value === '' || method.value === 'Chuyển khoản'
  ? 0
  : Math.max(0, amountOrZero(tienKhachDua.value) - canTraTienMat.value))
const paymentError = computed(() => {
  if (!Number.isFinite(total.value) || total.value < 0) return 'Tổng tiền hóa đơn không hợp lệ. Vui lòng tải lại giỏ hàng.'
  if (method.value !== 'Chuyển khoản' && tienKhachDua.value !== '') {
    const cash = Number(tienKhachDua.value)
    if (!Number.isFinite(cash) || cash < 0) return 'Tiền khách đưa phải là số không âm'
    if (!Number.isSafeInteger(cash)) return 'Tiền khách đưa phải là số nguyên đồng'
  }
  if (method.value === 'Kết hợp') {
    const ck = Number(tienChuyenKhoan.value)
    if (tienChuyenKhoan.value === '' || !Number.isFinite(ck) || ck <= 0) return 'Nhập số tiền chuyển khoản lớn hơn 0'
    if (!Number.isSafeInteger(ck)) return 'Tiền chuyển khoản phải là số nguyên đồng'
    if (ck > total.value) return 'Tiền chuyển khoản vượt quá số tiền cần trả'
  }
  if (method.value !== 'Chuyển khoản' && tienKhachDua.value !== '' && Number(tienKhachDua.value) < canTraTienMat.value) {
    return `Tiền khách đưa chưa đủ (cần ${formatMoney(canTraTienMat.value)})`
  }
  return ''
})

const pay = async () => {
  if (!nhanVienId) { toast.error('Tài khoản chưa gắn nhân viên. Vui lòng đăng xuất và đăng nhập lại.'); return }
  if (paymentError.value) return
  if (invoicePhoneError.value) { toast.error(invoicePhoneError.value); return }
  if (!(await saveInvoicePhone({ silent: true }))) {
    toast.error('Không lưu được số điện thoại liên hệ. Vui lòng thử lại trước khi thanh toán.')
    return
  }
  const inv = activeInvoice.value
  const ok = await confirm({
    title: `Thanh toán hóa đơn ${inv.ma}?`,
    message: 'Hóa đơn sẽ được tự động xác nhận và hoàn thành; số lượng đã giữ trong giỏ được ghi nhận là đã bán.',
    details: [
      `Khách hàng: ${inv.tenKhachHang || 'Khách lẻ'}`,
      `Số sản phẩm: ${totalQty.value}`,
      `Tiền hàng: ${formatMoney(cart.tongTien)}`,
      `Khách cần trả: ${formatMoney(total.value)} (${method.value})`,
      ...(tienThua.value > 0 ? [`Tiền thừa: ${formatMoney(tienThua.value)}`] : [])
    ],
    confirmText: 'Thanh toán'
  })
  if (!ok) return
  busy.value = true
  try {
    const { data } = await productService.processPayment({
      hoaDonId: inv.id,
      nhanVienId,
      phuongThucThanhToan: method.value,
      tongTien: Number(cart.tongTien),
      tongTienSauGiam: total.value,
      tienMat: method.value === 'Chuyển khoản' ? 0 : Number(tienKhachDua.value || 0),
      tienChuyenKhoan: method.value === 'Kết hợp' ? Number(tienChuyenKhoan.value) : 0,
      phieuGiamGiaId: null,
      ghiChu: ghiChu.value.trim() || null
    })
    if (data && data.success === false) throw new Error(data.message)
    const serverChange = Number(data?.tienThua || 0)
    toast.success(`Thanh toán thành công hóa đơn ${inv.ma}${Number.isFinite(serverChange) && serverChange > 0 ? ` · Tiền thừa ${formatMoney(serverChange)}` : ''}`)
    const paidId = inv.id
    tienKhachDua.value = ''; tienChuyenKhoan.value = ''; ghiChu.value = ''; method.value = 'Tiền mặt'
    await loadInvoices()
    loadProducts()
    if (await confirm({ title: 'In hóa đơn?', message: `Hóa đơn ${inv.ma} đã thanh toán.`, confirmText: 'In hóa đơn', cancelText: 'Không in' })) {
      try {
        const blob = await downloadInvoicePDF(paidId)
        window.open(URL.createObjectURL(new Blob([blob], { type: 'application/pdf' })), '_blank')
      } catch (e) { toast.error(errorMessage(e, 'Không in được hóa đơn')) }
    }
  } catch (e) {
    toast.error(e?.response ? (e.response.data?.message || errorMessage(e)) : e.message)
    // Server re-prices the cart against live promotion data at checkout; refresh the quote after any rejection.
    await loadCart()
    await loadProducts({ showLoading: false })
  } finally {
    busy.value = false
  }
}

watch(activeId, async () => {
  for (const productId of Object.keys(selectedSizeByProduct)) selectedSizeByProduct[productId] = null
  await loadCart()
})

onMounted(async () => {
  try { await loadInvoices() } catch (e) { toast.error(errorMessage(e, 'Không tải được hóa đơn chờ')) }
  await loadCart()
  loadProducts()
  searchCustomers()
})
</script>

<style scoped>
.pos { color:var(--ink); font-family:var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); font-size:16px; }
.pos-grid { display: grid; grid-template-columns: minmax(0, 1.65fr) minmax(360px, .95fr); gap: 18px; align-items: start; }
.pos-checkout-column { min-width: 0; }
.pos-page-heading { align-items: end; margin-bottom: 18px; }
.pos-eyebrow { display: block; color: var(--accent); font-size: .75rem; font-weight: 800; letter-spacing: .16em; margin-bottom: 4px; }
.pos .ui-title { font-size:clamp(2rem, 2.7vw, 2.45rem) !important; }
.pos .ui-title em { color:var(--striker-accent, #a8372a); font-style:italic; font-weight:inherit; }
.pos .ui-sub { margin-top: 6px; font-size:.95rem; }
.pos-page-heading > .ui-btn { min-height: 46px; font-size:.9rem; }
.tabs { display: flex; gap: 6px; flex-wrap: wrap; margin-bottom: 16px; background: #fff; border: 1px solid var(--line); border-radius: 8px; padding: 7px; }
.tab { display: flex; align-items: center; gap: 8px; padding: 9px 12px; border: 1px solid transparent; border-radius: 5px; cursor: pointer; font-size:.9rem; font-weight: 700; background: #f5f3f0; }
.tab.active { background: #1c1917; border-color: #1c1917; color: #fff; }
.tab.active .ui-hint { color: #fff; }
.tab .close { border: none; background: transparent; font-size: 1.1rem; line-height: 1; cursor: pointer; color: inherit; }
.pos .ui-panel { border-radius: 8px; box-shadow: 0 2px 12px rgba(28, 25, 23, .045); padding: 18px; }
.pos-panel-heading { display:flex; align-items:center; justify-content:space-between; gap:12px; margin-bottom:14px; }
.pos .ui-panel-title { font-size:1.3rem !important; }
.pos-panel-heading .ui-panel-title { margin:0; }
.pos-result-count, .pos-cart-count { color:var(--ink-soft); font-size:.86rem; white-space:nowrap; }
.pos-search { display:flex; align-items:center; gap:10px; border:1px solid var(--line); border-radius:6px; padding:0 12px; margin-bottom:14px; color:#8b8178; }
.pos-search iconify-icon { font-size:18px; }
.pos-search .ui-input { border:0; box-shadow:none; padding:13px 0; font-size:.92rem; }
.pos-category-filters { display:flex; gap:7px; overflow-x:auto; padding:2px 1px 12px; }
.pos-category-chip { flex:0 0 auto; border:1px solid var(--line); border-radius:999px; background:#fff; padding:8px 13px; color:var(--ink); font:inherit; font-size:.82rem; cursor:pointer; transition:background .15s ease,color .15s ease,border-color .15s ease; }
.pos-category-chip:hover { border-color:#b23a2b; }
.pos-category-chip.active { border-color:#1c1917; background:#1c1917; color:#fff; }
.pos-product-grid { display:grid; grid-template-columns:repeat(3, minmax(0,1fr)); gap:12px; max-height:min(68vh, 760px); overflow:auto; padding:1px 4px 2px 1px; }
.pos-product-card { display:flex; min-width:0; flex-direction:column; gap:9px; border:1px solid var(--line); border-radius:8px; background:#fff; padding:10px; transition:border-color .16s ease, box-shadow .16s ease, transform .16s ease; }
.pos-product-card:hover { border-color:#c9bdb4; box-shadow:0 5px 18px rgba(28,25,23,.08); transform:translateY(-1px); }
.pos-product-main { display:grid; grid-template-columns:56px minmax(0,1fr); align-items:start; gap:10px; min-width:0; }
.pos-product-image-wrap { width:56px; height:64px; overflow:hidden; border-radius:5px; background:#f2efeb; }
.pos-product-image { width:100%; height:100%; object-fit:contain; }
.pos-product-body { display:flex; min-width:0; flex-direction:column; align-items:flex-start; gap:3px; }
.pos-product-body h4 { display:-webkit-box; min-height:2.45em; margin:0; overflow:hidden; color:var(--ink); font-family:var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); font-size:.85rem; line-height:1.25; font-weight:650; -webkit-line-clamp:2; -webkit-box-orient:vertical; }
.pos-product-code { color:#887d74; font-size:.66rem; line-height:1.2; }
.pos-option-group { display:flex; align-items:flex-start; gap:7px; margin-top:8px; }
.pos-option-label { width:32px; flex:0 0 32px; padding-top:4px; color:#887d74; font-size:.7rem; }
.pos-color-options, .pos-size-options { display:flex; min-width:0; flex-wrap:wrap; align-items:center; gap:6px; }
.pos-color-button { display:grid; width:25px; height:25px; flex:0 0 25px; place-items:center; border:1px solid transparent; border-radius:50%; background:transparent; padding:2px; cursor:pointer; }
.pos-color-button.active { border-color:#1c1917; box-shadow:0 0 0 1px #1c1917; }
.pos-color-button:disabled { cursor:not-allowed; opacity:.35; }
.pos-color-swatch { width:17px; height:17px; border:1px solid rgba(28,25,23,.2); border-radius:50%; }
.pos-selected-color { max-width:calc(100% - 64px); overflow:hidden; color:#756b63; font-size:.68rem; text-overflow:ellipsis; white-space:nowrap; }
.pos-size-group { margin-top:0; }
.pos-size-button { min-width:34px; min-height:30px; border:1px solid var(--line); border-radius:4px; background:#fff; padding:4px 7px; color:var(--ink); font:inherit; font-size:.74rem; font-weight:700; cursor:pointer; }
.pos-size-button:hover:not(:disabled), .pos-size-button.selected { border-color:#1c1917; background:#1c1917; color:#fff; }
.pos-size-button:disabled { border-color:#ece8e4; background:#f7f6f4; color:#b5ada6; cursor:not-allowed; text-decoration:line-through; }
.pos-no-size { color:#8b8178; font-size:.72rem; }
.pos-product-price { display:block; color:var(--accent); font-size:.84rem; line-height:1.2; white-space:nowrap; }
.pos-product-price.discounted { color:#a93226; }
.pos-product-meta { display:flex; min-width:0; justify-content:space-between; gap:6px; color:var(--ink-soft); font-size:.66rem; line-height:1.25; }
.pos-discount-note { display:flex; min-width:0; align-items:center; gap:3px; color:#a93226; font-size:.65rem; line-height:1.25; white-space:nowrap; }
.pos-discount-note iconify-icon { flex:0 0 auto; font-size:13px; }
.pos-catalog-empty { grid-column:1/-1; padding:38px 16px; color:var(--ink-soft); text-align:center; }
.pos-pager { padding-top:12px; }
.pos-cart-panel { position:sticky; top:78px; }
.pos-cart-empty { display:flex; min-height:115px; flex-direction:column; align-items:center; justify-content:center; gap:8px; color:#887d74; text-align:center; font-size:.88rem; }
.pos-cart-empty iconify-icon { font-size:24px; color:#c6bdb5; }
.pos-cart-list { max-height:250px; overflow:auto; }
.pos-cart-item { padding:11px 0; border-top:1px solid #eee9e4; }
.pos-cart-item-heading, .pos-cart-item-footer { display:flex; align-items:center; justify-content:space-between; gap:8px; }
.pos-cart-item-info { display:flex; min-width:0; flex-direction:column; gap:3px; }
.pos-cart-item-info strong { overflow:hidden; font-size:.9rem; text-overflow:ellipsis; white-space:nowrap; }
.pos-cart-item-info span, .pos-cart-item > .ui-hint { color:var(--ink-soft); font-size:.78rem; }
.pos-cart-item-footer { margin:8px 0 4px; }
.pos-cart-item-footer > strong { color:var(--accent); font-size:.9rem; white-space:nowrap; }
.pos-quantity-control { display:flex; align-items:center; gap:4px; }
.pos-quantity-control .ui-btn { width:28px; min-width:28px; justify-content:center; padding:4px; }
.pos-quantity-control .ui-input { width:42px; padding:4px; text-align:center; }
.pos-remove-item { width:28px !important; min-width:28px !important; height:28px !important; }
.pos-checkout-column > .ui-panel { padding:16px; }
.pos-customer-lookup { margin-bottom:10px; }
.pos-customer-lookup summary, .pos-note-details summary { color:var(--ink-soft); font-family:var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); font-size:.8rem; font-weight:500; cursor:pointer; }
.pos-customer-lookup[open] summary, .pos-note-details[open] summary { margin-bottom:8px; }
.pos-clear-customer { margin-top:7px; }
.pos-phone-field .ui-input, .pos-payment-panel .ui-input, .pos-payment-panel .ui-textarea { font-family:var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); font-size:.86rem; }
.pos-phone-hint { display:block; margin-top:5px; font-size:.72rem; }
.pos-phone-save { display:flex; justify-content:flex-end; margin-top:5px; }
.pos-phone-save .ui-btn { min-height:28px; padding:4px 8px; font-size:.72rem; }
.pos-payment-panel > .ui-panel-title { margin:0 0 10px; }
.pos-payment-methods { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:6px; margin-bottom:9px; }
.pos-payment-methods .ui-btn { justify-content:center; min-height:38px; padding:6px 8px; font-size:.78rem; }
.pos-payment-extra { margin-bottom:9px; }
.pos-payment-extra label { margin-bottom:4px; color:var(--ink-soft); font-size:.76rem; font-weight:500; }
.pos-cash-row { display:grid; grid-template-columns:minmax(0,1fr) minmax(0,1fr); gap:8px; align-items:stretch; }
.pos-cash-row .ui-field { margin:0; }
.pos-change-row { display:flex; align-items:center; justify-content:space-between; gap:8px; min-width:0; padding:0 10px; border:1px solid var(--line); border-radius:5px; background:var(--muted); color:var(--ink-soft); font-size:.76rem; }
.pos-change-row strong { color:var(--ink); font-size:.82rem; font-weight:600; white-space:nowrap; }
.pos-payment-error { margin-top:6px; font-size:.76rem; }
.pos-payment-error span { font-size:inherit; }
.pos-note-details { margin-top:9px; }
.pos-note-details .ui-textarea { width:100%; margin-top:7px; }
.pos-total-row { display:flex; align-items:center; justify-content:space-between; gap:12px; margin-top:14px; padding-top:12px; border-top:1px solid var(--line); color:var(--ink); font-size:.88rem; font-weight:600; }
.pos-total-amount { color:var(--striker-accent, #a8372a); font-family:var(--striker-font-display, 'Playfair Display', Georgia, serif) !important; font-size:1.55rem; font-weight:500; letter-spacing:-.025em; line-height:1.1; white-space:nowrap; }
.pos-pay-button { width:100%; min-height:46px; justify-content:center; margin-top:12px; padding:10px 12px; border-radius:5px; font-size:.88rem; }
.dropdown { position: absolute; top: 100%; left: 0; right: 0; background: #fff; border: 1px solid var(--line); z-index: 20; max-height: 260px; overflow-y: auto; }
.dropdown-item { padding: 10px 12px; cursor: pointer; border-bottom: 1px solid var(--muted); font-size:.9rem; }
.dropdown-item:hover { background: var(--muted); }
@media (max-width: 1250px) { .pos-product-grid { grid-template-columns:repeat(2, minmax(0,1fr)); } }
@media (max-width: 1050px) { .pos-grid { grid-template-columns:1fr; } .pos-cart-panel { position:static; } .pos-checkout-column { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:12px; align-items:start; } .pos-checkout-column > .ui-panel { margin:0; } .pos-checkout-column > .pos-cart-panel { grid-column:1/-1; } }
@media (max-width: 650px) { .pos-checkout-column { display:flex; flex-direction:column; } .pos-product-grid { grid-template-columns:1fr; } .pos .ui-title { font-size:1.8rem !important; } }
</style>
