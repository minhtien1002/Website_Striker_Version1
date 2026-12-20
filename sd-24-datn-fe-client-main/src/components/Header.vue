<script setup>
import { useMainStore } from '../stores/MainStore.ts'
import { useCartStore } from '../stores/cartStore.js'
import { ref, computed, onMounted, onUnmounted } from 'vue'
import authService from '../services/authService.js'
import { useRouter } from 'vue-router'
import { useFavorites } from '@/composables/useFavorites.js'

const mainStore = useMainStore()
const { isDeviceMobile } = mainStore
const cartStore = useCartStore()
const { itemCount } = cartStore
const router = useRouter()
const searchText = ref('')
const { favoriteIds, refresh: refreshFavorites } = useFavorites()

// Real user data from auth service
const currentUser = ref({
  isLoggedIn: false,
  username: '',
  email: '',
  fullName: ''
})

// Update user data from auth service
const updateUserData = () => {
  const user = authService.getUser()
  const isAuthenticated = authService.isAuthenticated()

  currentUser.value = {
    isLoggedIn: isAuthenticated,
    username: user?.username || '',
    email: user?.email || '',
    fullName: user?.tenKhachHang || user?.username || user?.email || ''
  }
}

const handleAuthStateChange = () => {
  updateUserData()
  refreshFavorites({ force: true }).catch((error) => console.warn('Không tải được số sản phẩm yêu thích:', error))
}

// Initialize user data on mount
onMounted(() => {
  updateUserData()
  if (authService.isAuthenticated()) refreshFavorites().catch((error) => console.warn('Không tải được số sản phẩm yêu thích:', error))

  window.addEventListener('auth-state-changed', handleAuthStateChange)
})

// Cleanup on unmount
onUnmounted(() => {
  window.removeEventListener('auth-state-changed', handleAuthStateChange)
})

// Computed property for display name
const displayName = computed(() => {
  if (!currentUser.value.isLoggedIn) {
    return 'Tài khoản'
  }
  return currentUser.value.fullName || currentUser.value.username || 'Tài khoản'
})
const displayInitial = computed(() => Array.from(displayName.value.trim())[0]?.toLocaleUpperCase('vi-VN') || 'K')
defineProps({
  totalPrice: Number
})

// Mobile menu state
const isMobileMenuOpen = ref(false)
// Account dropdown state
const isAccountDropdownOpen = ref(false)

const toggleMobileMenu = () => {
  isMobileMenuOpen.value = !isMobileMenuOpen.value
}

const toggleAccountDropdown = () => {
  isAccountDropdownOpen.value = !isAccountDropdownOpen.value
}

const submitSearch = () => {
  const q = searchText.value.trim()
  router.push({ path: '/products', query: q ? { q } : {} })
}

// Close dropdown when clicking outside
const closeAccountDropdown = () => {
  isAccountDropdownOpen.value = false
}

// Handle logout
const handleLogout = async () => {
  try {
    await authService.logout()
    favoriteIds.value = []
    updateUserData()
    closeAccountDropdown()
    router.push('/auth')
  } catch (error) {
    console.error('Logout error:', error)
    // Still update UI even if logout API fails
    updateUserData()
    favoriteIds.value = []
    closeAccountDropdown()
    router.push('/auth')
  }
}
</script>

<template>
  <header class="st-header">
    <div class="fg-announcement"><div><span>Miễn phí giao hàng toàn quốc cho đơn từ 500.000đ</span><i>•</i><span>Đổi trả trong 7 ngày</span></div><a href="tel:0971502422">Hotline: 0971 502 422</a></div>
    <div class="st-container st-header__inner">
      <!-- Official STRIKER wordmark, consistent with the inverse logo in the footer. -->
      <router-link to="/home" class="st-brand st-brand--figma" aria-label="STRIKER - Trang chủ">
        <img src="@/assets/logo.png" alt="STRIKER Authentic Sportswear" class="st-brand__logo" />
      </router-link>

      <!-- Navigation Menu -->
      <nav class="st-nav">
        <router-link to="/home" :class="['st-nav__link', { 'is-active': $route.name === 'home' }]">Trang chủ</router-link>
        <router-link to="/products" :class="['st-nav__link', { 'is-active': $route.name === 'products' }]">Sản phẩm</router-link>
        <router-link to="/discounts" :class="['st-nav__link', { 'is-active': $route.name === 'discounts' }]">Giảm giá</router-link>
        <router-link :to="currentUser.isLoggedIn ? '/orders' : '/order-tracking'" :class="['st-nav__link', { 'is-active': ['orders', 'order-tracking', 'account-purchase-history'].includes($route.name) }]">Đơn hàng</router-link>
        <router-link to="/support" :class="['st-nav__link', { 'is-active': $route.name === 'support' }]">Hỗ trợ</router-link>
      </nav>

      <form class="fg-header-search" role="search" @submit.prevent="submitSearch">
        <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor"><circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/></svg>
        <input v-model="searchText" type="search" placeholder="Tìm áo bóng đá, quần chạy bộ, mã SKU..." aria-label="Tìm sản phẩm" />
      </form>

      <!-- Right Section -->
      <div class="st-actions">
        <!-- Mobile menu button -->
        <button @click="toggleMobileMenu" class="st-icon-btn st-icon-btn--mobile" :aria-expanded="isMobileMenuOpen" aria-controls="mobile-navigation" :aria-label="isMobileMenuOpen ? 'Đóng điều hướng' : 'Mở điều hướng'">
          <svg :class="{ 'is-open': isMobileMenuOpen }" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
              :d="isMobileMenuOpen ? 'M6 18L18 6M6 6l12 12' : 'M4 6h16M4 12h16M4 18h16'"></path>
          </svg>
        </button>

        <!-- Account Dropdown -->
        <div class="st-account">
          <button @click="toggleAccountDropdown" class="st-account__trigger" :aria-expanded="isAccountDropdownOpen" :aria-label="isAccountDropdownOpen ? 'Đóng menu tài khoản' : `Mở menu tài khoản: ${displayName}`">
            <span class="st-avatar">
              <span class="st-avatar__initial">{{ currentUser.isLoggedIn ? displayInitial : 'T' }}</span>
            </span>
            <span v-if="!isDeviceMobile" class="st-account__name">{{ displayName }}</span>
            <svg v-if="!isDeviceMobile" :class="['st-account__caret', { 'is-open': isAccountDropdownOpen }]" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M19 9l-7 7-7-7"></path>
            </svg>
          </button>

          <!-- Dropdown Menu -->
          <Transition name="store-popover">
          <div v-if="isAccountDropdownOpen" class="st-dropdown" @click.stop>
            <div class="st-dropdown__head">
              <span class="st-avatar st-avatar--lg">
                <span class="st-avatar__initial">{{ currentUser.isLoggedIn ? displayInitial : 'T' }}</span>
              </span>
              <div v-if="currentUser.isLoggedIn" class="st-dropdown__user">
                <p class="st-dropdown__user-name">{{ currentUser.fullName }}</p>
                <p class="st-dropdown__user-email">{{ currentUser.email }}</p>
              </div>
              <div v-else class="st-dropdown__user">
                <p class="st-dropdown__user-name">Chưa đăng nhập</p>
                <p class="st-dropdown__user-email">Đăng nhập để trải nghiệm</p>
              </div>
            </div>

            <div class="st-dropdown__body">
              <!-- Guest User Options -->
              <router-link v-if="!currentUser.isLoggedIn" to="/auth" @click="closeAccountDropdown" class="st-dropdown__item">
                <span class="st-dropdown__item-icon">
                  <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M11 16l-4-4m0 0l4-4m-4 4h14m-5 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h7a3 3 0 013 3v1"></path>
                  </svg>
                </span>
                <span>
                  <p class="st-dropdown__item-title">Đăng nhập / Đăng ký</p>
                  <p class="st-dropdown__item-sub">Truy cập tài khoản</p>
                </span>
              </router-link>

              <!-- Logged In User Options -->
              <template v-if="currentUser.isLoggedIn">
                <router-link to="/account/overview" @click="closeAccountDropdown" class="st-dropdown__item">
                  <span class="st-dropdown__item-icon"><svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.8" d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z"/></svg></span>
                  <p class="st-dropdown__item-title">Tài khoản của tôi</p>
                </router-link>

                <router-link to="/account/purchase-history" @click="closeAccountDropdown" class="st-dropdown__item">
                  <span class="st-dropdown__item-icon"><svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.8" d="M16 11V7a4 4 0 0 0-8 0v4M5 9h14l1 12H4L5 9Z"/></svg></span>
                  <p class="st-dropdown__item-title">Đơn hàng của tôi</p>
                </router-link>

                <a v-if="authService.canAccessAdmin()" href="http://localhost:5173" target="_blank" rel="noopener noreferrer" @click="closeAccountDropdown" class="st-dropdown__item">
                  <span class="st-dropdown__item-icon"><svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.8" d="M12 15.25a3.25 3.25 0 1 0 0-6.5 3.25 3.25 0 0 0 0 6.5Z"/><path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.8" d="m19.4 15 .1.1a1.8 1.8 0 1 1-2.55 2.55l-.1-.1a1.8 1.8 0 0 0-3.05 1.27v.28a1.8 1.8 0 1 1-3.6 0v-.15a1.8 1.8 0 0 0-3.07-1.27l-.1.1a1.8 1.8 0 1 1-2.55-2.55l.1-.1a1.8 1.8 0 0 0-1.27-3.05h-.28a1.8 1.8 0 1 1 0-3.6h.15a1.8 1.8 0 0 0 1.27-3.07l-.1-.1a1.8 1.8 0 1 1 2.55-2.55l.1.1a1.8 1.8 0 0 0 3.05-1.27v-.28a1.8 1.8 0 1 1 3.6 0v.15a1.8 1.8 0 0 0 3.07 1.27l.1-.1a1.8 1.8 0 1 1 2.55 2.55l-.1.1a1.8 1.8 0 0 0 1.27 3.05h.28a1.8 1.8 0 1 1 0 3.6h-.15A1.8 1.8 0 0 0 19.4 15Z"/></svg></span>
                  <p class="st-dropdown__item-title">Trang quản trị</p>
                </a>

                <div class="st-dropdown__divider">
                  <button @click="handleLogout" class="st-dropdown__item st-dropdown__item--danger">
                    <span class="st-dropdown__item-icon st-dropdown__item-icon--danger">
                      <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1"></path>
                      </svg>
                    </span>
                    <p class="st-dropdown__item-title">Đăng xuất</p>
                  </button>
                </div>
              </template>
            </div>
          </div>
          </Transition>
        </div>

        <!-- Cart Button -->
        <router-link to="/favorites" class="st-cart st-cart--mobile-menu" aria-label="Sản phẩm yêu thích" title="Sản phẩm yêu thích">
          <span class="st-icon-btn">
            <svg :fill="$route.name === 'favorites' ? 'currentColor' : 'none'" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8l1.1 1.1L12 21l7.8-7.5 1.1-1.1a5.5 5.5 0 0 0-.1-7.8Z"></path>
            </svg>
          </span>
          <span v-if="favoriteIds.length" class="st-cart__badge">{{ favoriteIds.length > 9 ? '9+' : favoriteIds.length }}</span>
        </router-link>

        <router-link to="/account/notifications" class="st-cart st-cart--mobile-menu" aria-label="Cập nhật đơn hàng" title="Cập nhật đơn hàng">
          <span class="st-icon-btn">
            <svg :fill="$route.name === 'account-notifications' ? 'currentColor' : 'none'" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 17h5l-1.4-1.4A2 2 0 0 1 18 14.2V11a6 6 0 0 0-4-5.7V5a2 2 0 0 0-4 0v.3A6 6 0 0 0 6 11v3.2a2 2 0 0 1-.6 1.4L4 17h5m6 0v1a3 3 0 1 1-6 0v-1m6 0H9"></path>
            </svg>
          </span>
        </router-link>
        <router-link to="/cart" class="st-cart" aria-label="Giỏ hàng" title="Giỏ hàng">
          <span class="st-icon-btn">
            <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z"></path>
            </svg>
          </span>
          <span v-if="itemCount > 0" class="st-cart__badge">{{ itemCount > 9 ? '9+' : itemCount }}</span>
        </router-link>
      </div>
    </div>
  </header>

  <!-- Mobile Navigation Menu -->
  <Transition name="store-panel">
  <nav v-if="isMobileMenuOpen" id="mobile-navigation" class="st-mobile-nav" aria-label="Điều hướng di động">
    <div class="st-container">
      <div class="st-mobile-nav__grid">
        <router-link to="/home" @click="isMobileMenuOpen = false" :class="['st-mobile-nav__link', { 'is-active': $route.name === 'home' }]">
          <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 12l2-2m0 0l7-7 7 7M5 10v10a1 1 0 001 1h3m10-11l2 2m-2-2v10a1 1 0 01-1 1h-3m-6 0a1 1 0 001-1v-4a1 1 0 011-1h2a1 1 0 011 1v4a1 1 0 001 1m-6 0h6"></path></svg>
          Trang chủ
        </router-link>
        <router-link to="/products" @click="isMobileMenuOpen = false" :class="['st-mobile-nav__link', { 'is-active': $route.name === 'products' }]">
          <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4"></path></svg>
          Sản phẩm
        </router-link>
        <router-link to="/discounts" @click="isMobileMenuOpen = false" :class="['st-mobile-nav__link', { 'is-active': $route.name === 'discounts' }]">
          <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M7 7h.01M7 3h5c.512 0 1.024.195 1.414.586l7 7a2 2 0 010 2.828l-7 7a2 2 0 01-2.828 0l-7-7A1.994 1.994 0 013 12V7a4 4 0 014-4z"></path></svg>
          Giảm giá
        </router-link>
        <router-link :to="currentUser.isLoggedIn ? '/orders' : '/order-tracking'" @click="isMobileMenuOpen = false" :class="['st-mobile-nav__link', { 'is-active': ['orders', 'order-tracking', 'account-purchase-history'].includes($route.name) }]">
          <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 12h6m-6 4h6m2 5H7a2 2 0 01-2-2V5a2 2 0 012-2h5.586a1 1 0 01.707.293l5.414 5.414a1 1 0 01.293.707V19a2 2 0 01-2 2z"></path></svg>
          Đơn hàng
        </router-link>
        <router-link to="/favorites" @click="isMobileMenuOpen = false" :class="['st-mobile-nav__link', { 'is-active': $route.name === 'favorites' }]">
          <svg :fill="$route.name === 'favorites' ? 'currentColor' : 'none'" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8l1.1 1.1L12 21l7.8-7.5 1.1-1.1a5.5 5.5 0 0 0-.1-7.8Z"></path></svg>
          Yêu thích <span v-if="favoriteIds.length" class="st-mobile-nav__count">{{ favoriteIds.length }}</span>
        </router-link>
        <router-link to="/account/notifications" @click="isMobileMenuOpen = false" :class="['st-mobile-nav__link', { 'is-active': $route.name === 'account-notifications' }]">
          <svg :fill="$route.name === 'account-notifications' ? 'currentColor' : 'none'" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 17h5l-1.4-1.4A2 2 0 0 1 18 14.2V11a6 6 0 0 0-4-5.7V5a2 2 0 0 0-4 0v.3A6 6 0 0 0 6 11v3.2a2 2 0 0 1-.6 1.4L4 17h5m6 0v1a3 3 0 1 1-6 0v-1m6 0H9"></path></svg>
          Cập nhật đơn hàng
        </router-link>
        <router-link to="/support" @click="isMobileMenuOpen = false" :class="['st-mobile-nav__link', 'st-mobile-nav__link--wide', { 'is-active': $route.name === 'support' }]">
          <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M18.364 5.636l-3.536 3.536m0 5.656l3.536 3.536M9.172 9.172L5.636 5.636m3.536 9.192L5.636 18.364M12 12h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"></path></svg>
          Hỗ trợ
        </router-link>
      </div>
    </div>
  </nav>
  </Transition>
</template>

<style scoped>
/* Phông chữ giao diện được nạp dùng chung từ index.html. */

.st-header {
  --ink: #1c1917;
  --strike: #a8372a;
  --cobalt: #a8372a;
  --chalk: #ffffff;
  --mist: #f5f5f4;
  --line: #e7e5e4;
  --steel: #78716c;
  --slate: #57534e;
  --done: #0f7a3d;
  position: sticky;
  top: 0;
  z-index: 50;
  background: rgba(255, 255, 255, 0.98);
  backdrop-filter: blur(16px);
  border-bottom: 1px solid var(--line);
}

.st-container { width: 100%; max-width: 1280px; margin: 0 auto; padding: 0 1.25rem; }

.st-header__inner { display: flex; align-items: center; justify-content: space-between; height: 4rem; gap: 1rem; }

/* Brand */
.st-brand { display: flex; align-items: center; gap: 0.75rem; text-decoration: none; }
.st-brand__logo {
  height: 3.4rem; width: auto; flex-shrink: 0;
  transition: transform 0.2s ease;
}
.st-brand:hover .st-brand__logo { transform: none; }
.st-brand__text { display: none; }
.st-brand__tagline { display: block; font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.68rem; color: var(--steel); margin-top: 0.15rem; }

@media (min-width: 640px) {
  .st-brand__text { display: block; }
}

/* Nav */
.st-nav { display: none; align-items: center; gap: 0.25rem; }
@media (min-width: 1024px) {
  .st-nav { display: flex; }
}
.st-nav__link {
  position: relative;
  padding: 0.5rem 0.85rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 600;
  font-size: 0.9rem;
  color: var(--slate);
  text-decoration: none;
  border-radius: 4px;
  transition: color 160ms ease, background-color 160ms ease;
}
.st-nav__link:hover { color: var(--ink); background: var(--mist); }
.st-nav__link.is-active { color: var(--strike); background: #f8efec; }

/* Actions */
.st-actions { display: flex; align-items: center; gap: 0.4rem; }

.st-icon-btn {
  display: grid; place-items: center;
  width: 2.25rem; height: 2.25rem;
  border-radius: 50%;
  background: var(--mist);
  color: var(--slate);
  border: none;
  cursor: pointer;
  transition: color 160ms ease, background-color 160ms ease;
}
.st-icon-btn svg { width: 1.1rem; height: 1.1rem; transition: transform 0.2s ease; }
.st-icon-btn:hover { background: #f8efec; color: var(--strike); }
.st-icon-btn--mobile { display: grid; }
@media (min-width: 1024px) {
  .st-icon-btn--mobile { display: none; }
}
.st-icon-btn--mobile svg.is-open { transform: rotate(90deg); }

/* Account */
.st-account { position: relative; }
.st-account__trigger { display: flex; align-items: center; gap: 0.5rem; padding: 0.35rem 0.6rem; background: transparent; border: none; border-radius: 6px; cursor: pointer; transition: background 0.2s ease; }
.st-account__trigger:hover { background: var(--mist); }
.st-avatar { position: relative; width: 2rem; height: 2rem; border-radius: 50%; overflow: hidden; border: 1px solid rgba(28,25,23,.12); display: grid; place-items: center; background: var(--ink); color: var(--chalk); flex-shrink: 0; }
.st-avatar img { width: 100%; height: 100%; object-fit: cover; }
.st-avatar svg { width: 1rem; height: 1rem; }
.st-avatar__initial { display: grid; width: 100%; height: 100%; place-items: center; color: var(--chalk); font-family: 'Be Vietnam Pro', sans-serif; font-size: .92rem; font-weight: 700; line-height: 1; }
.st-avatar--lg { width: 2.75rem; height: 2.75rem; }
.st-account__name { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 600; font-size: 0.85rem; color: var(--slate); max-width: 6rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.st-account__caret { width: 0.8rem; height: 0.8rem; color: var(--steel); transition: transform 0.2s ease; }
.st-account__caret.is-open { transform: rotate(180deg); }

/* Dropdown */
.st-dropdown { position: absolute; right: 0; top: calc(100% + 0.55rem); width: 16rem; background: var(--chalk); border: 1px solid var(--line); border-radius: 8px; box-shadow: 0 16px 36px rgba(16,20,26,0.14); overflow: hidden; z-index: 60; }
.st-dropdown__head { display: flex; align-items: center; gap: 0.7rem; padding: 0.85rem 0.95rem; background: var(--chalk); border-bottom: 1px solid var(--line); }
.st-dropdown__user { min-width: 0; flex: 1; }
.st-dropdown__user-name { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.85rem; color: var(--ink); margin: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.st-dropdown__user-email { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.75rem; color: var(--steel); margin: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.st-dropdown__body { padding: 0.35rem 0; }
.st-dropdown__item { display: flex; align-items: center; gap: 0.65rem; padding: 0.62rem 0.95rem; text-decoration: none; color: var(--slate); cursor: pointer; background: transparent; border: none; width: 100%; text-align: left; font: inherit; transition: background 0.2s ease; }
.st-dropdown__item:hover { background: var(--mist); }
.st-dropdown__item-icon { width: 1.25rem; height: 1.25rem; flex-shrink: 0; display: grid; place-items: center; background: transparent; color: var(--steel); border-radius: 0; }
.st-dropdown__item-icon svg { width: 1.1rem; height: 1.1rem; }
.st-dropdown__item-title { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 500; font-size: 0.85rem; color: var(--ink); margin: 0; }
.st-dropdown__item-sub { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.72rem; color: var(--steel); margin: 0; }
.st-dropdown__item-flex { flex: 1; }
.st-dropdown__item--danger { color: var(--strike); }
.st-dropdown__item--danger .st-dropdown__item-title { color: var(--strike); }
.st-dropdown__divider { border-top: 1px solid var(--line); margin-top: 0.35rem; padding-top: 0.35rem; }

/* Cart */
.st-cart { position: relative; text-decoration: none; }
.st-cart__badge { position: absolute; top: -0.2rem; right: -0.2rem; background: var(--strike); color: var(--chalk); font-size: 0.62rem; font-weight: 700; min-width: 1.1rem; height: 1.1rem; border-radius: 999px; display: grid; place-items: center; }
.st-cart:focus-visible, .st-icon-btn:focus-visible, .st-account__trigger:focus-visible { outline: 3px solid #1b3bff; outline-offset: 3px; }

@media (max-width: 480px) {
  .st-container { padding-right: 0.75rem; padding-left: 0.75rem; }
  .st-header__inner { gap: 0.35rem; }
  .st-actions { gap: 0.2rem; }
  .st-account__trigger { padding: 0.2rem; }
  .st-icon-btn { width: 2rem; height: 2rem; }
  .st-icon-btn svg { width: 1rem; height: 1rem; }
}

@media (max-width: 639px) {
  .st-cart--mobile-menu { display: none; }
}

/* Mobile nav */
.st-mobile-nav { background: var(--chalk); border-bottom: 1px solid var(--line); }
@media (min-width: 1024px) {
  .st-mobile-nav { display: none; }
}
.st-mobile-nav__grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0.5rem; padding: 0.9rem 0; }
.st-mobile-nav__link { display: flex; align-items: center; gap: 0.5rem; padding: 0.65rem 0.75rem; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 600; font-size: 0.88rem; color: var(--slate); text-decoration: none; border-radius: 6px; }
.st-mobile-nav__link svg { width: 1.1rem; height: 1.1rem; }
.st-mobile-nav__link.is-active { color: var(--strike); background: #f8efec; }
.st-mobile-nav__link--wide { grid-column: span 2; justify-content: center; }
.st-mobile-nav__count { min-width: 1.25rem; height: 1.25rem; display: inline-grid; place-items: center; padding: 0 0.25rem; border-radius: 999px; background: var(--strike); color: white; font-size: 0.7rem; }

@media (prefers-reduced-motion: reduce) {
  .st-brand__mark, .st-icon-btn, .st-icon-btn svg, .st-account__caret, .st-dropdown__item { transition: none; }
}
</style>
