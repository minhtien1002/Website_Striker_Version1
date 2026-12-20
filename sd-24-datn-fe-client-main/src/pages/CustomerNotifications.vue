<template>
  <section class="fg-account-notifications">
    <header class="fg-account-notifications__head">
      <div>
        <p class="fg-account-notifications__eyebrow">Tài khoản STRIKER</p>
        <h1>Thông báo tài khoản</h1>
        <p>Theo dõi các trạng thái đơn hàng mới nhất của bạn.</p>
      </div>
      <button class="fg-account-notifications__refresh" :disabled="loading" @click="loadUpdates">
        {{ loading ? 'Đang tải…' : 'Làm mới' }}
      </button>
    </header>
    <div class="fg-account-notifications__note">
      Trang này hiện hiển thị trạng thái đơn hàng mới nhất. Thông báo khi sản phẩm yêu thích có hàng trở lại hiện chưa khả dụng.
    </div>
    <div v-if="loading" class="fg-account-notifications__state" role="status">Đang tải đơn hàng…</div>
    <div v-else-if="error" class="fg-account-notifications__state is-error">
      <p>{{ error }}</p><button @click="loadUpdates">Thử lại</button>
    </div>
    <div v-else-if="updates.length === 0" class="fg-account-notifications__state fg-account-notifications__empty">
      <h2>Chưa có cập nhật đơn hàng</h2>
      <p>Đơn hàng sẽ xuất hiện tại đây sau khi được đặt thành công.</p>
    </div>
    <div v-else class="fg-account-notifications__list">
      <article v-for="item in updates" :key="item.id" class="fg-account-notification">
        <div class="min-w-0 flex-1">
          <div class="flex flex-wrap items-center gap-2">
            <h2>Đơn {{ item.code }}</h2>
            <span class="fg-account-notification__status">{{ item.status }}</span>
          </div>
          <p class="fg-account-notification__message">{{ item.message }}</p>
          <p class="fg-account-notification__meta">Đặt lúc {{ item.date }}<span v-if="item.address"> · {{ item.address }}</span></p>
          <p v-if="item.carrier" class="fg-account-notification__meta">Đơn vị vận chuyển: <strong>{{ item.carrier }}</strong></p>
          <p v-if="item.trackingCode" class="fg-account-notification__tracking">
            Mã vận đơn <code class="font-bold text-slate-900">{{ item.trackingCode }}</code>
          </p>
          <p v-if="item.needsTracking" class="fg-account-notification__meta">Cửa hàng chưa cập nhật mã vận đơn cho đơn này.</p>
        </div>
        <router-link to="/account/purchase-history" class="fg-account-notification__link">Xem đơn hàng</router-link>
      </article>
    </div>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { customerAPI } from '@/api/customerAPI.js'
import { getShippingCarrierLabel } from '@/utils/shippingCarrier.js'

const loading = ref(false)
const error = ref('')
const updates = ref([])
const statuses = {
  1: ['Chờ xác nhận', 'Đơn hàng đã được ghi nhận và đang chờ cửa hàng xác nhận.', 'bg-amber-100 text-amber-800'],
  2: ['Đã xác nhận', 'Cửa hàng đã xác nhận đơn hàng của bạn.', 'bg-blue-100 text-blue-800'],
  3: ['Chờ vận chuyển', 'Đơn hàng đang được chuẩn bị để bàn giao cho đơn vị vận chuyển.', 'bg-indigo-100 text-indigo-800'],
  4: ['Đang vận chuyển', 'Đơn hàng đang trên đường giao đến bạn.', 'bg-blue-100 text-blue-800'],
  5: ['Đã hoàn thành', 'Đơn hàng đã hoàn tất. Cảm ơn bạn đã mua sắm tại STRIKER.', 'bg-emerald-100 text-emerald-800'],
  6: ['Đã hủy', 'Đơn hàng đã bị hủy.', 'bg-rose-100 text-rose-800'],
  9: ['Giao thất bại', 'Đơn hàng giao chưa thành công. Vui lòng liên hệ hỗ trợ nếu cần.', 'bg-rose-100 text-rose-800'],
}

const formatDate = (value) => value ? new Date(value).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', dateStyle: 'short', timeStyle: 'short' }) : 'Chưa rõ'
const loadUpdates = async () => {
  loading.value = true
  error.value = ''
  try {
    const response = await customerAPI.getOrderHistory(0, 50)
    const orders = response?.data?.data?.content || response?.data?.content || []
    updates.value = orders.filter((order) => ![0, 7, 8, 10].includes(Number(order.trangThai))).map((order) => {
      const status = statuses[Number(order.trangThai)] || ['Đang xử lý', 'Trạng thái đơn đang được cập nhật.', 'bg-slate-100 text-slate-700']
      return {
        id: order.id, code: order.ma, status: status[0], message: status[1], tone: status[2], date: formatDate(order.ngayTao), sortDate: order.ngayTao ? new Date(order.ngayTao).getTime() : 0,
        address: order.diaChiKhachHang && order.diaChiKhachHang !== 'N/A' ? order.diaChiKhachHang : '',
        trackingCode: order.maVanDon || '',
        carrier: getShippingCarrierLabel(order.donViVanChuyen),
        needsTracking: Number(order.trangThai) === 4 && !order.maVanDon
      }
    }).sort((a, b) => b.sortDate - a.sortDate || b.id - a.id)
  } catch (cause) {
    console.error('Không tải được trạng thái đơn hàng:', cause)
    error.value = cause?.response?.data?.message || cause?.message || 'Không thể tải cập nhật đơn hàng. Vui lòng thử lại.'
  } finally {
    loading.value = false
  }
}

onMounted(loadUpdates)
</script>
