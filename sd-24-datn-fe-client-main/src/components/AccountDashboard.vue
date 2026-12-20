<template>
  <div class="fg-account-shell">
    <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div class="flex flex-col lg:flex-row gap-8 fg-account-layout">
        <!-- Sidebar Navigation -->
        <div class="lg:w-80 flex-shrink-0">
          <div class="bg-white/90 backdrop-blur-sm rounded-2xl shadow-xl border border-white/20 p-6 sticky top-8">
            <!-- User Profile Section -->
            <div class="text-center mb-6 pb-6 border-b border-gray-100">
              <div class="fg-customer-initial mx-auto mb-4" aria-hidden="true">{{ displayInitial }}</div>
              <!-- User info -->
              <div class="space-y-1">
                <h3 class="text-lg font-bold text-gray-900 truncate">{{ displayName }}</h3>
                <p class="text-sm text-gray-600 truncate">{{ displayEmail }}</p>
              </div>
            </div>
            
            <!-- Navigation Menu -->
            <nav class="space-y-2">
              <router-link 
                to="/account/overview" 
                class="flex items-center px-3 py-3 text-gray-700 rounded-xl hover:bg-gradient-to-r hover:from-blue-50 hover:to-purple-50 hover:text-blue-600 transition-colors duration-150 group"
                :class="{ 'bg-gradient-to-r from-blue-500 to-purple-600 text-white shadow-lg': $route.name === 'account-overview' }"
              >
                <div class="w-8 h-8 rounded-lg flex items-center justify-center mr-3 transition-colors duration-150"
                     :class="$route.name === 'account-overview' ? 'bg-white/20' : 'bg-blue-100 group-hover:bg-blue-200'">
                  <svg class="w-4 h-4" :class="$route.name === 'account-overview' ? 'text-white' : 'text-blue-600'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v4"></path>
                  </svg>
                </div>
                <div class="flex-1">
                  <div class="font-semibold text-sm">Tổng quan</div>
                  <div class="text-xs opacity-75">Thống kê tài khoản</div>
                </div>
                <svg v-if="$route.name === 'account-overview'" class="w-4 h-4 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7"></path>
                </svg>
              </router-link>
              
              <router-link 
                to="/account/purchase-history" 
                class="flex items-center px-3 py-3 text-gray-700 rounded-xl hover:bg-gradient-to-r hover:from-green-50 hover:to-emerald-50 hover:text-green-600 transition-colors duration-150 group"
                :class="{ 'bg-gradient-to-r from-green-500 to-emerald-600 text-white shadow-lg': $route.name === 'account-purchase-history' }"
              >
                <div class="w-8 h-8 rounded-lg flex items-center justify-center mr-3 transition-colors duration-150"
                     :class="$route.name === 'account-purchase-history' ? 'bg-white/20' : 'bg-green-100 group-hover:bg-green-200'">
                  <svg class="w-4 h-4" :class="$route.name === 'account-purchase-history' ? 'text-white' : 'text-green-600'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z"></path>
                  </svg>
                </div>
                <div class="flex-1">
                  <div class="font-semibold text-sm">Đơn hàng của tôi</div>
                  <div class="text-xs opacity-75">Đơn hàng đã đặt</div>
                </div>
                <svg v-if="$route.name === 'account-purchase-history'" class="w-4 h-4 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7"></path>
                </svg>
              </router-link>

              <router-link to="/account/notifications" class="flex items-center px-3 py-3 text-gray-700 rounded-xl hover:bg-blue-50 hover:text-blue-700 transition-colors group" :class="{ 'bg-blue-600 text-white shadow-lg': $route.name === 'account-notifications' }">
                <div class="w-8 h-8 rounded-lg flex items-center justify-center mr-3" :class="$route.name === 'account-notifications' ? 'bg-white/20' : 'bg-blue-100 group-hover:bg-blue-200'">
                  <svg class="w-4 h-4" :class="$route.name === 'account-notifications' ? 'text-white' : 'text-blue-700'" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 17h5l-1.4-1.4A2 2 0 0 1 18 14.2V11a6 6 0 0 0-4-5.7V5a2 2 0 0 0-4 0v.3A6 6 0 0 0 6 11v3.2a2 2 0 0 1-.6 1.4L4 17h5m6 0v1a3 3 0 1 1-6 0v-1m6 0H9"></path></svg>
                </div>
                <div class="flex-1"><div class="font-semibold text-sm">Thông báo tài khoản</div><div class="text-xs opacity-75">Đơn hàng và sản phẩm quan tâm</div></div>
              </router-link>

              <router-link to="/account/profile?tab=profile" custom v-slot="{ href, navigate }">
                <a :href="href" @click="navigate" class="flex items-center px-3 py-3 text-gray-700 rounded-xl hover:bg-gradient-to-r hover:from-purple-50 hover:to-pink-50 hover:text-purple-600 transition-colors duration-150 group" :class="{ 'router-link-active': isProfileActive, 'bg-gradient-to-r from-purple-500 to-pink-600 text-white shadow-lg': isProfileActive }">
                <div class="w-8 h-8 rounded-lg flex items-center justify-center mr-3 transition-colors duration-150"
                     :class="isProfileActive ? 'bg-white/20' : 'bg-purple-100 group-hover:bg-purple-200'">
                  <svg class="w-4 h-4" :class="isProfileActive ? 'text-white' : 'text-purple-600'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z"></path>
                  </svg>
                </div>
                <div class="flex-1">
                  <div class="font-semibold text-sm">Thông tin tài khoản</div>
                  <div class="text-xs opacity-75">Hồ sơ & địa chỉ</div>
                </div>
                <svg v-if="isProfileActive" class="w-4 h-4 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7"></path>
                </svg>
                </a>
              </router-link>

              <router-link to="/account/profile?tab=address" custom v-slot="{ href, navigate }">
                <a :href="href" @click="navigate" class="flex items-center px-3 py-3 text-gray-700 rounded-xl hover:bg-gradient-to-r hover:from-purple-50 hover:to-pink-50 hover:text-purple-600 transition-colors duration-150 group" :class="{ 'router-link-active': isAddressActive, 'bg-gradient-to-r from-purple-500 to-pink-600 text-white shadow-lg': isAddressActive }">
                <div class="w-8 h-8 rounded-lg flex items-center justify-center mr-3" :class="isAddressActive ? 'bg-white/20' : 'bg-purple-100 group-hover:bg-purple-200'">
                  <svg class="w-4 h-4" :class="isAddressActive ? 'text-white' : 'text-purple-600'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z"></path>
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z"></path>
                  </svg>
                </div>
                <div class="flex-1"><div class="font-semibold text-sm">Địa chỉ giao hàng</div><div class="text-xs opacity-75">Sổ địa chỉ đã lưu</div></div>
                </a>
              </router-link>
              
              <router-link 
                to="/account/feedback" 
                class="flex items-center px-3 py-3 text-gray-700 rounded-xl hover:bg-gradient-to-r hover:from-orange-50 hover:to-yellow-50 hover:text-orange-600 transition-colors duration-150 group"
                :class="{ 'bg-gradient-to-r from-orange-500 to-yellow-600 text-white shadow-lg': $route.name === 'account-feedback' }"
              >
                <div class="w-8 h-8 rounded-lg flex items-center justify-center mr-3 transition-colors duration-150"
                     :class="$route.name === 'account-feedback' ? 'bg-white/20' : 'bg-orange-100 group-hover:bg-orange-200'">
                  <svg class="w-4 h-4" :class="$route.name === 'account-feedback' ? 'text-white' : 'text-orange-600'" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z"></path>
                  </svg>
                </div>
                <div class="flex-1">
                  <div class="font-semibold text-sm">Góp ý - Phản hồi</div>
                  <div class="text-xs opacity-75">Hỗ trợ khách hàng</div>
                </div>
                <svg v-if="$route.name === 'account-feedback'" class="w-4 h-4 text-white" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7"></path>
                </svg>
              </router-link>
            </nav>
            
            <!-- Logout Button -->
            <div class="mt-6 pt-4 border-t border-gray-100">
              <button 
                @click="handleLogout"
                class="flex items-center w-full px-3 py-3 text-gray-700 rounded-xl hover:bg-gradient-to-r hover:from-red-50 hover:to-pink-50 hover:text-red-600 transition-colors duration-150 group"
              >
                <div class="w-8 h-8 rounded-lg bg-red-100 flex items-center justify-center mr-3 group-hover:bg-red-200 transition-colors duration-150">
                  <svg class="w-4 h-4 text-red-600" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1"></path>
                  </svg>
                </div>
                <div class="flex-1 text-left">
                  <div class="font-semibold text-sm">Đăng xuất</div>
                  <div class="text-xs opacity-75">Thoát tài khoản</div>
                </div>
              </button>
            </div>
          </div>
        </div>
        
        <!-- Main Content Area -->
        <div class="flex-1 min-w-0 fg-account-content">
            <div v-if="accountViewError" class="rounded-xl border border-red-200 bg-red-50 p-6 text-red-800" role="alert">
              <h2 class="text-lg font-bold">Không thể hiển thị trang tài khoản</h2>
              <p class="mt-2 text-sm">Đã xảy ra lỗi khi tải nội dung. Thông tin tài khoản của bạn chưa bị thay đổi.</p>
              <button
                type="button"
                class="mt-4 rounded-lg bg-red-600 px-4 py-2 font-semibold text-white hover:bg-red-700"
                @click="retryAccountView"
              >
                Thử tải lại
              </button>
            </div>
            <router-view v-else />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, onErrorCaptured, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import authService from '@/services/authService.js'
import { customerAPI } from '@/api/customerAPI.js'

const router = useRouter()
const route = useRoute()
const accountViewError = ref(false)
const isProfileActive = computed(() => route.name === 'account-profile' && route.query.tab !== 'address')
const isAddressActive = computed(() => route.name === 'account-profile' && route.query.tab === 'address')

watch(() => route.fullPath, () => {
  // Don't leave the account area stuck behind the fallback after a route change.
  if (accountViewError.value) accountViewError.value = false
})

onErrorCaptured((error, _instance, info) => {
  console.error('Lỗi khi hiển thị nội dung tài khoản:', info, error)
  accountViewError.value = true
  return false
})

const retryAccountView = () => {
  accountViewError.value = false
}

// User data
const currentUser = ref({
  isLoggedIn: false,
  username: '',
  email: '',
  fullName: '',
  role: ''
})

// Customer profile data
const customerProfile = ref({
  ten: '',
  email: '',
  soDienThoai: '',
  ma: ''
})

// Update user data from auth service
const updateUserData = () => {
  const user = authService.getUser()
  const isAuthenticated = authService.isAuthenticated()

  currentUser.value = {
    isLoggedIn: isAuthenticated,
    username: user?.username || '',
    email: user?.email || '',
    fullName: user?.username || user?.email || '',
    role: authService.getUserRole()
  }
}

// Load customer profile
const loadCustomerProfile = async () => {
  try {
    if (!authService.isAuthenticated()) {
      router.push('/auth')
      return
    }

    const response = await customerAPI.getProfile()
    if (response.success) {
      customerProfile.value = response.data
    }
  } catch (error) {
    console.error('Error loading customer profile:', error)
  }
}

// Display name computed
const displayName = computed(() => {
  if (customerProfile.value.ten) {
    return customerProfile.value.ten
  }
  return currentUser.value.fullName || currentUser.value.username || 'Khách hàng'
})

const displayInitial = computed(() => {
  const name = displayName.value.trim()
  return name ? name.charAt(0).toLocaleUpperCase('vi-VN') : 'K'
})

// Display email computed
const displayEmail = computed(() => {
  return customerProfile.value.email || currentUser.value.email || 'email@example.com'
})

const handleCustomerProfileUpdated = (event) => {
  if (event.detail) customerProfile.value = event.detail
  else loadCustomerProfile()
}

// Logout handler
const handleLogout = async () => {
  try {
    await authService.logout()
    router.push('/auth')
  } catch (error) {
    console.error('Logout error:', error)
    router.push('/auth')
  }
}

// Initialize on mount
onMounted(() => {
  updateUserData()
  loadCustomerProfile()
  window.addEventListener('customerProfileUpdated', handleCustomerProfileUpdated)
})

// Cleanup on unmount
onUnmounted(() => {
  window.removeEventListener('customerProfileUpdated', handleCustomerProfileUpdated)
})
</script>

<style scoped>
/* Custom scrollbar for sidebar */
.sidebar-scroll::-webkit-scrollbar {
  width: 4px;
}

.sidebar-scroll::-webkit-scrollbar-track {
  background: transparent;
}

.sidebar-scroll::-webkit-scrollbar-thumb {
  background: rgba(156, 163, 175, 0.3);
  border-radius: 2px;
}

.sidebar-scroll::-webkit-scrollbar-thumb:hover {
  background: rgba(156, 163, 175, 0.5);
}

/* Enhanced backdrop blur support */
@supports (backdrop-filter: blur(12px)) {
  .backdrop-blur-sm {
    backdrop-filter: blur(12px);
  }
}

/* Mobile responsive adjustments */
@media (max-width: 1024px) {
  .lg\:w-80 {
    width: 100%;
  }
  
  .sticky {
    position: relative;
  }
}

/* Gradient text effect for active items */
.gradient-text {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

/* Enhanced shadow effects */
.shadow-xl {
  box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1), 0 10px 10px -5px rgba(0, 0, 0, 0.04);
}

/* Hover glow effect */
.hover-glow:hover {
  box-shadow: 0 0 20px rgba(59, 130, 246, 0.3);
}
</style>
