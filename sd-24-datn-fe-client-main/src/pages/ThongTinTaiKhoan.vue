<template>
  <div class="st-page fg-profile-page">
    <!-- Header -->
    <header class="st-head">
      <span class="st-head__jersey" aria-hidden="true">07</span>
      <div class="st-container st-head__inner">
        <div class="st-eyebrow">
          <span class="st-eyebrow__bar"></span>
        <span>Tài khoản STRIKER</span>
        </div>
        <h1 class="st-display">{{ activeTab === 'addresses' ? 'Địa chỉ giao hàng' : 'Thông tin cá nhân' }}</h1>
        <p class="st-lead">{{ activeTab === 'addresses' ? 'Quản lý, thêm hoặc cập nhật địa chỉ nhận hàng của bạn.' : 'Quản lý thông tin cá nhân và địa chỉ giao hàng của bạn một cách dễ dàng và an toàn.' }}</p>
      </div>
    </header>

    <div class="st-container st-body">
      <!-- Authentication Required Message -->
      <div v-if="!customerAPI.isAuthenticated()" class="st-empty">
        <svg class="st-empty__icon" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z"></path>
        </svg>
        <h3 class="st-empty__title">Cần đăng nhập</h3>
        <p class="st-empty__hint">Bạn cần đăng nhập để xem thông tin tài khoản và quản lý địa chỉ.</p>
        <router-link to="/auth" class="st-btn st-btn--primary">Đăng nhập ngay</router-link>
      </div>

      <!-- Error Message -->
      <div v-if="error && customerAPI.isAuthenticated()" class="st-alert" role="alert">
        <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4m0 4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"></path>
        </svg>
        <p>{{ error }}</p>
      </div>

      <!-- Loading State -->
      <div v-if="loading" class="st-loading">
        <span class="st-spinner" aria-hidden="true"></span>
        <p>Đang tải thông tin...</p>
      </div>

      <!-- Tab Navigation -->
      <div v-else-if="customerAPI.isAuthenticated()" class="st-tabbar">
        <button
          @click="selectAccountTab('personal')"
          :class="['st-tab', { 'is-active': activeTab === 'personal' }]"
        >
          <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z"></path>
          </svg>
          Thông tin cá nhân
        </button>
        <button
          @click="selectAccountTab('addresses')"
          :class="['st-tab', { 'is-active': activeTab === 'addresses' }]"
        >
          <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z"></path>
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z"></path>
          </svg>
          Sổ địa chỉ
        </button>
      </div>

      <!-- Personal Information Tab -->
      <div v-if="activeTab === 'personal' && customerAPI.isAuthenticated()" class="st-panel">
        <form @submit.prevent="updatePersonalInfo" class="st-form-stack">
          <!-- Personal Info Form -->
          <div class="st-form-stack">
            <div class="st-block">
              <h4 class="st-block__title">
                <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z"></path>
                </svg>
                Thông tin cơ bản
              </h4>
              <div class="st-form__grid fg-profile-fields">
                <div class="st-form__field">
                  <label class="st-label">Số điện thoại *</label>
                  <input v-model.trim="personalInfo.phoneNumber" type="tel" inputmode="numeric" autocomplete="tel" maxlength="10" required pattern="0[0-9]{9}" class="st-input" placeholder="0901234567">
                </div>
                <div class="st-form__field">
                  <label class="st-label">Họ và tên *</label>
                  <input v-model="personalInfo.fullName" type="text" required class="st-input" placeholder="Nhập họ và tên đầy đủ">
                </div>
                <div class="st-form__field fg-profile-field--wide">
                  <label class="st-label">Email *</label>
                  <input v-model="personalInfo.email" type="email" required class="st-input" placeholder="example@email.com">
                </div>
                <div class="st-form__field">
                  <label class="st-label">Ngày sinh</label>
                  <input v-model="personalInfo.birthDate" type="date" class="st-input">
                </div>
                <div class="st-form__field">
                  <label class="st-label">Giới tính</label>
                  <select v-model="personalInfo.gender" class="st-select">
                    <option value="">Chọn giới tính</option>
                    <option value="male">Nam</option>
                    <option value="female">Nữ</option>
                    <option value="other">Khác</option>
                  </select>
                </div>
                <div class="st-form__field fg-profile-field--wide">
                  <label class="st-label">Số CCCD/CMND</label>
                  <input v-model="personalInfo.cccd" type="text" maxlength="12" pattern="[0-9]*" @input="validateCCCD" class="st-input" placeholder="Nhập số CCCD/CMND">
                  <p class="st-form__hint">Nhập 9-12 số của CCCD hoặc CMND</p>
                </div>
              </div>
            </div>

          </div>

          <!-- Submit Button -->
          <div class="st-form__actions">
            <button type="button" class="st-btn" :disabled="loading" @click="loadCustomerProfile">
              <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15"></path>
              </svg>
              Tải lại dữ liệu đã lưu
            </button>
            <button type="submit" :disabled="loading" class="st-btn st-btn--primary">
              <span v-if="loading">Đang cập nhật...</span>
              <span v-else>Cập nhật thông tin</span>
            </button>
          </div>
        </form>
      </div>

      <!-- Address Book Tab -->
      <div v-if="activeTab === 'addresses' && customerAPI.isAuthenticated()" class="st-panel">
        <div class="st-panel__head">
          <div>
            <h3 class="st-panel__title">Sổ địa chỉ</h3>
            <p class="st-panel__sub">Quản lý địa chỉ giao hàng của bạn</p>
          </div>
          <button @click="openAddAddressModal" class="st-btn st-btn--primary">
            <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 4v16m8-8H4"></path>
            </svg>
            Thêm địa chỉ mới
          </button>
        </div>

        <!-- Address Carousel -->
        <div v-if="addresses.length > 0" class="st-carousel">
          <div class="st-carousel__viewport">
            <div class="st-carousel__track" :style="{ transform: `translateX(-${currentAddressIndex * 100}%)` }">
              <div v-for="(address, index) in addresses" :key="address.id" class="st-carousel__slide">
                <div class="st-address-card">
                  <div class="st-address-card__head">
                    <div class="st-address-icon">
                      <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z"></path>
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z"></path>
                      </svg>
                    </div>
                    <div>
                      <h4 class="st-address-card__name">{{ address.name }}</h4>
                      <div class="st-address-card__meta">
                        <span v-if="address.isDefault" class="st-badge st-badge--done">Mặc định</span>
                        <span class="st-address-card__count">Địa chỉ {{ index + 1 }} / {{ addresses.length }}</span>
                      </div>
                    </div>
                  </div>

                  <div class="st-address-card__body">
                    <p class="st-address-card__line">
                      <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 5a2 2 0 012-2h3.28a1 1 0 01.948.684l1.498 4.493a1 1 0 01-.502 1.21l-2.257 1.13a11.042 11.042 0 005.516 5.516l1.13-2.257a1 1 0 011.21-.502l4.493 1.498a1 1 0 01.684.949V19a2 2 0 01-2 2h-1C9.716 21 3 14.284 3 6V5z"></path>
                      </svg>
                      {{ address.phoneNumber }}
                    </p>
                    <p class="st-address-card__line">
                      <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z"></path>
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z"></path>
                      </svg>
                      <span>{{ address.fullAddress }}</span>
                    </p>
                  </div>

                  <div class="st-address-card__actions">
                    <button @click="editAddress(address)" class="st-chip st-chip--cobalt">Sửa</button>
                    <button v-if="!address.isDefault" @click="setDefaultAddress(address.id)" class="st-chip st-chip--done">Đặt mặc định</button>
                    <button v-if="addresses.length > 1" @click="deleteAddress(address.id)" class="st-chip st-chip--danger">Xóa</button>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- Carousel Navigation -->
          <div class="st-carousel__nav">
            <button @click="previousAddress" :disabled="currentAddressIndex === 0" class="st-nav-btn">
              <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 19l-7-7 7-7"></path>
              </svg>
            </button>

            <div class="st-dots">
              <button
                v-for="(address, index) in addresses"
                :key="index"
                @click="currentAddressIndex = index"
                :class="['st-dot', { 'is-active': index === currentAddressIndex }]"
              ></button>
            </div>

            <button @click="nextAddress" :disabled="currentAddressIndex === addresses.length - 1" class="st-nav-btn">
              <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7"></path>
              </svg>
            </button>
          </div>
        </div>

        <!-- Empty State -->
        <div v-else class="st-empty">
          <svg class="st-empty__icon" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z"></path>
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z"></path>
          </svg>
          <h3 class="st-empty__title">Chưa có địa chỉ nào</h3>
          <p class="st-empty__hint">Thêm địa chỉ để việc đặt hàng trở nên thuận tiện hơn</p>
          <button @click="openAddAddressModal" class="st-btn st-btn--primary">Thêm địa chỉ đầu tiên</button>
        </div>
      </div>

      <!-- Add/Edit Address Modal -->
      <Transition name="store-modal">
      <div v-if="showAddAddressModal || editingAddress" class="st-modal-overlay" @click.self="closeAddressModal">
        <div class="st-modal">
          <div class="st-modal__head">
            <div>
              <h3 class="st-modal__title">{{ editingAddress ? 'Sửa địa chỉ' : 'Thêm địa chỉ mới' }}</h3>
              <p class="st-modal__sub">Vui lòng điền đầy đủ thông tin để giao hàng chính xác</p>
            </div>
            <button @click="closeAddressModal" class="st-modal__close">
              <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"></path>
              </svg>
            </button>
          </div>

          <form @submit.prevent="saveAddress" class="st-form-stack">
            <div class="st-block">
              <h4 class="st-block__title">
                <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z"></path>
                </svg>
                Thông tin người nhận
              </h4>
              <div class="st-form__grid">
                <div class="st-form__field">
                  <label class="st-label">Họ và tên *</label>
                  <input v-model="addressForm.tenNguoiNhan" type="text" required class="st-input" placeholder="Nhập họ và tên người nhận">
                </div>
                <div class="st-form__field">
                  <label class="st-label">Số điện thoại *</label>
                  <input v-model="addressForm.soDienThoai" type="tel" required pattern="0[0-9]{9}" maxlength="10" class="st-input" placeholder="Nhập số điện thoại (10 số)">
                </div>
              </div>
            </div>

            <div class="st-block">
              <h4 class="st-block__title">
                <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z"></path>
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z"></path>
                </svg>
                Địa chỉ giao hàng
              </h4>
              
              <!-- ĐÃ SỬA: Bỏ Quận/Huyện, chuyển thành 2 cột Select -->
              <div class="st-form__grid">
                <div class="st-form__field">
                  <label class="st-label">Tỉnh/Thành phố *</label>
                  <select v-model="addressForm.thanhPho" @change="handleProvinceChange" required class="st-select">
                    <option value="" disabled>Chọn Tỉnh/Thành phố</option>
                    <option v-for="p in provinces" :key="p.code" :value="p.name">{{ p.name }}</option>
                  </select>
                </div>
                <div class="st-form__field">
                  <label class="st-label">Phường/Xã *</label>
                  <select v-model="addressForm.phuong" required class="st-select" :disabled="!addressForm.thanhPho">
                    <option value="" disabled>Chọn Phường/Xã</option>
                    <option v-for="w in wards" :key="w.code" :value="w.name">{{ w.name }}</option>
                  </select>
                </div>
              </div>
              
              <div class="st-form__field" style="margin-top: 1.25rem;">
                <label class="st-label">Địa chỉ cụ thể *</label>
                <textarea v-model="addressForm.diaChiCuThe" required rows="3" class="st-input st-textarea" placeholder="Số nhà, tên đường, hẻm... (VD: 123 Nguyễn Huệ, Hẻm 45)"></textarea>
              </div>
            </div>

            <div class="st-block">
              <div class="st-checkbox-row">
                <div class="st-checkbox-row__left">
                  <input v-model="isDefaultChecked" type="checkbox" id="defaultAddress" class="st-checkbox">
                  <div>
                    <label for="defaultAddress" class="st-checkbox-row__label">Đặt làm địa chỉ mặc định</label>
                    <span class="st-checkbox-row__hint">
                      {{ isDefaultChecked ? 'Địa chỉ này sẽ được đặt làm mặc định' : 'Địa chỉ mặc định sẽ được chọn tự động khi đặt hàng' }}
                    </span>
                  </div>
                </div>
                <span v-if="isDefaultChecked" class="st-badge st-badge--done">Mặc định</span>
                <span v-else class="st-badge">Thường</span>
              </div>
            </div>

            <div class="st-modal__actions">
              <button type="button" @click="closeAddressModal" class="st-btn">Hủy bỏ</button>
              <button type="submit" :disabled="loading" class="st-btn st-btn--primary">
                <span v-if="loading">Đang lưu...</span>
                <span v-else>{{ editingAddress ? 'Cập nhật địa chỉ' : 'Thêm địa chỉ' }}</span>
              </button>
            </div>
          </form>
        </div>
      </div>
      </Transition>
    </div>
  </div>

  <!-- Toast Notification -->
  <NotificationToast
    v-if="showToast"
    :message="toastMessage"
    :type="toastType"
    :title="toastType === 'success' ? 'Thành công' : 'Thông báo'"
    @close="closeToast"
  />
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { customerAPI } from '@/api/customerAPI'
import NotificationToast from '@/components/NotificationToast.vue'
import { useConfirm } from '@/composables/useConfirm.js'
import { useModalBehavior } from '@/composables/useModalBehavior.js'
import axios from 'axios' // BỔ SUNG: Dùng để gọi API Tỉnh/Phường

const { confirm: hoiXacNhan } = useConfirm()

const route = useRoute()
const router = useRouter()
const activeTab = computed(() => route.query.tab === 'address' ? 'addresses' : 'personal')
const selectAccountTab = (tab) => {
  const isAddress = tab === 'addresses'
  router.replace({
    name: 'account-profile',
    query: { tab: isAddress ? 'address' : 'profile' }
  })
}
const showAddAddressModal = ref(false)
const editingAddress = ref(null)
const currentAddressIndex = ref(0)
const loading = ref(false)
const error = ref('')

// Toast notification
const showToast = ref(false)
const toastMessage = ref('')
const toastType = ref('success')

// Show notification function
const showNotification = (message, type = 'success') => {
  toastMessage.value = message
  toastType.value = type
  showToast.value = true

  setTimeout(() => {
    showToast.value = false
  }, 3000)
}

// Personal Information
const personalInfo = reactive({
  fullName: '',
  email: '',
  phoneNumber: '',
  birthDate: '',
  gender: '',
  cccd: '',
  customerCode: ''
})

// Addresses
const addresses = ref([])

// ĐÃ SỬA: Form địa chỉ bỏ trường 'quan'
const addressForm = reactive({
  tenNguoiNhan: '',
  soDienThoai: '',
  thanhPho: '',
  phuong: '',
  diaChiCuThe: '',
  macDinh: false
})

// BỔ SUNG: Biến lưu danh sách Tỉnh/Thành và Phường/Xã
const PROVINCE_API = 'https://provinces.open-api.vn/api/v2'
const provinces = ref([])
const wards = ref([])

// Debug computed property for checkbox
const isDefaultChecked = computed({
  get() {
    return addressForm.macDinh
  },
  set(value) {
    addressForm.macDinh = value
  }
})

const closeToast = () => {
  showToast.value = false
}

const getCustomerRequestError = (err) => err.response?.data?.message || err.message || 'Vui lòng thử lại sau'

// Load customer profile data
const loadCustomerProfile = async () => {
  try {
    loading.value = true
    const response = await customerAPI.getProfile()

    if (response.success) {
      const profile = response.data
      personalInfo.fullName = profile.ten || ''
      personalInfo.email = profile.email || ''
      personalInfo.phoneNumber = profile.soDienThoai || ''
      personalInfo.birthDate = profile.ngaySinh || ''
      personalInfo.gender = profile.gioiTinh === 1 ? 'male' : profile.gioiTinh === 0 ? 'female' : profile.gioiTinh === 2 ? 'other' : ''
      personalInfo.cccd = profile.cccd || ''
      personalInfo.customerCode = profile.ma || ''
    } else {
      error.value = response.message || 'Không thể tải thông tin khách hàng'
    }
  } catch (err) {
    error.value = 'Không thể tải thông tin khách hàng: ' + getCustomerRequestError(err)
    console.error('Error loading customer profile:', err)
  } finally {
    loading.value = false
  }
}

// ĐÃ SỬA: Hàm load danh sách địa chỉ
const loadCustomerAddresses = async () => {
  try {
    const response = await customerAPI.getAddresses()

    if (response.success) {
      addresses.value = response.data.map(addr => {
        // Kiểm tra nếu 'quan' là chuỗi "null" thì đổi thành rỗng để không bị hiển thị chữ null
        const quanHienThi = (addr.quan === "null" || !addr.quan) ? '' : addr.quan;
        
        return {
          id: addr.id,
          // Ưu tiên lấy tên/SĐT lưu trong địa chỉ, nếu không có mới lấy của khách hàng
          name: addr.tenNguoiNhan || addr.tenKhachHang,
          phoneNumber: addr.soDienThoai || addr.soDienThoaiKhachHang,
          // Dùng filter(Boolean) để tự động bỏ qua các trường bị rỗng
          fullAddress: [addr.diaChiCuThe, addr.phuong, quanHienThi, addr.thanhPho].filter(Boolean).join(', '),
          isDefault: addr.macDinh,
          thanhPho: addr.thanhPho,
          quan: quanHienThi,
          phuong: addr.phuong,
          diaChiCuThe: addr.diaChiCuThe
        }
      })
    } else {
      error.value = response.message || 'Không thể tải danh sách địa chỉ'
    }
  } catch (err) {
    error.value = 'Không thể tải danh sách địa chỉ: ' + getCustomerRequestError(err)
    console.error('Error loading addresses:', err)
  }
}

// BỔ SUNG: Hàm load danh sách Tỉnh/Thành phố
const fetchProvinces = async () => {
  try {
    const res = await axios.get(`${PROVINCE_API}/p/`)
    provinces.value = res.data
  } catch (err) {
    console.error('Lỗi khi tải tỉnh thành:', err)
  }
}

// BỔ SUNG: Xử lý khi thay đổi Tỉnh/Thành phố -> Load Phường/Xã
const handleProvinceChange = async () => {
  addressForm.phuong = ''; // Reset phường
  wards.value = [];
  
  if (!addressForm.thanhPho) return;
  
  const selectedProvince = provinces.value.find(p => p.name === addressForm.thanhPho);
  if (selectedProvince) {
    try {
      const res = await axios.get(`${PROVINCE_API}/p/${selectedProvince.code}?depth=2`);
      wards.value = res.data.wards || [];
    } catch (err) {
      console.error('Lỗi khi tải phường xã:', err);
    }
  }
};

// Initialize data
onMounted(async () => {
  try {
    error.value = ''

    if (!customerAPI.isAuthenticated()) {
      error.value = 'Bạn cần đăng nhập để xem thông tin tài khoản'
      return
    }

    // Chạy song song: Load profile, Load danh sách địa chỉ, Load Tỉnh/Thành phố
    await Promise.all([
      loadCustomerProfile(),
      loadCustomerAddresses(),
      fetchProvinces()
    ])
  } catch (err) {
    console.error('Error initializing customer data:', err)
    error.value = 'Có lỗi xảy ra khi tải dữ liệu: ' + err.message
  }
})

// Carousel Navigation Functions
const nextAddress = () => {
  if (currentAddressIndex.value < addresses.value.length - 1) {
    currentAddressIndex.value++
  }
}

const previousAddress = () => {
  if (currentAddressIndex.value > 0) {
    currentAddressIndex.value--
  }
}

// Validate CCCD input - only allow numbers
const validateCCCD = (event) => {
  const value = event.target.value
  const numericValue = value.replace(/[^0-9]/g, '')
  personalInfo.cccd = numericValue
}

const updatePersonalInfo = async () => {
  if (!(await hoiXacNhan({ title: 'Lưu thông tin cá nhân?', confirmText: 'Lưu' }))) return
  try {
    loading.value = true

    if (!personalInfo.fullName.trim()) {
      showNotification('Vui lòng nhập họ và tên', 'error')
      return
    }
    if (!/^0\d{9}$/.test(personalInfo.phoneNumber.trim())) {
      showNotification('Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0', 'error')
      return
    }
    if (personalInfo.cccd && (personalInfo.cccd.length < 9 || personalInfo.cccd.length > 12)) {
      showNotification('Số CCCD/CMND phải có từ 9-12 chữ số', 'error')
      return
    }

    const response = await customerAPI.updateProfile({
      ten: personalInfo.fullName.trim(),
      email: personalInfo.email.trim(),
      soDienThoai: personalInfo.phoneNumber.trim(),
      ngaySinh: personalInfo.birthDate || null,
      gioiTinh: personalInfo.gender === 'male' ? 1 : personalInfo.gender === 'female' ? 0 : personalInfo.gender === 'other' ? 2 : null,
      cccd: personalInfo.cccd.trim() || null
    })
    if (!response?.success || !response.data) {
      throw new Error(response?.message || 'Máy chủ chưa xác nhận lưu thông tin.')
    }

    const savedProfile = response.data
    personalInfo.fullName = savedProfile.ten || ''
    personalInfo.email = savedProfile.email || ''
    personalInfo.phoneNumber = savedProfile.soDienThoai || ''
    personalInfo.birthDate = savedProfile.ngaySinh || ''
    personalInfo.gender = savedProfile.gioiTinh === 1 ? 'male' : savedProfile.gioiTinh === 0 ? 'female' : savedProfile.gioiTinh === 2 ? 'other' : ''
    personalInfo.cccd = savedProfile.cccd || ''
    window.dispatchEvent(new CustomEvent('customerProfileUpdated', { detail: savedProfile }))
    showNotification('Thông tin cá nhân đã được cập nhật thành công!', 'success')
  } catch (err) {
    const message = err.response?.data?.message || err.message || 'Vui lòng thử lại sau.'
    showNotification('Không thể cập nhật thông tin: ' + message, 'error')
  } finally {
    loading.value = false
  }
}

// ĐÃ SỬA: Hàm editAddress cần load lại danh sách phường/xã tương ứng
const editAddress = async (address) => {
  editingAddress.value = address
  addressForm.tenNguoiNhan = address.name
  addressForm.soDienThoai = address.phoneNumber
  addressForm.thanhPho = address.thanhPho
  addressForm.phuong = address.phuong
  addressForm.diaChiCuThe = address.diaChiCuThe
  addressForm.macDinh = address.isDefault
  
  // Load lại danh sách phường xã cho tỉnh này
  await handleProvinceChange();
  // Gán lại phường sau khi API load xong
  addressForm.phuong = address.phuong;
}

const closeAddressModal = () => {
  showAddAddressModal.value = false
  editingAddress.value = null
  // Reset form
  Object.assign(addressForm, {
    tenNguoiNhan: '',
    soDienThoai: '',
    thanhPho: '',
    phuong: '',
    diaChiCuThe: '',
    macDinh: false
  })
  wards.value = []; // Reset danh sách phường
}

useModalBehavior(computed(() => showAddAddressModal.value || Boolean(editingAddress.value)), closeAddressModal)

const openAddAddressModal = () => {
  editingAddress.value = null
  Object.assign(addressForm, {
    tenNguoiNhan: personalInfo.fullName || '',
    soDienThoai: personalInfo.phoneNumber || '',
    thanhPho: '',
    phuong: '',
    diaChiCuThe: '',
    // Luôn có một địa chỉ mặc định ngay từ lần thêm đầu tiên.
    macDinh: addresses.value.length === 0
  })
  wards.value = []
  showAddAddressModal.value = true
}

const saveAddress = async () => {
  // Validate cơ bản
  if (!addressForm.thanhPho || !addressForm.phuong) {
    showNotification('Vui lòng chọn đầy đủ Tỉnh/Thành phố và Phường/Xã', 'error');
    return;
  }
  if (!/^0\d{9}$/.test(addressForm.soDienThoai.trim())) {
    showNotification('Số điện thoại người nhận phải gồm đúng 10 chữ số và bắt đầu bằng 0', 'error');
    return;
  }
  if (!addressForm.diaChiCuThe.trim() || addressForm.diaChiCuThe.trim().length < 5) {
    showNotification('Địa chỉ cụ thể cần có ít nhất 5 ký tự', 'error');
    return;
  }

  const fullAddrText = `${addressForm.diaChiCuThe}, ${addressForm.phuong}, ${addressForm.thanhPho}`;

  const ok = await hoiXacNhan({
    title: editingAddress.value ? 'Lưu thay đổi địa chỉ?' : 'Thêm địa chỉ mới?',
    details: [fullAddrText],
    confirmText: 'Lưu'
  })
  if (!ok) return
  try {
    loading.value = true

    // Payload gửi xuống Backend. 
    // LƯU Ý: Backend của bạn nếu bắt buộc trường 'quan' (không được null), ta truyền chuỗi rỗng '' để tránh lỗi SQL
    const payload = {
      tenNguoiNhan: addressForm.tenNguoiNhan,
      soDienThoai: addressForm.soDienThoai,
      thanhPho: addressForm.thanhPho,
      phuong: addressForm.phuong,
      // Schema hiện tại của dia_chi_khach_hang đặt quan NOT NULL dù UI dùng địa chỉ 2 cấp.
      quan: '',
      diaChiCuThe: addressForm.diaChiCuThe,
      macDinh: addressForm.macDinh
    }

    if (editingAddress.value) {
      const response = await customerAPI.updateAddress(editingAddress.value.id, payload)
      if (response.success) {
        await loadCustomerAddresses()
        closeAddressModal()
        showNotification('Địa chỉ đã được cập nhật thành công!', 'success')
      } else {
        showNotification('Không thể cập nhật địa chỉ. Vui lòng thử lại!', 'error')
      }
    } else {
      const response = await customerAPI.addAddress(payload)
      if (response.success) {
        await loadCustomerAddresses()
        closeAddressModal()
        showNotification('Địa chỉ đã được thêm thành công!', 'success')
      } else {
        showNotification('Không thể thêm địa chỉ. Vui lòng thử lại!', 'error')
      }
    }
  } catch (err) {
    const message = err.response?.data?.message || err.response?.data || err.message
    error.value = 'Không thể lưu địa chỉ: ' + message
    showNotification('Có lỗi xảy ra khi lưu địa chỉ: ' + message, 'error')
    console.error('Error saving address:', err)
  } finally {
    loading.value = false
  }
}

const setDefaultAddress = async (addressId) => {
  if (!(await hoiXacNhan({ title: 'Đặt làm địa chỉ mặc định?', message: 'Địa chỉ này sẽ được điền sẵn khi bạn thanh toán.', confirmText: 'Đặt mặc định' }))) return
  try {
    const response = await customerAPI.setDefaultAddress(addressId)
    if (response.success) {
      await loadCustomerAddresses()
      showNotification('Đã đặt làm địa chỉ mặc định!', 'success')
    } else {
      showNotification('Không thể đặt địa chỉ mặc định. Vui lòng thử lại!', 'error')
    }
  } catch (err) {
    error.value = 'Không thể đặt địa chỉ mặc định: ' + err.message
    showNotification('Có lỗi xảy ra khi đặt địa chỉ mặc định: ' + err.message, 'error')
    console.error('Error setting default address:', err)
  }
}

const deleteAddress = async (addressId) => {
  if (await hoiXacNhan({ title: 'Xóa địa chỉ này?', confirmText: 'Xóa', tone: 'danger' })) {
    try {
      const response = await customerAPI.deleteAddress(addressId)
      if (response.success) {
        await loadCustomerAddresses()
        showNotification('Địa chỉ đã được xóa thành công!', 'success')

        if (currentAddressIndex.value >= addresses.value.length && addresses.value.length > 0) {
          currentAddressIndex.value = addresses.value.length - 1
        }
      } else {
        showNotification('Không thể xóa địa chỉ. Vui lòng thử lại!', 'error')
      }
    } catch (err) {
      error.value = 'Không thể xóa địa chỉ: ' + err.message
      showNotification('Có lỗi xảy ra khi xóa địa chỉ: ' + err.message, 'error')
      console.error('Error deleting address:', err)
    }
  }
}
</script>

<style scoped>
/* Phông chữ giao diện được nạp dùng chung từ index.html. */

.st-page {
  --ink: #1c1917;
  --strike: #a8372a;
  --cobalt: #a8372a;
  --chalk: #ffffff;
  --mist: #f5f5f4;
  --line: #e7e5e4;
  --steel: #78716c;
  --slate: #57534e;
  --done: #0f7a3d;
  min-height: 100vh;
  background: var(--mist);
}

.st-container {
  width: 100%;
  max-width: 1100px;
  margin: 0 auto;
  padding: 0 1.25rem;
}

/* ===== Header ===== */
.st-head {
  position: relative;
  overflow: hidden;
  background: var(--ink);
  background-image: repeating-linear-gradient(115deg, rgba(255, 255, 255, 0.022) 0 2px, transparent 2px 74px);
  padding: 3rem 0 2.5rem;
}

.st-head__jersey {
  position: absolute;
  top: 50%;
  right: 3rem;
  transform: translateY(-50%);
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 800;
  font-size: clamp(7rem, 16vw, 13rem);
  line-height: 0.8;
  color: transparent;
  -webkit-text-stroke: 2px rgba(255, 255, 255, 0.08);
  pointer-events: none;
  user-select: none;
}

.st-head__inner { position: relative; z-index: 1; }

.st-eyebrow {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 0.8rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.85rem;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: var(--strike);
}

.st-eyebrow__bar { width: 2.5rem; height: 3px; background: var(--strike); }

.st-display {
  font-family: 'Playfair Display', Georgia, serif;
  font-weight: 600;
  font-size: clamp(2.25rem, 5vw, 3.5rem);
  line-height: 1.05;
  text-transform: uppercase;
  color: var(--chalk);
  margin: 0 0 0.6rem;
}

.st-lead { font-family: 'Be Vietnam Pro', sans-serif; font-size: 1rem; color: var(--steel); margin: 0; max-width: 34rem; }

/* ===== Body ===== */
.st-body { padding: 2.5rem 1.25rem 4rem; display: flex; flex-direction: column; gap: 1.5rem; }

/* Alerts */
.st-alert {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  background: #f8efec;
  border-left: 4px solid var(--strike);
  padding: 0.9rem 1.1rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.92rem;
  color: #9a2410;
}
.st-alert svg { width: 1.25rem; height: 1.25rem; flex-shrink: 0; }
.st-alert p { margin: 0; }

.st-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1rem;
  padding: 3.5rem 1rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  color: var(--slate);
}
.st-spinner {
  width: 2.5rem; height: 2.5rem;
  border: 3px solid var(--line);
  border-top-color: var(--strike);
  border-radius: 50%;
  animation: st-spin 0.8s linear infinite;
}
@keyframes st-spin { to { transform: rotate(360deg); } }

/* Tabs */
.st-tabbar { display: flex; background: var(--chalk); border: 1px solid var(--line); }
.st-tab {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.6rem;
  padding: 1.1rem 1.5rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.95rem;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--slate);
  background: transparent;
  border: none;
  cursor: pointer;
  transition: all 0.2s ease;
}
.st-tab svg { width: 1.3rem; height: 1.3rem; }
.st-tab:hover { color: var(--ink); background: var(--mist); }
.st-tab.is-active { background: var(--ink); color: var(--chalk); }

/* Panel */
.st-panel { background: var(--chalk); border: 1px solid var(--line); padding: 2rem 1.75rem; }
.st-panel__head { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 1rem; margin-bottom: 1.75rem; }
.st-panel__title { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 800; font-size: 1.5rem; text-transform: uppercase; color: var(--ink); margin: 0 0 0.2rem; }
.st-panel__sub { font-family: 'Be Vietnam Pro', sans-serif; color: var(--slate); margin: 0; font-size: 0.9rem; }

.st-form-stack { display: flex; flex-direction: column; gap: 1.75rem; }

/* Avatar block */
.st-avatar-block { background: var(--mist); padding: 1.75rem; }
.st-avatar-block__row { display: flex; flex-wrap: wrap; align-items: center; gap: 1.75rem; }
.st-avatar-wrap { position: relative; flex-shrink: 0; }
.st-avatar-ring { width: 7rem; height: 7rem; border-radius: 50%; padding: 3px; background: var(--ink); }
.st-avatar-img { width: 100%; height: 100%; border-radius: 50%; object-fit: cover; background: var(--chalk); }
.st-avatar-edit {
  position: absolute;
  bottom: -0.2rem; right: -0.2rem;
  width: 2.4rem; height: 2.4rem;
  display: grid; place-items: center;
  background: var(--strike);
  color: var(--chalk);
  border: 3px solid var(--chalk);
  border-radius: 50%;
  cursor: pointer;
}
.st-avatar-edit svg { width: 1.1rem; height: 1.1rem; }
.st-avatar-block__info { flex: 1; min-width: 15rem; }
.st-block__title {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 1.15rem;
  letter-spacing: 0.02em;
  text-transform: uppercase;
  color: var(--ink);
  margin: 0 0 0.6rem;
}
.st-block__title svg { width: 1.3rem; height: 1.3rem; color: var(--strike); flex-shrink: 0; }
.st-block__desc { font-family: 'Be Vietnam Pro', sans-serif; color: var(--slate); margin: 0 0 0.9rem; }
.st-tags { display: flex; flex-wrap: wrap; gap: 0.5rem; }
.st-tag { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.8rem; font-weight: 600; padding: 0.35rem 0.85rem; background: var(--chalk); border: 1px solid var(--line); color: var(--slate); border-radius: 999px; }
.st-tag--cobalt { color: var(--cobalt); border-color: var(--cobalt); }
.st-tag--done { color: var(--done); border-color: var(--done); }

/* Block (generic section) */
.st-block { background: var(--mist); padding: 1.75rem; }
.st-block--status { background: #eafbf1; }

.st-form__grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(15rem, 1fr)); gap: 1.5rem; margin-bottom: 1.25rem; }
.st-form__grid--3 { grid-template-columns: repeat(auto-fit, minmax(11rem, 1fr)); } /* Giữ lại class này phòng trường hợp dùng chỗ khác */
.st-form__grid:last-child { margin-bottom: 0; }
.st-form__col { display: flex; flex-direction: column; gap: 1.25rem; }
.st-form__field { display: flex; flex-direction: column; gap: 0.5rem; }

.st-label { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.8rem; letter-spacing: 0.06em; text-transform: uppercase; color: var(--slate); }

.st-input, .st-select {
  width: 100%;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-size: 0.92rem;
  color: var(--ink);
  background: var(--chalk);
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 0.75rem 0.9rem;
}
.st-textarea { resize: vertical; }
.st-input:focus, .st-select:focus { outline: none; border-color: var(--strike); }
.st-form__hint { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.78rem; color: var(--steel); margin: 0.35rem 0 0; }
.st-form__actions { display: flex; justify-content: flex-end; gap: 0.75rem; }

/* Status row */
.st-status-row { display: flex; align-items: center; justify-content: space-between; gap: 1rem; background: var(--chalk); border: 1px solid rgba(15,122,61,0.25); padding: 1.25rem 1.5rem; }
.st-status-row__left { display: flex; align-items: center; gap: 1rem; }
.st-status-icon { width: 2.75rem; height: 2.75rem; display: grid; place-items: center; background: var(--done); color: var(--chalk); border-radius: 50%; }
.st-status-icon svg { width: 1.3rem; height: 1.3rem; }
.st-status-row__title { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; color: var(--ink); margin: 0 0 0.15rem; }
.st-status-row__desc { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.85rem; color: var(--slate); margin: 0; }

.st-badge {
  display: inline-flex;
  align-items: center;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.75rem;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  padding: 0.35rem 0.85rem;
  background: var(--mist);
  color: var(--slate);
  border-radius: 999px;
}
.st-badge--done { background: #eafbf1; color: var(--done); }

/* Buttons */
.st-btn {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  font-family: 'Be Vietnam Pro', sans-serif;
  font-weight: 700;
  font-size: 0.9rem;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  border: 1px solid var(--line);
  border-radius: 2px;
  padding: 0.75rem 1.5rem;
  cursor: pointer;
  text-decoration: none;
  background: var(--chalk);
  color: var(--ink);
  transition: all 0.2s ease;
}
.st-btn svg { width: 1.1rem; height: 1.1rem; }
.st-btn:hover { border-color: var(--ink); }
.st-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.st-btn--primary { background: var(--ink); border-color: var(--ink); color: var(--chalk); }
.st-btn--primary:hover { background: var(--strike); border-color: var(--strike); }

/* Empty state */
.st-empty { text-align: center; background: var(--chalk); border: 1px dashed var(--line); padding: 4rem 1.5rem; }
.st-empty__icon { width: 3.5rem; height: 3.5rem; margin: 0 auto 1.25rem; color: var(--steel); }
.st-empty__title { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 800; font-size: 1.4rem; text-transform: uppercase; color: var(--ink); margin: 0 0 0.5rem; }
.st-empty__hint { font-family: 'Be Vietnam Pro', sans-serif; color: var(--slate); margin: 0 0 1.5rem; }

/* Modal */
.st-modal-overlay {
  position: fixed; inset: 0;
  background: rgba(16, 20, 26, 0.65);
  display: flex; align-items: center; justify-content: center;
  z-index: 50; padding: 1rem;
}
.st-modal { background: var(--chalk); padding: 2rem; width: 100%; max-width: 34rem; max-height: 90vh; overflow-y: auto; }
.st-modal--wide { max-width: 52rem; }
.st-modal__head { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-bottom: 1.75rem; }
.st-modal__title { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 800; font-size: 1.6rem; text-transform: uppercase; color: var(--ink); margin: 0 0 0.3rem; }
.st-modal__sub { font-family: 'Be Vietnam Pro', sans-serif; color: var(--slate); margin: 0; font-size: 0.9rem; }
.st-modal__close { background: transparent; border: none; color: var(--steel); cursor: pointer; padding: 0.5rem; }
.st-modal__close svg { width: 1.4rem; height: 1.4rem; }
.st-modal__section { margin-bottom: 1.75rem; }
.st-modal__actions { display: flex; justify-content: flex-end; gap: 0.75rem; padding-top: 1.25rem; border-top: 1px solid var(--line); }

/* Avatar style / grid pickers */
.st-style-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(6rem, 1fr)); gap: 0.9rem; }
.st-style-card { background: var(--chalk); border: 1px solid var(--line); padding: 0.9rem; text-align: center; cursor: pointer; transition: border-color 0.2s ease; }
.st-style-card img { width: 3.5rem; height: 3.5rem; border-radius: 50%; margin: 0 auto 0.5rem; }
.st-style-card p { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.82rem; font-weight: 600; color: var(--slate); margin: 0; }
.st-style-card.is-active { border-color: var(--strike); background: #f8efec; }

.st-avatar-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(4rem, 1fr)); gap: 0.75rem; }
.st-avatar-option { padding: 0.4rem; border: 1px solid var(--line); background: var(--chalk); cursor: pointer; }
.st-avatar-option img { width: 100%; aspect-ratio: 1; border-radius: 4px; }
.st-avatar-option.is-active { border-color: var(--strike); }

/* Address carousel */
.st-carousel__viewport { overflow: hidden; }
.st-carousel__track { display: flex; transition: transform 0.4s ease; }
.st-carousel__slide { width: 100%; flex-shrink: 0; padding: 0 0.25rem; }

.st-address-card { background: var(--mist); border: 1px solid var(--line); padding: 1.5rem; }
.st-address-card__head { display: flex; align-items: flex-start; gap: 0.9rem; margin-bottom: 1.1rem; }
.st-address-icon { width: 2.75rem; height: 2.75rem; flex-shrink: 0; display: grid; place-items: center; background: var(--ink); color: var(--chalk); border-radius: 50%; }
.st-address-icon svg { width: 1.25rem; height: 1.25rem; }
.st-address-card__name { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 1.1rem; color: var(--ink); margin: 0 0 0.3rem; }
.st-address-card__meta { display: flex; align-items: center; gap: 0.6rem; flex-wrap: wrap; }
.st-address-card__count { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.8rem; color: var(--steel); }
.st-address-card__body { display: flex; flex-direction: column; gap: 0.6rem; margin-bottom: 1.25rem; }
.st-address-card__line { display: flex; align-items: flex-start; gap: 0.6rem; font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.9rem; color: var(--slate); margin: 0; }
.st-address-card__line svg { width: 1.15rem; height: 1.15rem; color: var(--steel); flex-shrink: 0; margin-top: 0.1rem; }
.st-address-card__actions { display: flex; flex-wrap: wrap; gap: 0.6rem; }

.st-chip { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.82rem; letter-spacing: 0.04em; text-transform: uppercase; padding: 0.5rem 1rem; border: none; border-radius: 2px; cursor: pointer; background: var(--chalk); color: var(--ink); }
.st-chip--cobalt { color: var(--cobalt); background: #eef0ff; }
.st-chip--done { color: var(--done); background: #eafbf1; }
.st-chip--danger { color: var(--strike); background: #f8efec; }

.st-carousel__nav { display: flex; align-items: center; justify-content: space-between; margin-top: 1.5rem; }
.st-nav-btn { width: 2.75rem; height: 2.75rem; display: grid; place-items: center; background: var(--chalk); border: 1px solid var(--line); border-radius: 50%; cursor: pointer; color: var(--slate); }
.st-nav-btn svg { width: 1.15rem; height: 1.15rem; }
.st-nav-btn:disabled { opacity: 0.4; cursor: not-allowed; }
.st-dots { display: flex; gap: 0.5rem; }
.st-dot { width: 0.6rem; height: 0.6rem; border-radius: 50%; background: var(--line); border: none; cursor: pointer; padding: 0; }
.st-dot.is-active { background: var(--strike); }

/* Checkbox row */
.st-checkbox-row { display: flex; align-items: center; justify-content: space-between; gap: 1rem; flex-wrap: wrap; }
.st-checkbox-row__left { display: flex; align-items: flex-start; gap: 0.9rem; }
.st-checkbox { width: 1.2rem; height: 1.2rem; accent-color: var(--strike); margin-top: 0.15rem; }
.st-checkbox-row__label { display: block; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 600; color: var(--ink); cursor: pointer; }
.st-checkbox-row__hint { display: block; font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.78rem; color: var(--steel); margin-top: 0.15rem; }

/* Focus */
.st-btn:focus-visible, .st-input:focus-visible, .st-select:focus-visible, .st-tab:focus-visible, .st-chip:focus-visible, .st-nav-btn:focus-visible {
  outline: 3px solid var(--cobalt);
  outline-offset: 2px;
}

/* Responsive */
@media (max-width: 640px) {
  .st-head__jersey { opacity: 0.5; }
  .st-avatar-block__row { justify-content: center; text-align: center; }
  .st-status-row { flex-direction: column; align-items: flex-start; }
}

@media (prefers-reduced-motion: reduce) {
  .st-btn, .st-tab, .st-style-card { transition: none; }
  .st-spinner { animation: none; }
  .st-carousel__track { transition: none; }
}

/* Customer profile: use the same warm editorial system as the Figma storefront. */
.fg-profile-page { color: var(--fg-ink); background: var(--fg-paper); font-family: var(--fg-sans); }
.fg-profile-page .st-container { max-width: 1280px; }
.fg-profile-page .st-head { padding: 34px 0 22px; border-bottom: 1px solid var(--fg-line); background: var(--fg-paper); background-image: none; }
.fg-profile-page .st-head__jersey { color: transparent; -webkit-text-stroke: 1px rgb(168 55 42 / 12%); }
.fg-profile-page .st-display { margin: 0 0 7px; color: var(--fg-ink); font: 500 clamp(32px, 4.5vw, 48px)/1.1 var(--fg-serif); letter-spacing: -.025em; text-transform: none; }
.fg-profile-page .st-lead { color: var(--fg-muted); font-size: 13px; line-height: 1.7; }
.fg-profile-page .st-body { gap: 18px; padding: 20px 20px 64px; }
.fg-profile-page .st-tabbar { gap: 18px; border: 0; border-bottom: 1px solid var(--fg-line); background: transparent; }
.fg-profile-page .st-tab { flex: 0 0 auto; min-height: 42px; padding: 8px 2px; border: 0; border-bottom: 2px solid transparent; border-radius: 0; color: var(--fg-muted); background: transparent; font-size: 12px; font-weight: 500; letter-spacing: 0; text-transform: none; }
.fg-profile-page .st-tab:hover { color: var(--fg-ink); background: transparent; }
.fg-profile-page .st-tab.is-active { border-bottom-color: var(--fg-red); color: var(--fg-red); background: transparent; }
.fg-profile-page .st-panel { padding: clamp(18px, 3vw, 28px); border: 1px solid var(--fg-line); border-radius: 7px; background: #fff; box-shadow: 0 8px 24px rgb(28 25 23 / 3%); }
.fg-profile-page .st-form-stack { gap: 14px; }
.fg-profile-page .st-avatar-block, .fg-profile-page .st-block { padding: 18px; border: 1px solid var(--fg-line); border-radius: 6px; background: #fff; }
.fg-profile-page .st-block--status { border-color: #d9e8dc; background: #f4faf5; }
.fg-profile-page .st-block__title { color: var(--fg-ink); font: 500 19px/1.35 var(--fg-serif); letter-spacing: 0; text-transform: none; }
.fg-profile-page .st-block__desc { color: var(--fg-muted); font-size: 12px; line-height: 1.6; }
.fg-profile-page .st-label { color: #57534e; font-size: 12px; font-weight: 500; letter-spacing: 0; text-transform: none; }
.fg-profile-page .st-input, .fg-profile-page .st-select { min-height: 42px; padding: 9px 11px; border: 1px solid #d6d3d1; border-radius: 4px; color: var(--fg-ink); background: #fff; font: 13px var(--fg-sans); }
.fg-profile-page .st-input:focus, .fg-profile-page .st-select:focus { border-color: var(--fg-red); box-shadow: 0 0 0 2px rgb(168 55 42 / 10%); }
.fg-profile-page .st-btn { min-height: 40px; padding: 9px 15px; border: 1px solid var(--fg-line); border-radius: 4px; color: var(--fg-ink); background: #fff; font-size: 12px; letter-spacing: 0; text-transform: none; }
.fg-profile-page .st-btn:hover { border-color: var(--fg-red); color: var(--fg-red); }
.fg-profile-page .st-btn--primary, .fg-profile-page .st-btn--primary:hover { border-color: var(--fg-ink); color: #fff; background: var(--fg-ink); }
.fg-profile-page .st-address-card { padding: 18px; border: 1px solid var(--fg-line); border-radius: 6px; background: #fff; }
.fg-profile-page .st-empty { padding: 38px 18px; border: 1px solid var(--fg-line); border-radius: 7px; background: #fff; }
.fg-profile-page .st-empty__title { color: var(--fg-ink); font: 500 22px/1.3 var(--fg-serif); text-transform: none; }
.fg-profile-page .st-empty__hint { color: var(--fg-muted); font-size: 13px; line-height: 1.7; }
.fg-profile-page .st-alert { border: 1px solid #f0c8c1; border-left: 3px solid var(--fg-red); border-radius: 5px; }
.fg-profile-page .st-modal { border: 1px solid var(--fg-line); border-radius: 8px; box-shadow: 0 24px 70px rgb(0 0 0 / 22%); }

@media (max-width: 640px) {
  .fg-profile-page .st-head { padding: 26px 0 18px; }
  .fg-profile-page .st-body { padding: 14px 16px 42px; }
  .fg-profile-page .st-avatar-block, .fg-profile-page .st-block { padding: 14px; }
  .fg-profile-page .st-tabbar { gap: 12px; overflow-x: auto; }
}
</style>
