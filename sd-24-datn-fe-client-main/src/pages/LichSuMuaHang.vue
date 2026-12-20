<template>
  <section v-if="isAccountOverview" class="fg-account-orders" aria-labelledby="account-orders-title">
    <header class="fg-account-orders__header">
      <div>
        <p class="fg-account-orders__eyebrow">Tài khoản của tôi</p>
        <h1 id="account-orders-title">Đơn hàng của tôi</h1>
        <p>Theo dõi nhanh các đơn đã đặt. Mở chi tiết để xem vận chuyển và thao tác với đơn.</p>
      </div>
      <router-link to="/orders" class="fg-account-orders__all">Xem tất cả đơn hàng <span aria-hidden="true">→</span></router-link>
    </header>

    <div class="fg-account-orders__stats" aria-label="Tổng quan đơn hàng">
      <div><strong>{{ quickStats.total }}</strong><span>Tổng đơn</span></div>
      <div><strong>{{ quickStats.processing }}</strong><span>Đang xử lý</span></div>
      <div><strong>{{ quickStats.completed }}</strong><span>Đã hoàn thành</span></div>
    </div>

    <div v-if="error && !loading" class="fg-account-orders__state is-error" role="alert">
      <strong>Không tải được lịch sử đơn hàng</strong><p>{{ error }}</p>
      <button type="button" @click="refreshOrders" :disabled="isRefreshing">Thử tải lại</button>
    </div>
    <div v-else-if="loading" class="fg-account-orders__state" role="status">Đang tải đơn hàng…</div>
    <div v-else-if="!accountRecentOrders.length" class="fg-account-orders__state">
      <strong>Chưa có đơn hàng nào</strong><p>Đơn hàng đầu tiên của bạn sẽ xuất hiện tại đây.</p>
      <router-link to="/products">Khám phá sản phẩm</router-link>
    </div>
    <div v-else class="fg-account-orders__list">
      <article v-for="order in accountRecentOrders" :key="order.id" class="fg-account-order">
        <div class="fg-account-order__main">
          <div class="fg-account-order__heading">
            <strong>#{{ order.ma || order.id }}</strong>
            <span :class="['st-status', getStatusClass(order.status)]">{{ getStatusText(order.status) }}</span>
          </div>
          <p class="fg-account-order__meta">{{ order.date }} <span aria-hidden="true">·</span> {{ order.items.length }} sản phẩm</p>
          <p class="fg-account-order__product">{{ order.items[0]?.tenSanPham || order.items[0]?.name || 'Chi tiết sản phẩm sẽ hiển thị trong đơn hàng' }}<span v-if="order.items.length > 1"> và {{ order.items.length - 1 }} sản phẩm khác</span></p>
        </div>
        <div class="fg-account-order__aside">
          <strong>{{ formatCurrency(order.total) }}</strong>
          <router-link :to="{ path: '/orders', query: { orderCode: order.ma || order.id } }">Chi tiết đơn hàng <span aria-hidden="true">→</span></router-link>
        </div>
      </article>
    </div>
  </section>

  <div v-else class="st-page">
    <!-- Header -->
    <header class="st-head">
      <span class="st-head__jersey" aria-hidden="true">04</span>
      <div class="st-container st-head__inner">
        <div>
          <div class="st-eyebrow">
            <span class="st-eyebrow__bar"></span>
            <span>Tài khoản STRIKER</span>
          </div>
          <h1 class="st-display">Đơn hàng của tôi</h1>
          <p class="st-lead">Theo dõi và quản lý tất cả đơn hàng của bạn.</p>
        </div>

        <div class="st-head__actions">
          <div class="st-head__count">
            <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z"></path>
            </svg>
            {{ filteredOrders.length }} đơn hàng
          </div>
          <button @click="refreshOrders" :disabled="isRefreshing" class="st-refresh">
            <svg :class="{ 'is-spinning': isRefreshing }" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15"></path>
            </svg>
            {{ isRefreshing ? 'Đang tải...' : 'Làm mới' }}
          </button>
          <span v-if="lastRefreshTime" class="st-head__time">Cập nhật: {{ lastRefreshTime }}</span>
        </div>
      </div>
    </header>

    <div class="st-container st-body">
      <!-- Quick Stats -->
      <div class="st-stats">
        <div class="st-stat">
          <div class="st-stat__icon">
            <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z"></path>
            </svg>
          </div>
          <div>
            <p class="st-stat__label">Tổng đơn</p>
            <p class="st-stat__value">{{ quickStats.total }}</p>
          </div>
        </div>

        <div class="st-stat">
          <div class="st-stat__icon st-stat__icon--done">
            <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M5 13l4 4L19 7"></path>
            </svg>
          </div>
          <div>
            <p class="st-stat__label">Hoàn thành</p>
            <p class="st-stat__value st-stat__value--done">{{ quickStats.completed }}</p>
          </div>
        </div>

        <div class="st-stat">
          <div class="st-stat__icon st-stat__icon--work">
            <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z"></path>
            </svg>
          </div>
          <div>
            <p class="st-stat__label">Đang xử lý</p>
            <p class="st-stat__value st-stat__value--work">{{ quickStats.processing }}</p>
          </div>
        </div>

        <div class="st-stat">
          <div class="st-stat__icon st-stat__icon--stop">
            <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12"></path>
            </svg>
          </div>
          <div>
            <p class="st-stat__label">Đã hủy</p>
            <p class="st-stat__value st-stat__value--stop">{{ quickStats.cancelled }}</p>
          </div>
        </div>

      </div>

      <!-- Compact Filter & Search -->
      <div class="st-toolbar fg-orders-status-bar">
        <div class="st-tabs">
          <button v-for="status in filterOptions" :key="status.value" @click="activeFilter = status.value"
            :class="['st-tab', { 'is-active': activeFilter === status.value }]">
            {{ status.label }}
            <span v-if="getOrderCountByStatus(status.value) > 0" class="st-tab__count">{{ getOrderCountByStatus(status.value) }}</span>
          </button>
        </div>

        <div class="st-toolbar__right fg-order-toolbar-tools">
          <select v-model="activeFilter" class="st-select" aria-label="Lọc trạng thái đơn hàng">
            <option v-for="status in filterOptions" :key="status.value" :value="status.value">{{ status.label }}</option>
          </select>
          <div class="st-field">
            <svg class="st-field__icon" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z"></path>
            </svg>
            <input v-model="searchQuery" type="text" placeholder="Tìm kiếm..." class="st-input">
          </div>

          <select v-model="sortBy" class="st-select">
            <option value="date-desc">Mới nhất</option>
            <option value="date-asc">Cũ nhất</option>
            <option value="amount-desc">Giá cao</option>
            <option value="amount-asc">Giá thấp</option>
          </select>
        </div>
      </div>

      <div v-if="error && !loading" class="fg-orders-error" role="alert">
        <div><strong>Không tải được lịch sử đơn hàng</strong><p>{{ error }}</p></div>
        <button type="button" @click="refreshOrders" :disabled="isRefreshing">Thử lại</button>
      </div>
      <p v-else-if="returnHistoryWarning && !loading" class="fg-return-warning" role="status">{{ returnHistoryWarning }}</p>

      <div class="fg-order-workspace">
      <!-- Loading State -->
      <div v-if="loading" class="st-orders">
        <div v-for="i in 3" :key="i" class="st-order st-order--skeleton">
          <div class="st-skeleton-row">
            <div class="st-skeleton st-skeleton--icon"></div>
            <div class="st-skeleton-lines">
              <div class="st-skeleton st-skeleton--line-lg"></div>
              <div class="st-skeleton st-skeleton--line-sm"></div>
            </div>
          </div>
          <div class="st-skeleton st-skeleton--block"></div>
        </div>
      </div>

      <!-- Orders List -->
      <div v-else class="st-orders">
        <article
          v-for="(order, index) in paginatedOrders" :key="order.id"
          :class="['st-order', 'fg-order-list-card', { 'st-order--newest': index === 0 && currentPage === 1 && paginatedOrders.length > 1, 'is-selected': activeOrder?.id === order.id }]"
          @click="selectedOrderId = order.id"
        >
          <div class="fg-order-card-summary">
            <div class="fg-order-card-summary__head">
              <strong>#{{ order.ma || order.id }}</strong>
              <span :class="['st-status', getStatusClass(order.status)]">{{ getStatusText(order.status) }}</span>
            </div>
            <div class="fg-order-card-summary__product">
              <div class="fg-order-card-summary__images" aria-hidden="true">
                <img v-for="item in order.items.slice(0, 3)" :key="item.id" :src="item.anhSanPham || FALLBACK_IMAGE" :alt="item.tenSanPham || item.name" @error="onImageError">
              </div>
              <div class="fg-order-card-summary__text">
                <strong>{{ order.items[0]?.tenSanPham || order.items[0]?.name || 'Đơn hàng' }}</strong>
                <small>{{ order.items.length > 1 ? `và ${order.items.length - 1} sản phẩm khác · ` : '' }}{{ order.date }}</small>
              </div>
            </div>
            <div v-if="order.returnRequests?.length" class="fg-order-card-summary__return">
              Đổi / trả: {{ getReturnStatusText(order.returnRequests[0].trangThai) }}
            </div>
            <div class="fg-order-card-summary__foot">
              <span>{{ order.shipping?.trackingCode ? `${order.shipping.method} · ${order.shipping.trackingCode}` : 'Chưa có vận đơn' }}</span>
              <strong>{{ formatCurrency(order.total) }}</strong>
            </div>
          </div>

          <div v-if="false" class="st-order__flag">Mới nhất</div>

          <div v-if="false" class="st-order__top">
            <div class="st-order__top-left">
              <div class="st-order__icon">
                <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z"></path>
                </svg>
              </div>
              <div>
                <div class="st-order__title-row">
                  <h3 class="st-order__code">Đơn hàng #{{ order.ma || order.id }}</h3>
                  <span class="st-chip">{{ order.orderType || 'Online' }}</span>
                  <span v-if="supersededCancelledOrderIds.has(order.id)" class="st-chip st-chip--superseded" title="Đơn mới đã mua lại đủ các biến thể của đơn này">Đã mua lại</span>
                </div>
                <div class="st-order__meta">
                  <span><svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 7V3a4 4 0 118 0v4m-4 0v4m-4 4h8m-4-8h4m-4 4h4"></path></svg>{{ order.date }}</span>
                  <span><svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z"></path></svg>{{ order.customerName }}</span>
                  <span><svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4"></path></svg>{{ order.items.length }} sản phẩm</span>
                </div>
              </div>
            </div>

            <div class="st-order__top-right">
              <span :class="['st-status', getStatusClass(order.status)]">{{ getStatusText(order.status) }}</span>
              <span v-if="order.returnRequests?.length" :class="['fg-return-badge', `is-${order.returnRequests[0].trangThai.toLowerCase()}`]">Đổi/trả · {{ getReturnStatusText(order.returnRequests[0].trangThai) }}</span>
              <p class="st-order__price">{{ formatCurrency(order.total) }}</p>
              <p v-if="order.discount > 0" class="st-order__price--old">{{ formatCurrency(order.subtotal + (order.shippingFee || 0)) }}</p>
            </div>
          </div>

          <div v-if="false" class="fg-order-list-preview">
            <div v-if="order.items.length" class="fg-order-list-preview__images">
              <img v-for="item in order.items.slice(0, 3)" :key="item.id" :src="item.anhSanPham || FALLBACK_IMAGE" :alt="item.tenSanPham || item.name" @error="onImageError" />
            </div>
            <span>{{ order.shipping?.method || 'Chưa có đơn vị vận chuyển' }}<template v-if="order.shipping?.trackingCode"> · {{ order.shipping.trackingCode }}</template></span>
          </div>

          <!-- Compact Items Preview -->
          <div v-if="false" class="st-preview">
            <div class="st-preview__head">
              <h6>Sản phẩm ({{ order.items.length }})</h6>
              <button v-if="order.items.length > 3" @click="toggleOrderDetails(order.id)" class="st-link">Xem tất cả</button>
            </div>

            <div class="st-preview-grid">
              <div v-for="item in order.items.slice(0, 3)" :key="item.id" class="st-preview-item">
                <div class="st-preview-item__img-wrap">
                  <img :src="item.anhSanPham || item.image || FALLBACK_IMAGE" :alt="item.tenSanPham || item.name" @error="onImageError">
                  <span class="st-preview-item__qty-badge">{{ item.soLuong || item.quantity }}</span>
                </div>
                <div class="st-preview-item__info">
                  <p class="st-preview-item__name">{{ item.tenSanPham || item.name }}</p>
                  <div class="st-preview-item__tags">
                    <span v-if="item.mauSac" class="st-color-dot" :style="{ backgroundColor: getColorCode(item.mauSac) }" :title="item.mauSac"></span>
                    <span v-if="item.kichCo" class="st-preview-item__size">{{ item.kichCo }}</span>
                  </div>
                  <p class="st-preview-item__price">{{ formatCurrency(item.thanhTien || item.price) }}</p>
                </div>
              </div>

              <button v-if="order.items.length > 3" class="st-preview-more" @click="toggleOrderDetails(order.id)">
                <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 6v6m0 0v6m0-6h6m-6 0H6"></path>
                </svg>
                <span>+{{ order.items.length - 3 }}</span>
              </button>
            </div>
          </div>

          <!-- Progress -->
          <div v-if="false" class="st-progress">
            <div class="st-progress__label">
              <span>Tiến độ</span>
              <span class="st-progress__value">{{ getProgressText(order.status) }}</span>
            </div>
            <div class="st-progress__track">
              <div :class="['st-progress__bar', getProgressBarClass(order.status)]" :style="{ width: getProgressWidth(order.status) }"></div>
            </div>
          </div>

          <!-- Action Buttons -->
          <div v-if="false" class="st-order__actions">
            <button @click="toggleOrderDetails(order.id)" class="st-expand-btn">
              <svg fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 12a3 3 0 11-6 0 3 3 0 016 0z"></path>
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M2.458 12C3.732 7.943 7.523 5 12 5c4.478 0 8.268 2.943 9.542 7-1.274 4.057-5.064 7-9.542 7-4.477 0-8.268-2.943-9.542-7z"></path>
              </svg>
              {{ expandedOrders.includes(order.id) ? 'Thu gọn chi tiết' : 'Xem chi tiết' }}
            </button>

            <div class="st-order__buttons">
              <button v-if="order.status === 1" class="st-btn st-btn--danger" @click="openCancelModal(order)">
                Hủy đơn hàng
              </button>
              <!-- MUA LẠI: Cho đơn đã hoàn thành (5) hoặc giao thất bại (9) -->
              <button v-if="[5, 6, 8, 9, 10].includes(order.status)" class="st-btn st-btn--primary" @click="reorderItems(order)" :disabled="isLoadingMuaLai === order.id">
                <svg v-if="isLoadingMuaLai !== order.id" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15"></path></svg>
                {{ isLoadingMuaLai === order.id ? 'Đang xử lý...' : 'Mua lại' }}
              </button>
              
              <button v-else-if="order.status === 4" class="st-btn st-btn--done" @click="trackOrder(order)">
                <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z"></path><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z"></path></svg>
                Xem tiến độ
              </button>
              <button v-if="order.status === 4" class="st-btn st-btn--primary" :disabled="confirmingReceivedOrderId === order.id" @click="confirmDeliveryReceived(order)">
                {{ confirmingReceivedOrderId === order.id ? 'Đang xử lý...' : 'Xác nhận đã nhận hàng' }}
              </button>
              <button v-else-if="order.status === 6" class="st-btn" disabled>Đã hủy</button>
              
              <!-- Các trạng thái khác (1, 2, 3) -->
              <button v-else-if="order.status !== 7 && order.status !== 8" class="st-btn st-btn--work" disabled>{{ getStatusText(order.status) }}</button>

              <button class="st-btn" @click="contactSupport(order)">
                <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 12h.01M12 12h.01M16 12h.01M21 12c0 4.418-4.03 8-9 8a9.863 9.863 0 01-4.255-.949L3 20l1.395-3.72C3.512 15.042 3 13.574 3 12c0-4.418 4.03-8 9-8s9 3.582 9 8z"></path></svg>
                Hỗ trợ
              </button>
            </div>
          </div>

          <!-- Expanded Order Details -->
          <div v-if="false" class="st-order__expanded">
            <!-- All Items -->
            <div class="st-detail-section">
              <h5 class="st-detail-section__title">
                <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4"></path></svg>
                Tất cả sản phẩm ({{ order.items.length }})
              </h5>
              <div class="st-items">
                <div v-for="item in order.items" :key="item.id" class="st-item">
                  <img :src="item.anhSanPham || item.image || FALLBACK_IMAGE" :alt="item.tenSanPham || item.name" class="st-item__img" @error="onImageError">
                  <div class="st-item__info">
                    <h6 class="st-item__name">{{ item.tenSanPham || item.name }}</h6>
                    <p class="st-item__code">Mã: {{ item.maSanPham || item.code || 'N/A' }}</p>
                    <div class="st-item__tags">
                      <span v-if="item.mauSac" class="st-tag st-tag--cobalt">{{ item.mauSac }}</span>
                      <span v-if="item.kichCo" class="st-tag st-tag--done">Size {{ item.kichCo }}</span>
                      <span v-if="item.thuongHieu" class="st-tag">{{ item.thuongHieu }}</span>
                      <span v-if="item.chatLieu" class="st-tag">{{ item.chatLieu }}</span>
                    </div>
                    <p class="st-item__qty">Số lượng: {{ item.soLuong || item.quantity }}</p>
                  </div>
                  <div class="st-item__price">
                    <p class="st-item__unit">{{ formatCurrency(item.giaBan || item.price) }} x {{ item.soLuong || item.quantity }}</p>
                    <p class="st-item__total">{{ formatCurrency(item.thanhTien || (item.price * item.quantity)) }}</p>
                  </div>
                </div>
              </div>
            </div>

            <!-- Order Summary -->
            <div class="st-grid-2">
              <div class="st-detail-block">
                <h6 class="st-detail-block__title">
                  <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z"></path><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z"></path></svg>
                  Thông tin giao hàng
                </h6>
                <p class="st-detail-block__hint">Khách hàng:</p>
                <p class="st-detail-block__value">{{ order.customerName }}</p>
                <p class="st-detail-block__sub">{{ order.customerPhone }}</p>
                <template v-if="order.shipping">
                  <p class="st-detail-block__hint">Địa chỉ:</p>
                  <p class="st-detail-block__value">{{ order.shipping.address }}</p>
                  <p class="st-detail-block__hint">Đơn vị vận chuyển:</p>
                  <p class="st-detail-block__value">{{ order.shipping.method }}</p>
                  <p v-if="order.shipping.shipperName" class="st-detail-block__hint">Shipper:</p>
                  <p v-if="order.shipping.shipperName" class="st-detail-block__value">{{ order.shipping.shipperName }}</p>
                  <p v-if="order.shipping.shipperPhone" class="st-detail-block__hint">Số điện thoại shipper:</p>
                  <p v-if="order.shipping.shipperPhone" class="st-detail-block__value">{{ order.shipping.shipperPhone }}</p>
                </template>
                <template v-if="order.shipping?.trackingCode">
                  <p class="st-detail-block__hint">Mã vận đơn:</p>
                  <p class="st-detail-block__value st-detail-block__value--accent">{{ order.shipping.trackingCode }}</p>
                </template>
              </div>

              <div class="st-detail-block st-detail-block--accent">
                <h6 class="st-detail-block__title">Chi tiết thanh toán</h6>
                <div class="st-rows">
                  <div v-if="order.shippingFee > 0" class="st-row"><span class="st-row__label">Phí vận chuyển:</span><span class="st-row__value">{{ formatCurrency(order.shippingFee) }}</span></div>
                  <div v-if="order.discount > 0" class="st-row"><span class="st-row__label">Giảm giá:</span><span class="st-row__value st-row__value--done">-{{ formatCurrency(order.discount) }}</span></div>
                  <div class="st-row st-row--total"><span>Tổng thanh toán:</span><span class="st-row__grand">{{ formatCurrency(order.total) }}</span></div>
                  <div v-if="order.note" class="st-row"><span class="st-row__label">Ghi chú:</span><span class="st-row__value">{{ order.note }}</span></div>
                </div>
              </div>
            </div>

            <!-- Order Timeline -->
            <div class="st-detail-section">
              <h5 class="st-detail-section__title">
                <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z"></path></svg>
                Lịch sử đơn hàng
              </h5>
              <div class="st-timeline">
                <div v-for="(timeline, index) in order.timeline" :key="index" class="st-timeline__step">
                  <div class="st-timeline__rail">
                    <div :class="['st-timeline__dot', { 'is-done': timeline.completed }]"></div>
                    <div v-if="index !== order.timeline.length - 1" :class="['st-timeline__line', { 'is-done': timeline.completed }]"></div>
                  </div>
                  <div class="st-timeline__body">
                    <div class="st-timeline__head">
                      <h6 :class="{ 'is-done': timeline.completed }">{{ timeline.title }}</h6>
                      <span v-if="timeline.time">{{ timeline.time }}</span>
                    </div>
                    <p>{{ timeline.description }}</p>
                  </div>
                </div>
              </div>
            </div>

            <!-- Shipping Info -->
            <div v-if="order.shipping" class="st-detail-block">
              <h5 class="st-detail-block__title">
                <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z"></path><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z"></path></svg>
                Thông tin giao hàng
              </h5>
              <div class="st-grid-2">
                <div><p class="st-detail-block__hint">Địa chỉ giao hàng:</p><p class="st-detail-block__value">{{ order.shipping.address }}</p></div>
                <div><p class="st-detail-block__hint">Đơn vị vận chuyển:</p><p class="st-detail-block__value">{{ order.shipping.method }}</p></div>
                <div v-if="order.shipping.trackingCode"><p class="st-detail-block__hint">Mã vận đơn:</p><p class="st-detail-block__value st-detail-block__value--accent">{{ order.shipping.trackingCode }}</p></div>
                <div v-if="order.shipping.shipperName"><p class="st-detail-block__hint">Shipper:</p><p class="st-detail-block__value">{{ order.shipping.shipperName }}</p></div>
                <div v-if="order.shipping.shipperPhone"><p class="st-detail-block__hint">Số điện thoại shipper:</p><p class="st-detail-block__value">{{ order.shipping.shipperPhone }}</p></div>
                <div v-if="order.status === 4" class="st-delivery-confirm-note">Chỉ xác nhận khi bạn đã nhận và kiểm tra kiện hàng.</div>
                <div v-else><p class="st-detail-block__hint">Vận đơn:</p><p class="st-detail-block__value">Chưa được cập nhật từ đơn vị vận chuyển. Tiến độ phía trên là trạng thái do cửa hàng cập nhật.</p></div>
                <div><p class="st-detail-block__hint">Phí vận chuyển:</p><p class="st-detail-block__value">{{ formatCurrency(order.shipping.fee) }}</p></div>
              </div>
            </div>
          </div>
        </article>
      </div>

      <aside v-if="activeOrder && !loading" class="fg-order-detail">
        <header class="fg-order-detail__head">
          <div><h2>#{{ activeOrder.ma || activeOrder.id }}</h2><p>Đặt ngày {{ activeOrder.date }}<span v-if="activeOrder.paymentMethod"> · Thanh toán {{ activeOrder.paymentMethod }}</span></p></div>
          <span :class="['st-status', getStatusClass(activeOrder.status)]">{{ getStatusText(activeOrder.status) }}</span>
        </header>
        <section class="fg-shipping-card">
          <div class="fg-carrier-mark">{{ activeOrder.shipping?.method?.split(' ').map(word => word[0]).slice(0, 3).join('').toUpperCase() || 'GH' }}</div>
          <div><small>ĐƠN VỊ VẬN CHUYỂN</small><strong>{{ activeOrder.shipping?.method || 'Chưa cập nhật' }}</strong><span v-if="activeOrder.shipping?.address">{{ activeOrder.shipping.address }}</span></div>
          <div v-if="activeOrder.shipping?.trackingCode" class="fg-tracking"><small>MÃ VẬN ĐƠN</small><strong>{{ activeOrder.shipping.trackingCode }}</strong></div>
        </section>
        <section v-if="activeOrder.returnRequests?.length" class="fg-return-history" aria-label="Chi tiết đổi trả">
          <div class="fg-return-history__head"><div><small>PHIẾU ĐỔI / TRẢ</small><h3>Tiến trình xử lý</h3></div><span>{{ activeOrder.returnRequests.length }} phiếu</span></div>
          <article v-for="ticket in activeOrder.returnRequests" :key="ticket.id" class="fg-return-ticket">
            <header><div><strong>{{ ticket.ma }}</strong><span>{{ ticket.loaiYeuCau === 'DOI_HANG' ? 'Đổi hàng' : 'Trả hàng' }} · {{ ticket.nguonTao === 'ONLINE' ? 'Yêu cầu trực tuyến' : 'Tại quầy' }} · {{ formatReturnDate(ticket.ngayTao) }}</span></div><span :class="['fg-return-status', `is-${ticket.trangThai.toLowerCase()}`]">{{ getReturnStatusText(ticket.trangThai) }}</span></header>
            <p class="fg-return-ticket__description">{{ getReturnStatusDescription(ticket.trangThai) }}</p>
            <p v-if="ticket.huongDanBanGiao" class="fg-return-ticket__note"><strong>Hướng dẫn bàn giao:</strong> {{ ticket.huongDanBanGiao }}</p>
            <div class="fg-return-ticket__items"><div v-for="line in ticket.chiTiet || []" :key="line.id"><span><strong>{{ line.tenSanPham }}</strong><small>{{ line.mauSacCu }} / {{ line.kichCoCu }} × {{ line.soLuongTra }}<template v-if="line.ctspMoiId"> → {{ line.mauSacMoi }} / {{ line.kichCoMoi }}</template></small></span><span class="fg-return-condition">{{ line.tinhTrangHang === 'DAT_CHUAN' ? 'Đạt chuẩn' : line.tinhTrangHang === 'HANG_LOI' ? 'Hàng lỗi' : 'Chờ kiểm tra' }}</span></div></div>
            <div class="fg-return-ticket__settlement"><span>Hoàn {{ formatCurrency(ticket.tongTienHoan) }}<small>{{ Number(ticket.tongTienHoan) === 0 ? 'Không phát sinh' : ticket.daXacNhanHoanTien ? `Đã ghi nhận · ${ticket.phuongThucHoan || 'chưa rõ phương thức'}` : 'Chưa ghi nhận hoàn tiền' }}</small></span><span>Thu thêm {{ formatCurrency(ticket.tongTienThuThem) }}<small>{{ Number(ticket.tongTienThuThem) === 0 ? 'Không phát sinh' : ticket.daXacNhanThuThem ? `Đã ghi nhận · ${ticket.phuongThucThuThem || 'chưa rõ phương thức'}` : 'Chưa ghi nhận thu thêm' }}</small></span></div>
            <div class="fg-return-ticket__dates"><span>Cập nhật gần nhất: {{ formatReturnDate(ticket.ngayCapNhat) }}</span><span v-if="ticket.ngayHoanTat">Hoàn tất: {{ formatReturnDate(ticket.ngayHoanTat) }}</span></div>
            <p v-if="ticket.lyDo" class="fg-return-ticket__note">Lý do: {{ ticket.lyDo }}</p>
            <p v-if="ticket.phuongThucHoanYeuCau" class="fg-return-ticket__note">Ưu tiên nhận tiền hoàn: {{ { CHUYEN_KHOAN: 'Chuyển khoản', TIEN_MAT: 'Tiền mặt', THE: 'Thẻ', VNPAY: 'VNPay' }[ticket.phuongThucHoanYeuCau] || ticket.phuongThucHoanYeuCau }}</p>
            <ol v-if="ticket.lichSu?.length" class="fg-return-timeline"><li v-for="event in ticket.lichSu" :key="event.id"><time>{{ formatReturnDate(event.thoiGian) }}</time><div><strong>{{ getReturnActionText(event.hanhDong) }}</strong><small>{{ event.noiDungKhachHang }}</small></div></li></ol>
            <p class="fg-return-ticket__disclaimer">Trạng thái đơn hàng và phiếu đổi/trả được theo dõi riêng. Việc ghi nhận hoàn tiền không tự thực hiện giao dịch tài chính.</p>
          </article>
        </section>
        <div class="fg-order-detail__columns">
          <section><h3>Lịch sử trạng thái</h3><div class="fg-order-timeline">
            <article v-for="(step, index) in activeOrder.timeline" :key="index" :class="{ 'is-done': step.completed }"><span class="fg-order-timeline__dot"></span><div><strong>{{ step.title }}</strong><small>{{ step.time }}<template v-if="step.time && step.description"> · </template>{{ step.description }}</small></div></article>
          </div></section>
          <section><h3>Sản phẩm</h3>
            <div v-if="orderDetailsLoadingId === activeOrder.id" class="fg-order-detail-state" role="status">Đang tải chi tiết từ hóa đơn…</div>
            <div v-else-if="orderDetailsErrorId === activeOrder.id" class="fg-order-detail-state" role="alert">
              <span>{{ orderDetailsErrorMessage }}</span>
              <button type="button" class="fg-detail-retry" @click="loadActiveOrderDetails(activeOrder)">Thử tải lại</button>
            </div>
            <div v-else-if="activeOrder.items.length" class="fg-order-items">
            <article v-for="item in activeOrder.items" :key="item.id" class="fg-order-item"><img :src="item.anhSanPham || FALLBACK_IMAGE" :alt="item.tenSanPham || item.name" @error="onImageError"/><div><strong>{{ item.tenSanPham || item.name }}</strong><small>{{ item.mauSac || '' }}<template v-if="item.kichCo"> · Size {{ item.kichCo }}</template> · SL {{ item.soLuong || item.quantity }}</small></div><b>{{ formatCurrency(item.thanhTien || item.giaBan * item.soLuong) }}</b></article>
            </div><p v-else class="fg-order-no-items">Hóa đơn chưa có sản phẩm chi tiết.</p>
            <dl class="fg-order-summary"><div><dt>Tạm tính</dt><dd>{{ formatCurrency(activeOrder.subtotal) }}</dd></div><div><dt>Vận chuyển</dt><dd>{{ formatCurrency(activeOrder.shippingFee) }}</dd></div><div v-if="activeOrder.discount > 0"><dt>Ưu đãi</dt><dd>−{{ formatCurrency(activeOrder.discount) }}</dd></div><div class="is-total"><dt>Tổng cộng</dt><dd>{{ formatCurrency(activeOrder.total) }}</dd></div></dl>
          </section>
        </div>
        <footer class="fg-order-detail__actions">
          <button v-if="activeOrder.status === 1" class="fg-button fg-button--outline" @click="openCancelModal(activeOrder)">Hủy đơn</button>
          <button v-if="activeOrder.status === 4" class="fg-button fg-button--outline" @click="confirmDeliveryReceived(activeOrder)" :disabled="confirmingReceivedOrderId === activeOrder.id">{{ confirmingReceivedOrderId === activeOrder.id ? 'Đang xác nhận…' : 'Xác nhận đã nhận hàng' }}</button>
          <button v-if="canRequestReturn(activeOrder)" class="fg-button fg-button--outline fg-button--return" @click="returnDialogOrder = activeOrder">Yêu cầu đổi / trả</button>
          <button v-if="[5, 6, 8, 9, 10].includes(Number(activeOrder.status))" class="fg-button fg-button--dark" @click="reorderItems(activeOrder)" :disabled="isLoadingMuaLai === activeOrder.id">{{ isLoadingMuaLai === activeOrder.id ? 'Đang thêm…' : 'Mua lại' }}</button>
          <button class="fg-button fg-button--outline" @click="contactSupport(activeOrder)">Liên hệ hỗ trợ</button>
        </footer>
      </aside>
      </div>

      <!-- Pagination -->
      <nav v-if="!error && totalPages > 1" class="st-pager">
        <button @click="currentPage = Math.max(1, currentPage - 1)" :disabled="currentPage === 1" class="st-page-btn">
          <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 19l-7-7 7-7"></path></svg>
        </button>

        <div class="st-pager__list">
          <button v-for="page in visiblePages" :key="page" @click="currentPage = page" :class="['st-page-btn', { 'is-active': page === currentPage }]">
            {{ page }}
          </button>
        </div>

        <button @click="currentPage = Math.min(totalPages, currentPage + 1)" :disabled="currentPage === totalPages" class="st-page-btn">
          <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7"></path></svg>
        </button>
      </nav>

      <!-- Enhanced Empty State -->
      <div v-if="!loading && !error && filteredOrders.length === 0" class="st-empty fg-orders-empty">
        <svg class="st-empty__icon" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z"></path>
        </svg>
        <h3 class="st-empty__title">{{ activeFilter === 'all' ? 'Chưa có đơn hàng nào' : 'Không tìm thấy đơn hàng' }}</h3>
        <p class="st-empty__hint">
          {{activeFilter === 'all'
            ? 'Bạn chưa có đơn hàng nào. Hãy khám phá các sản phẩm tuyệt vời của chúng tôi!'
            : `Không có đơn hàng nào với trạng thái "${filterOptions.find(f => f.value === activeFilter)?.label}".`
          }}
        </p>
        <div class="st-empty__actions">
          <router-link to="/products" class="st-btn st-btn--primary">
            <svg fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M16 11V7a4 4 0 00-8 0v4M5 9h14l1 12H4L5 9z"></path></svg>
            Mua sắm ngay
          </router-link>
          <button v-if="activeFilter !== 'all'" @click="activeFilter = 'all'" class="st-link">Xem tất cả đơn hàng</button>
        </div>
      </div>
    </div>

    <!-- ==================================================== -->
    <!-- MODAL: HỦY ĐƠN ĐANG CHỜ XÁC NHẬN -->
    <Transition name="store-modal">
    <div v-if="showCancelModal" class="st-modal-overlay">
      <div class="st-modal">
        <div class="st-modal__header">
          <h3>Hủy đơn {{ selectedOrder?.ma }}</h3>
          <button class="st-modal__close" :disabled="isSubmitting" @click="showCancelModal = false">&times;</button>
        </div>
        <div class="st-modal__body">
          <p class="st-detail-block__hint" style="margin-bottom: 16px">Chỉ hủy được khi đơn còn chờ cửa hàng xác nhận. Nếu đã thanh toán VNPay, cửa hàng sẽ liên hệ xử lý hoàn tiền; thao tác hủy không tự hoàn tiền.</p>
          <div class="st-form-group">
            <label class="st-form-label">Lý do hủy <span class="st-required">*</span></label>
            <select v-model="cancelReason" class="st-select">
              <option value="" disabled>Chọn lý do hủy đơn</option>
              <option v-for="reason in cancelReasonOptions" :key="reason" :value="reason">{{ reason }}</option>
            </select>
          </div>
          <div v-if="cancelReason" class="st-form-group">
            <label class="st-form-label">Thông tin bổ sung <span v-if="cancelReason === 'Khác'" class="st-required">*</span></label>
            <textarea v-model="cancelDetails" class="st-textarea" rows="3" placeholder="Bạn có thể ghi thêm chi tiết"></textarea>
          </div>
        </div>
        <div class="st-modal__footer">
          <button class="st-btn" :disabled="isSubmitting" @click="showCancelModal = false">Quay lại</button>
          <button class="st-btn st-btn--danger" :disabled="isSubmitting || !cancelReason || (cancelReason === 'Khác' && cancelDetails.trim().length < 5)" @click="submitCancelOrder">
            {{ isSubmitting ? 'Đang hủy...' : 'Xác nhận hủy đơn' }}
          </button>
        </div>
      </div>
    </div>
    </Transition>

    <Transition name="store-modal">
    <ReturnRequestDialog
      v-if="returnDialogOrder"
      :order="returnDialogOrder"
      @updated="updateReturnRequests"
      @close="returnDialogOrder = null"
    />
    </Transition>

  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useToast } from 'vue-toastification'
import { customerAPI } from '@/api/customerAPI'
import authService from '@/services/authService.js'
import { vnpayService } from '@/services/vnpayAPI.js'
import { imageUrl } from '@/services/productAPI.js'
import { reorderCustomerOrder } from '@/services/reorderService.js'
import { getShippingCarrierLabel } from '@/utils/shippingCarrier.js'
import { useModalBehavior } from '@/composables/useModalBehavior.js'
import ReturnRequestDialog from '@/components/ReturnRequestDialog.vue'

// Filter and sort options
const activeFilter = ref('all')
const sortBy = ref('date-desc')
const expandedOrders = ref([])
const loading = ref(false)
const error = ref('')
const searchQuery = ref('')
const selectedOrderId = ref(null)
const orderDetailsLoadingId = ref(null)
const orderDetailsErrorId = ref(null)
const orderDetailsErrorMessage = ref('')
const loadedOrderDetailIds = new Set()

// Pagination
const currentPage = ref(1)
const itemsPerPage = ref(5)

// Advanced features
const isRefreshing = ref(false)
const lastRefreshTime = ref(null)

// Route and toast for success messages
const route = useRoute()
const router = useRouter()
const toast = useToast()
const isAccountOverview = computed(() => route.name === 'account-purchase-history')

const showCancelModal = ref(false)
useModalBehavior(showCancelModal, () => { showCancelModal.value = false })
const cancelReason = ref('')
const cancelDetails = ref('')
const selectedOrder = ref(null)
const isSubmitting = ref(false)
const cancelReasonOptions = [
  'Đổi ý, không còn nhu cầu',
  'Chọn nhầm sản phẩm / màu / kích cỡ',
  'Đặt trùng đơn hàng',
  'Sai thông tin người nhận / địa chỉ',
  'Thời gian giao hàng không phù hợp',
  'Khác'
]
const buildOrderReason = (reason, details) => [reason, details.trim()].filter(Boolean).join(' — ')
const cleanCustomerNote = (note) => {
  const text = String(note || '').trim()
  const normalized = text.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[đĐ]/g, 'd').toLowerCase()
  return normalized === 'hoa don cho tu client' ? '' : text
}

// --- TRẠNG THÁI CHO CHỨC NĂNG MUA LẠI ---
const isLoadingMuaLai = ref(null)
const confirmingReceivedOrderId = ref(null)
const returnDialogOrder = ref(null)
useModalBehavior(computed(() => Boolean(returnDialogOrder.value)), () => { returnDialogOrder.value = null })

// Lấy thông tin khách hàng đăng nhập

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

const normalizeOrderItem = (item = {}) => {
  const sourceImage = item.anhSanPham || item.image || item.urlAnh || item.urlAnhSanPham
  const resolvedImage = sourceImage && sourceImage !== '/images/default-product.jpg'
    ? imageUrl(sourceImage)
    : FALLBACK_IMAGE

  return {
    ...item,
    idChiTietSanPham: item.idChiTietSanPham || item.chiTietSanPhamId || null,
    anhSanPham: resolvedImage,
    image: resolvedImage,
    soLuong: item.soLuong ?? item.quantity ?? 1,
    giaBan: item.giaBan ?? item.gia ?? item.price ?? 0
  }
}

// Khớp với bảng mã trạng thái của backend (HoaDonStatus).
// Gộp trạng thái vận chuyển thất bại vào “Đã hủy” và hoàn kho vào “Hoàn hàng” để giữ 6 nhóm như thiết kế.
const filterOptions = ref([
  { value: 'all', label: 'Tất cả' },
  { value: 'pending', label: 'Chờ xác nhận' },
  { value: 'shipping', label: 'Đang giao' },
  { value: 5, label: 'Đã hoàn thành' },
  { value: 'cancelled', label: 'Đã hủy' },
  { value: 'returns', label: 'Hoàn hàng' },
])

// Orders data from API
const orders = ref([])
const customerReturnRequests = ref([])
const returnHistoryWarning = ref('')

// Load customer order history
const loadOrderHistory = async () => {
  try {
    loading.value = true
    error.value = ''
    returnHistoryWarning.value = ''
    loadedOrderDetailIds.clear()

    if (!authService.isAuthenticated()) {
      error.value = 'Vui lòng đăng nhập để xem lịch sử đơn hàng'
      loading.value = false
      return
    }

    const [response, returnRequests] = await Promise.all([
      customerAPI.getOrderHistory(0, 50),
      customerAPI.getCustomerReturnRequests().catch((returnError) => {
        returnHistoryWarning.value = returnError.response?.data?.message || 'Không thể tải lịch sử phiếu đổi / trả lúc này.'
        return []
      })
    ])
    customerReturnRequests.value = Array.isArray(returnRequests)
      ? returnRequests
      : Array.isArray(returnRequests?.data) ? returnRequests.data : []
    const returnTicketsByInvoice = new Map()
    customerReturnRequests.value.forEach(ticket => {
      const key = String(ticket.maHoaDon || '')
      if (key) returnTicketsByInvoice.set(key, [...(returnTicketsByInvoice.get(key) || []), ticket])
    })

    if (response && response.success && response.data) {
      let orderData = response.data.data?.content || response.data.content || []

      // Filter out "Hóa đơn chờ" (status 0)
      orderData = orderData.filter(order => order.trangThai !== 0)

      if (Array.isArray(orderData) && orderData.length > 0) {
        orders.value = orderData.map(order => {
          return {
            id: order.id,
            ma: order.ma,
            date: order.ngayTao ? new Date(order.ngayTao).toLocaleString('vi-VN', {
              day: '2-digit', month: '2-digit', year: 'numeric',
              hour: '2-digit', minute: '2-digit', hour12: false,
              timeZone: 'Asia/Ho_Chi_Minh'
            }) : 'N/A',
            rawDate: order.ngayTao ? new Date(order.ngayTao) : new Date(0),
            status: mapBackendStatus(order.trangThai),
            paymentMethod: order.phuongThucThanhToan || '',
            total: order.tongTienSauGiam || order.tongTien || 0,
            subtotal: order.tongTien || 0,
            shippingFee: order.phiVanChuyen || 0,
            discount: (order.tongTien || 0) - (order.tongTienSauGiam || 0),
            customerName: order.tenKhachHang || 'N/A',
            customerPhone: order.soDienThoaiKhachHang || 'N/A',
            customerEmail: order.email || 'N/A',
            note: cleanCustomerNote(order.ghiChu),
            orderType: order.loaiDon || 'Online',
            returnRequests: returnTicketsByInvoice.get(String(order.ma || '')) || [],
            items: Array.isArray(order.items) ? order.items.map(normalizeOrderItem) : [],
            timeline: generateTimeline(order.trangThai, order.ngayTao),
            shipping: {
              address: order.diaChiKhachHang || 'Chưa có thông tin',
              method: getShippingCarrierLabel(order.donViVanChuyen) || 'Chưa được cửa hàng cập nhật',
              trackingCode: order.maVanDon || null,
              shipperName: order.tenShipper || null,
              shipperPhone: order.sdtShipper || null,
              fee: order.phiVanChuyen || 0
            }
          }
        })
      } else {
        orders.value = []
      }
    } else {
      error.value = 'Không thể tải dữ liệu đơn hàng'
      orders.value = []
    }
  } catch (err) {
    console.error('Error loading order history:', err)
    error.value = 'Không thể tải lịch sử đơn hàng: ' + (err.response?.data?.message || err.message)
    orders.value = []
  } finally {
    loading.value = false
  }
}

// Load order items details
const loadOrderItems = async (orderId) => {
  try {
    const response = await customerAPI.getOrderDetails(orderId)
    if (response.success && response.data) {
      if (response.data.items && Array.isArray(response.data.items) && response.data.items.length > 0) {
        return response.data.items.map(item => normalizeOrderItem({
          ...item,
          id: item.id,
          name: item.tenSanPham || item.name || 'Sản phẩm',
          details: `${item.tenMauSac || item.mauSac || 'N/A'} - ${item.tenKichCo || item.kichCo || 'N/A'}`,
          image: item.urlAnh || item.anhSanPham || FALLBACK_IMAGE,
          quantity: item.soLuong || 1,
          price: item.donGia || item.giaBan || 0,
          giaBan: item.donGia || item.giaBan || 0
        }))
      } else return []
    }
  } catch (err) {
    console.error('Error loading order items:', err)
    toast.warning('Không thể tải chi tiết sản phẩm từ server')
  }

  return []
}

const mapBackendStatus = (backendStatus) => {
  return backendStatus
}

// The order API provides its current status and creation time, but not a status-event log.
// Keep the Figma timeline layout without inventing intermediate timestamps/events.
const generateTimeline = (rawStatus, createdAt) => {
  const status = Number(rawStatus)
  const createdTime = createdAt && !Number.isNaN(new Date(createdAt).getTime())
    ? new Date(createdAt).toLocaleDateString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' })
    : ''
  const title = getStatusText(status)
  return [
    { title: 'Đặt hàng', description: 'Đơn hàng được ghi nhận trên hệ thống.', time: createdTime, completed: true },
    { title, description: 'Trạng thái hiện tại do hệ thống đơn hàng cung cấp; chưa có lịch sử chuyển trạng thái chi tiết.', time: '', completed: true }
  ]
}

const mapStatusHistory = (events) => (Array.isArray(events) ? events : []).map((event) => {
  const status = Number(event.trangThai)
  const statusLabel = getStatusText(status)
  const eventTime = event.thoiGian ? new Date(event.thoiGian) : null
  return {
    title: statusLabel === 'Không xác định' ? (event.hanhDong || 'Cập nhật đơn hàng') : statusLabel,
    description: event.hanhDong || '',
    time: eventTime && !Number.isNaN(eventTime.getTime())
      ? eventTime.toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh', day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit', hour12: false })
      : '',
    completed: true
  }
})

// Handle VNPay return from URL parameters
const handleVNPayReturn = () => {
  const urlParams = new URLSearchParams(window.location.search)
  const vnpayResult = vnpayService.handleVNPayReturn(urlParams)

  if (vnpayResult) {
    if (vnpayResult.success) {
      toast.success(vnpayResult.message, {
        timeout: 5000,
        position: 'top-center'
      })
      setTimeout(() => {
        loadOrderHistory()
      }, 1000)
    } else {
      toast.error(vnpayResult.message, {
        timeout: 5000,
        position: 'top-center'
      })
    }

    const cleanUrl = window.location.pathname
    window.history.replaceState({}, document.title, cleanUrl)
  }
}

// Initialize data
onMounted(() => {
  handleVNPayReturn()

  const paymentMethod = route.query.payment
  const paymentStatus = route.query.status

  if (paymentMethod && paymentStatus === 'success') {
    setTimeout(() => {
      if (paymentMethod === 'vnpay') {
        toast.success('Thanh toán VNPay thành công!')
      } else if (paymentMethod === 'cod') {
        toast.success('Đặt hàng COD thành công!')
      }
    }, 500)

    setTimeout(() => {
      refreshOrders()
    }, 2000)
  }

  loadOrderHistory()
})

// ====================================================
// LOGIC HỦY ĐƠN HÀNG
// ====================================================
const openCancelModal = (order) => {
  selectedOrder.value = order
  cancelReason.value = ''
  cancelDetails.value = ''
  showCancelModal.value = true
}

const submitCancelOrder = async () => {
  if (!cancelReason.value || (cancelReason.value === 'Khác' && cancelDetails.value.trim().length < 5) || !selectedOrder.value?.ma) return
  const reason = buildOrderReason(cancelReason.value, cancelDetails.value)
  isSubmitting.value = true
  try {
    await customerAPI.cancelPendingOrder(selectedOrder.value.ma, reason)
    showCancelModal.value = false
    toast.success('Đã hủy đơn hàng. Nếu đã thanh toán trước, cửa hàng sẽ liên hệ xử lý hoàn tiền.')
    await loadOrderHistory()
  } catch (error) {
    if (error.response?.status === 401) {
      toast.error('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại để tiếp tục hủy đơn.')
      router.push({ path: '/auth', query: { redirect: route.fullPath } })
      return
    }
    toast.error(error.response?.data?.message || error.message || 'Không thể hủy đơn hàng')
  } finally {
    isSubmitting.value = false
  }
}

// Computed properties
// Chỉ ẩn hóa đơn hủy khỏi tab Tất cả khi có đơn mới hơn chứa đủ đúng các
// biến thể trong hóa đơn đó. Bản gốc vẫn còn nguyên trong tab Đã hủy.
const supersededCancelledOrderIds = computed(() => {
  const activeOrders = orders.value.filter(order => [1, 2, 3, 4, 5, 7].includes(order.status))
  const replacedIds = new Set()

  for (const cancelledOrder of orders.value.filter(order => order.status === 6)) {
    const cancelledVariants = new Set((cancelledOrder.items || [])
      .map(item => Number(item.idChiTietSanPham))
      .filter(Number.isInteger))
    if (!cancelledVariants.size) continue

    const hasReplacement = activeOrders.some(candidate => {
      const isNewer = candidate.rawDate > cancelledOrder.rawDate ||
        (candidate.rawDate?.getTime?.() === cancelledOrder.rawDate?.getTime?.() && candidate.id > cancelledOrder.id)
      if (!isNewer) return false

      const replacementVariants = new Set((candidate.items || [])
        .map(item => Number(item.idChiTietSanPham))
        .filter(Number.isInteger))
      return [...cancelledVariants].every(id => replacementVariants.has(id))
    })

    if (hasReplacement) replacedIds.add(cancelledOrder.id)
  }

  return replacedIds
})

const filteredOrders = computed(() => {
  let filtered = activeFilter.value === 'all'
    ? orders.value.filter(order => !supersededCancelledOrderIds.value.has(order.id))
    : orders.value.slice()

  if (searchQuery.value.trim()) {
    const query = searchQuery.value.toLowerCase().trim()
    filtered = filtered.filter(order =>
      String(order.ma || '').toLowerCase().includes(query) ||
      order.id.toString().toLowerCase().includes(query) ||
      order.customerName?.toLowerCase().includes(query) ||
      order.customerPhone?.toLowerCase().includes(query)
    )
  }

  const matchingStatuses = {
    pending: [1, 2, 3],
    shipping: [4],
    cancelled: [6, 9],
    returns: [7, 8, 10]
  }
  if (activeFilter.value !== 'all') {
    filtered = activeFilter.value === 'returns'
      ? filtered.filter(order => order.returnRequests?.length > 0 || matchingStatuses.returns.includes(Number(order.status)))
      : matchingStatuses[activeFilter.value]
        ? filtered.filter(order => matchingStatuses[activeFilter.value].includes(Number(order.status)))
        : filtered.filter(order => Number(order.status) === Number(activeFilter.value))
  }

  filtered.sort((a, b) => {
    switch (sortBy.value) {
      case 'date-desc':
        if (b.rawDate - a.rawDate === 0) return (b.id || 0) - (a.id || 0)
        return b.rawDate - a.rawDate
      case 'date-asc':
        if (a.rawDate - b.rawDate === 0) return (a.id || 0) - (b.id || 0)
        return a.rawDate - b.rawDate
      case 'amount-desc':
        if (b.total - a.total === 0) return b.rawDate - a.rawDate
        return b.total - a.total
      case 'amount-asc':
        if (a.total - b.total === 0) return b.rawDate - a.rawDate
        return a.total - b.total
      default:
        if (b.rawDate - a.rawDate === 0) return (b.id || 0) - (a.id || 0)
        return b.rawDate - a.rawDate
    }
  })

  return filtered
})

const activeOrder = computed(() => {
  const start = (currentPage.value - 1) * itemsPerPage.value
  const visibleOrders = filteredOrders.value.slice(start, start + itemsPerPage.value)
  return visibleOrders.find(order => order.id === selectedOrderId.value) || visibleOrders[0] || null
})
const loadActiveOrderDetails = async (order) => {
  if (!order || loadedOrderDetailIds.has(order.id) || orderDetailsLoadingId.value === order.id) return
  orderDetailsLoadingId.value = order.id
  orderDetailsErrorId.value = null
  orderDetailsErrorMessage.value = ''
  try {
    const response = await customerAPI.getOrderDetails(order.ma || order.id)
    const detail = response?.data
    if (!response?.success || !detail) throw new Error(response?.message || 'Không tải được chi tiết hóa đơn.')

    const currentOrder = orders.value.find(item => item.id === order.id)
    if (!currentOrder) return
    const invoice = detail.order || {}
    currentOrder.items = Array.isArray(detail.items) ? detail.items.map(normalizeOrderItem) : currentOrder.items
    currentOrder.status = Number(invoice.trangThai ?? currentOrder.status)
    currentOrder.total = invoice.tongTienSauGiam ?? invoice.tongTien ?? currentOrder.total
    currentOrder.subtotal = invoice.tongTien ?? currentOrder.subtotal
    currentOrder.shippingFee = invoice.phiVanChuyen ?? currentOrder.shippingFee
    currentOrder.discount = Math.max(0, Number(currentOrder.subtotal || 0) - Number(currentOrder.total || 0))
    currentOrder.shipping = {
      ...currentOrder.shipping,
      method: getShippingCarrierLabel(invoice.donViVanChuyen) || currentOrder.shipping?.method || 'Chưa được cửa hàng cập nhật',
      trackingCode: invoice.maVanDon || currentOrder.shipping?.trackingCode || null,
      shipperName: invoice.tenShipper || currentOrder.shipping?.shipperName || null,
      shipperPhone: invoice.sdtShipper || currentOrder.shipping?.shipperPhone || null,
      fee: invoice.phiVanChuyen ?? currentOrder.shipping?.fee ?? 0
    }
    currentOrder.paymentMethod = invoice.phuongThucThanhToan || currentOrder.paymentMethod || ''
    const statusHistory = mapStatusHistory(detail.statusHistory)
    currentOrder.timeline = statusHistory.length
      ? statusHistory
      : generateTimeline(currentOrder.status, invoice.ngayTao || currentOrder.rawDate)
    loadedOrderDetailIds.add(order.id)
  } catch (detailError) {
    orderDetailsErrorId.value = order.id
    orderDetailsErrorMessage.value = detailError.response?.data?.message || detailError.message || 'Không tải được chi tiết hóa đơn.'
  } finally {
    if (orderDetailsLoadingId.value === order.id) orderDetailsLoadingId.value = null
  }
}
watch([activeOrder, isAccountOverview], ([order, accountOverview]) => {
  if (order && !accountOverview) loadActiveOrderDetails(order)
}, { immediate: true })
const canRequestReturn = (order) => {
  const orderType = String(order?.orderType || '').trim().toLocaleLowerCase('vi-VN')
  return Number(order?.status) === 5 && !['tại quầy', 'tai quay', 'tai_quay', 'pos'].includes(orderType)
}
const updateReturnRequests = (tickets) => {
  const code = String(returnDialogOrder.value?.ma || '')
  if (!code || !Array.isArray(tickets)) return
  customerReturnRequests.value = [
    ...customerReturnRequests.value.filter(ticket => String(ticket.maHoaDon || '') !== code),
    ...tickets
  ]
  const order = orders.value.find(item => String(item.ma || '') === code)
  if (order) order.returnRequests = tickets
}
const RETURN_STATUS_TEXT = { CHO_DUYET: 'Chờ cửa hàng duyệt', CAN_BO_SUNG: 'Cần bổ sung', DA_DUYET: 'Đã duyệt', HOAN_TAT: 'Hoàn tất', TU_CHOI: 'Từ chối', DA_HUY: 'Đã hủy' }
const getReturnStatusText = (status) => RETURN_STATUS_TEXT[status] || status || 'Chưa rõ trạng thái'
const getReturnStatusDescription = (status) => ({
  CHO_DUYET: 'Cửa hàng sẽ kiểm tra yêu cầu và tình trạng món hàng trước khi duyệt.',
  CAN_BO_SUNG: 'Cửa hàng đang chờ bạn bổ sung ảnh hoặc thông tin trong mục đơn hàng.',
  DA_DUYET: 'Yêu cầu đã được duyệt; cửa hàng đang xử lý giao nhận và khoản chênh lệch nếu có.',
  HOAN_TAT: 'Phiếu đã được xử lý xong. Hàng được cửa hàng xác nhận đạt chuẩn đã được cộng lại vào tồn kho; hàng lỗi không được nhập lại. Hóa đơn gốc vẫn giữ trạng thái riêng.',
  TU_CHOI: 'Yêu cầu không được chấp nhận. Xem ghi chú của cửa hàng bên dưới.',
  DA_HUY: 'Yêu cầu đã được khách hàng hủy khi còn chờ duyệt.'
}[status] || 'Trạng thái phiếu đổi/trả được cập nhật riêng với trạng thái hóa đơn.')
const getReturnActionText = (action) => ({
  TAO_YEU_CAU: 'Tạo yêu cầu', KIEM_TRA_HANG: 'Kiểm tra hàng', DUYET_YEU_CAU: 'Đã duyệt',
  YEU_CAU_BO_SUNG: 'Cửa hàng yêu cầu bổ sung', KHACH_BO_SUNG: 'Đã gửi bổ sung', TU_CHOI_YEU_CAU: 'Từ chối yêu cầu',
  KHACH_HUY_YEU_CAU: 'Đã hủy yêu cầu', CAP_NHAT_BAN_GIAO: 'Hướng dẫn bàn giao',
  GHI_NHAN_QUYET_TOAN: 'Ghi nhận quyết toán', HOAN_TAT_YEU_CAU: 'Hoàn tất',
  'TRẠNG THÁI KHI TRIỂN KHAI NHẬT KÝ': 'Trạng thái hiện tại trước khi bật nhật ký'
}[action] || String(action || '').replaceAll('_', ' '))
const formatReturnDate = (value) => {
  if (!value) return 'Chưa có'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? 'Chưa có' : date.toLocaleString('vi-VN', { dateStyle: 'short', timeStyle: 'short', timeZone: 'Asia/Ho_Chi_Minh' })
}
watch(filteredOrders, (nextOrders) => {
  currentPage.value = 1
  selectedOrderId.value = nextOrders[0]?.id || null
}, { immediate: true })

watch(() => route.query.orderCode, (code) => {
  if (code) {
    activeFilter.value = 'all'
    searchQuery.value = String(code)
  }
}, { immediate: true })

// Pagination computed properties
const totalPages = computed(() => Math.ceil(filteredOrders.value.length / itemsPerPage.value))

const paginatedOrders = computed(() => {
  const start = (currentPage.value - 1) * itemsPerPage.value
  const end = start + itemsPerPage.value
  return filteredOrders.value.slice(start, end)
})

const visiblePages = computed(() => {
  const total = totalPages.value
  const current = currentPage.value
  const delta = 2
  const range = []

  for (let i = Math.max(2, current - delta); i <= Math.min(total - 1, current + delta); i++) {
    range.push(i)
  }

  if (current - delta > 2) range.unshift('...')
  if (current + delta < total - 1) range.push('...')

  range.unshift(1)
  if (total > 1) range.push(total)

  return range.filter((item, index, arr) => arr.indexOf(item) === index)
})

// Methods
const formatCurrency = (amount) => {
  return new Intl.NumberFormat('vi-VN', {
    style: 'currency',
    currency: 'VND'
  }).format(amount)
}

const getColorCode = (colorName) => {
  const colorMap = {
    'Đỏ': '#ef4444', 'Xanh': '#3b82f6', 'Vàng': '#eab308', 'Đen': '#1f2937', 'Trắng': '#f9fafb',
    'Xám': '#6b7280', 'Hồng': '#ec4899', 'Tím': '#8b5cf6', 'Cam': '#f97316', 'Nâu': '#a3a3a3',
    'Xanh lá': '#22c55e', 'Xanh dương': '#3b82f6'
  }
  return colorMap[colorName] || '#9ca3af'
}

const getStatusClass = (status) => {
  const classes = {
    0: 'st-status--wait',
    1: 'st-status--wait',
    2: 'st-status--work',
    3: 'st-status--work',
    4: 'st-status--ship',
    5: 'st-status--done',
    6: 'st-status--stop',
    7: 'st-status--work',
    8: 'st-status--stop',
    9: 'st-status--stop', // Giao thất bại
    10: 'st-status--stop',
    'delivered': 'st-status--done',
    'shipped': 'st-status--ship',
    'processing': 'st-status--work',
    'cancelled': 'st-status--stop'
  }
  return classes[status] || 'st-status--wait'
}

const getStatusText = (status) => {
  const texts = {
    0: 'Hóa đơn chờ', 1: 'Chờ xác nhận', 2: 'Đã xác nhận', 3: 'Chờ vận chuyển',
    4: 'Đang vận chuyển', 5: 'Đã hoàn thành', 6: 'Đã hủy', 7: 'Yêu cầu hoàn hàng',
    8: 'Đã hoàn hàng', 9: 'Giao thất bại', 10: 'Đã hoàn kho',
    'delivered': 'Đã hoàn thành', 'shipped': 'Đang vận chuyển',
    'processing': 'Chờ xử lý', 'cancelled': 'Đã hủy'
  }
  return texts[status] || 'Không xác định'
}

const getProgressText = (status) => {
  const texts = {
    0: 'Hóa đơn chờ', 1: 'Chờ xác nhận', 2: 'Đã xác nhận', 3: 'Chờ vận chuyển',
    4: 'Đang vận chuyển', 5: 'Hoàn thành', 6: 'Đã hủy', 7: 'Đang xử lý',
    8: 'Đã kết thúc', 9: 'Giao thất bại', 10: 'Đã hoàn kho',
    'delivered': 'Hoàn thành', 'shipped': 'Đang vận chuyển',
    'processing': 'Đang chuẩn bị', 'cancelled': 'Đã hủy'
  }
  return texts[status] || 'Không xác định'
}

const getProgressBarClass = (status) => {
  const classes = {
    0: 'st-progress__bar--wait', 1: 'st-progress__bar--wait', 2: 'st-progress__bar--work',
    3: 'st-progress__bar--work', 4: 'st-progress__bar--ship', 5: 'st-progress__bar--done',
    6: 'st-progress__bar--stop', 7: 'st-progress__bar--work', 8: 'st-progress__bar--done',
    9: 'st-progress__bar--stop', 10: 'st-progress__bar--stop',
    'delivered': 'st-progress__bar--done', 'shipped': 'st-progress__bar--ship',
    'processing': 'st-progress__bar--work', 'cancelled': 'st-progress__bar--stop'
  }
  return classes[status] || 'st-progress__bar--wait'
}

const getProgressWidth = (status) => {
  const widths = {
    0: '10%', 1: '20%', 2: '40%', 3: '60%', 4: '80%', 5: '100%', 
    6: '0%', 7: '100%', 8: '100%', 9: '80%', 10: '100%',
    'delivered': '100%', 'shipped': '75%', 'processing': '25%', 'cancelled': '0%'
  }
  return widths[status] || '0%'
}

const getOrderCountByStatus = (status) => {
  if (status === 'all') return orders.value.length - supersededCancelledOrderIds.value.size
  const matchingStatuses = { pending: [1, 2, 3], shipping: [4], cancelled: [6, 9], returns: [7, 8, 10] }
  if (status === 'returns') return orders.value.filter(order => order.returnRequests?.length > 0 || matchingStatuses.returns.includes(Number(order.status))).length
  if (matchingStatuses[status]) return orders.value.filter(order => matchingStatuses[status].includes(Number(order.status))).length
  return orders.value.filter(order => Number(order.status) === Number(status)).length
}

const toggleOrderDetails = async (orderId) => {
  if (!Array.isArray(expandedOrders.value)) expandedOrders.value = []
  const index = expandedOrders.value.indexOf(orderId)
  if (index > -1) {
    expandedOrders.value.splice(index, 1)
  } else {
    expandedOrders.value.push(orderId)

    const order = orders.value.find(o => o.id === orderId)
    const items = Array.isArray(order?.items) ? order.items : []
    const firstItemName = String(items[0]?.name || items[0]?.tenSanPham || '')
    if (items.length === 1 && firstItemName.includes('Sản phẩm trong đơn hàng')) {
      try {
        const detailedItems = await loadOrderItems(order.ma || orderId)
        order.items = detailedItems
      } catch (err) {
        console.error('Error loading detailed items:', err)
        toast.error('Không thể tải chi tiết sản phẩm')
      }
    }
  }
}

// ====================================================
// LOGIC XỬ LÝ MUA LẠI ĐƠN HÀNG
// ====================================================
const reorderItems = async (order) => {
  try {
    isLoadingMuaLai.value = order.id
    const result = await reorderCustomerOrder(order.ma)
    toast.success(`Đã thêm ${result.itemCount} sản phẩm vào giỏ hàng!`)
    await router.push('/cart')
  } catch (error) {
    console.error('Lỗi mua lại đơn hàng:', error)
    const errorMsg = error.response?.data?.message || error.message || 'Có lỗi xảy ra khi mua lại đơn hàng!'
    toast.error(errorMsg)
  } finally {
    isLoadingMuaLai.value = null
  }
}

const trackOrder = async (order) => {
  if (!expandedOrders.value.includes(order.id)) await toggleOrderDetails(order.id)
  if (order.shipping?.trackingCode) {
    toast.info(`Mã vận đơn: ${order.shipping.trackingCode}`)
  } else {
    toast.info('Đã mở tiến độ đơn hàng; cửa hàng chưa cập nhật mã vận đơn')
  }
}

const confirmDeliveryReceived = async (order) => {
  if (!order?.ma || !window.confirm(`Xác nhận bạn đã nhận đủ hàng của đơn ${order.ma}?`)) return
  confirmingReceivedOrderId.value = order.id
  try {
    await customerAPI.confirmOrderReceived(order.ma)
    toast.success('Đã xác nhận nhận hàng. Cảm ơn bạn!')
    await loadOrderHistory()
  } catch (error) {
    if (error.response?.status === 401) {
      toast.error('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại để xác nhận nhận hàng.')
      router.push({ path: '/auth', query: { redirect: route.fullPath } })
      return
    }
    toast.error(error.response?.data?.message || error.response?.data || error.message || 'Không thể xác nhận đã nhận hàng')
  } finally {
    confirmingReceivedOrderId.value = null
  }
}

const contactSupport = (order) => {
  if (window.Tawk_API && typeof window.Tawk_API.maximize === 'function') {
    window.Tawk_API.maximize();
    window.Tawk_API.addEvent('yeu_cau_ho_tro_don_hang', {
      "Ma_Don_Hang": order.ma || order.id,
      "Ten_Khach_Hang": order.customerName,
      "Trang_Thai_Don": getStatusText(order.status),
      "Tong_Tien": formatCurrency(order.total)
    }, function(error) {
      if (error) console.error("Lỗi gửi event Tawk:", error);
    });
  } else {
    toast.warning('Đang tải khung chat, bạn vui lòng thử lại sau giây lát hoặc tải lại trang!');
  }
}

const refreshOrders = async () => {
  isRefreshing.value = true
  try {
    await loadOrderHistory()
    if (error.value) {
      toast.error(error.value)
      return
    }
    lastRefreshTime.value = new Date().toLocaleTimeString('vi-VN')
    toast.success('Đã cập nhật danh sách đơn hàng')
  } catch (err) {
    toast.error('Không thể làm mới danh sách đơn hàng')
  } finally {
    isRefreshing.value = false
  }
}

const quickStats = computed(() => {
  const total = orders.value.length
  const completed = orders.value.filter(o => o.status === 'delivered' || o.status === 5).length
  const processing = orders.value.filter(o => ['processing', 1, 2, 3, 4].includes(o.status)).length
  const cancelled = orders.value.filter(o => o.status === 'cancelled' || o.status === 6).length
  return { total, completed, processing, cancelled }
})

const accountRecentOrders = computed(() => [...orders.value]
  .sort((a, b) => b.rawDate - a.rawDate || (b.id || 0) - (a.id || 0))
  .slice(0, 5))

watch(currentPage, (page) => {
  const start = (page - 1) * itemsPerPage.value
  selectedOrderId.value = filteredOrders.value[start]?.id || null
})

watch([activeFilter, searchQuery], () => {
  currentPage.value = 1
})

let refreshInterval = null
onMounted(() => {
  refreshInterval = setInterval(() => {
    if (!loading.value && !isRefreshing.value) {
      refreshOrders()
    }
  }, 5 * 60 * 1000)
})

onUnmounted(() => {
  if (refreshInterval) {
    clearInterval(refreshInterval)
  }
})
</script>

<style scoped>
/* Phông chữ giao diện được nạp dùng chung từ index.html. */

.fg-account-orders { color: #1c1917; padding: 0.5rem 0 2rem; }
.fg-account-orders__header { display: flex; align-items: flex-end; justify-content: space-between; gap: 1.5rem; margin-bottom: 1.5rem; }
.fg-account-orders__eyebrow { margin: 0 0 0.35rem; color: #a8372a; font-size: 0.72rem; font-weight: 800; letter-spacing: 0.2em; text-transform: uppercase; }
.fg-account-orders__header h1 { margin: 0; font-family: var(--fg-serif); font-size: clamp(2.2rem, 3.6vw, 3.2rem); font-weight: 500; letter-spacing: -0.025em; line-height: 1.08; }
.fg-account-orders__header p:not(.fg-account-orders__eyebrow) { margin: 0.5rem 0 0; color: #78716c; font-size: 0.9rem; }
.fg-account-orders__all, .fg-account-order__aside a { color: #a8372a; font-size: 0.86rem; font-weight: 750; text-decoration: none; white-space: nowrap; }
.fg-account-orders__all:hover, .fg-account-order__aside a:hover { text-decoration: underline; }
.fg-account-orders__stats { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); margin-bottom: 1.5rem; border: 1px solid #e7e5e4; border-radius: 0.65rem; background: #fff; }
.fg-account-orders__stats > div { display: flex; flex-direction: column; gap: 0.2rem; padding: 1rem 1.25rem; }
.fg-account-orders__stats > div + div { border-left: 1px solid #e7e5e4; }
.fg-account-orders__stats strong { font-size: 1.45rem; line-height: 1.1; }
.fg-account-orders__stats span, .fg-account-order__meta { color: #78716c; font-size: 0.82rem; }
.fg-account-orders__list { display: grid; gap: 0.75rem; }
.fg-account-order { display: flex; align-items: center; justify-content: space-between; gap: 1.25rem; padding: 1rem 1.1rem; border: 1px solid #e7e5e4; border-radius: 0.65rem; background: #fff; }
.fg-account-order__main { min-width: 0; }
.fg-account-order__heading { display: flex; align-items: center; flex-wrap: wrap; gap: 0.65rem; }
.fg-account-order__heading > strong { font-size: 0.95rem; }
.fg-account-order__meta { margin: 0.4rem 0 0; }
.fg-account-order__product { overflow: hidden; margin: 0.35rem 0 0; color: #57534e; font-size: 0.86rem; text-overflow: ellipsis; white-space: nowrap; }
.fg-account-order__aside { display: flex; flex: 0 0 auto; flex-direction: column; align-items: flex-end; gap: 0.45rem; }
.fg-account-order__aside > strong { font-size: 0.95rem; }
.fg-account-orders__state { display: grid; justify-items: center; gap: 0.55rem; padding: 3rem 1rem; border: 1px solid #e7e5e4; border-radius: 0.65rem; background: #fff; text-align: center; }
.fg-account-orders__state strong { font-size: 1.2rem; }
.fg-account-orders__state p { margin: 0; color: #78716c; }
.fg-account-orders__state a, .fg-account-orders__state button { color: #a8372a; font-weight: 700; text-decoration: none; }
.fg-account-orders__state button { padding: 0.45rem 0.8rem; border: 1px solid #e7e5e4; border-radius: 0.4rem; background: #fff; cursor: pointer; }
.fg-account-orders__state.is-error { color: #991b1b; }
@media (max-width: 640px) {
  .fg-account-orders__header { align-items: flex-start; flex-direction: column; gap: 0.8rem; }
  .fg-account-orders__stats > div { padding: 0.8rem 0.65rem; }
  .fg-account-orders__stats strong { font-size: 1.2rem; }
  .fg-account-orders__stats span { font-size: 0.72rem; }
  .fg-account-order { align-items: flex-start; flex-direction: column; gap: 0.8rem; }
  .fg-account-order__aside { width: 100%; flex-direction: row; align-items: center; justify-content: space-between; }
  .fg-account-order__product { max-width: calc(100vw - 4rem); }
}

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
  --work: #b45309;
  --ship: #1b3bff;
  min-height: 100vh;
  background: var(--mist);
}

.st-container { width: 100%; max-width: 1200px; margin: 0 auto; padding: 0 1.25rem; }

/* ===== Header ===== */
.st-head { position: relative; overflow: hidden; background: var(--ink); background-image: repeating-linear-gradient(115deg, rgba(255, 255, 255, 0.022) 0 2px, transparent 2px 74px); padding: 3rem 0 2.5rem; }
.st-head__jersey { position: absolute; top: 50%; right: 3rem; transform: translateY(-50%); font-family: 'Be Vietnam Pro', sans-serif; font-weight: 800; font-size: clamp(7rem, 16vw, 13rem); line-height: 0.8; color: transparent; -webkit-text-stroke: 2px rgba(255, 255, 255, 0.08); pointer-events: none; user-select: none; }
.st-head__inner { position: relative; z-index: 1; display: flex; flex-wrap: wrap; align-items: flex-end; justify-content: space-between; gap: 1.25rem; }
.st-eyebrow { display: flex; align-items: center; gap: 0.75rem; margin-bottom: 0.8rem; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.85rem; letter-spacing: 0.22em; text-transform: uppercase; color: var(--strike); }
.st-eyebrow__bar { width: 2.5rem; height: 3px; background: var(--strike); }
.st-display { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: clamp(2.25rem, 5vw, 3.5rem); line-height: 1.05; text-transform: uppercase; color: var(--chalk); margin: 0 0 0.6rem; }
.st-lead { font-family: 'Be Vietnam Pro', sans-serif; font-size: 1rem; color: var(--steel); margin: 0; }

.st-head__actions { display: flex; flex-wrap: wrap; align-items: center; gap: 1rem; }
.st-head__count { display: flex; align-items: center; gap: 0.4rem; font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.9rem; color: var(--steel); }
.st-head__count svg { width: 1.1rem; height: 1.1rem; }
.st-refresh { display: inline-flex; align-items: center; gap: 0.5rem; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.85rem; letter-spacing: 0.05em; text-transform: uppercase; color: var(--chalk); background: transparent; border: 1px solid rgba(255,255,255,0.25); border-radius: 2px; padding: 0.6rem 1.1rem; cursor: pointer; transition: all 0.2s ease; }
.st-refresh svg { width: 1rem; height: 1rem; }
.st-refresh svg.is-spinning { animation: st-spin 0.8s linear infinite; }
.st-refresh:hover:not(:disabled) { background: var(--strike); border-color: var(--strike); }
.st-refresh:disabled { opacity: 0.5; cursor: not-allowed; }
.st-head__time { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.78rem; color: var(--steel); }

/* ===== Body ===== */
.st-body { padding: 2rem 1.25rem 4rem; display: flex; flex-direction: column; gap: 1.5rem; }

/* Stats */
.st-stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(11rem, 1fr)); gap: 1rem; }
.st-stat { display: flex; align-items: center; gap: 0.9rem; background: var(--chalk); border: 1px solid var(--line); padding: 1.1rem; }
.st-stat__icon { width: 2.5rem; height: 2.5rem; flex-shrink: 0; display: grid; place-items: center; background: #eef0ff; color: var(--cobalt); border-radius: 4px; }
.st-stat__icon svg { width: 1.2rem; height: 1.2rem; }
.st-stat__icon--done { background: #eafbf1; color: var(--done); }
.st-stat__icon--work { background: #fff6e5; color: var(--work); }
.st-stat__icon--stop { background: #f8efec; color: var(--strike); }
.st-stat__icon--other { background: #f1f5f9; color: #475569; }
.st-stat__label { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.8rem; color: var(--slate); margin: 0; }
.st-stat__value { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 800; font-size: 1.4rem; color: var(--ink); margin: 0; }
.st-stat__value--done { color: var(--done); }
.st-stat__value--work { color: var(--work); }
.st-stat__value--stop { color: var(--strike); }
.st-stat__value--other { color: #475569; }

/* Toolbar */
.st-toolbar { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 1rem; background: var(--chalk); border: 1px solid var(--line); padding: 1rem; }
.st-tabs { display: flex; flex-wrap: wrap; gap: 0.4rem; }
.st-tab { display: inline-flex; align-items: center; gap: 0.4rem; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.8rem; letter-spacing: 0.04em; text-transform: uppercase; color: var(--slate); background: var(--mist); border: 1px solid transparent; border-radius: 2px; padding: 0.45rem 0.75rem; cursor: pointer; transition: all 0.2s ease; }
.st-tab:hover { color: var(--ink); }
.st-tab.is-active { background: var(--ink); color: var(--chalk); }
.st-tab__count { font-size: 0.7rem; padding: 0.05rem 0.4rem; border-radius: 999px; background: rgba(255,255,255,0.2); }
.st-tab:not(.is-active) .st-tab__count { background: var(--line); }

.st-toolbar__right { display: flex; align-items: center; gap: 0.6rem; }
.st-field { position: relative; display: flex; align-items: center; }
.st-field__icon { position: absolute; left: 0.65rem; width: 0.9rem; height: 0.9rem; color: var(--steel); pointer-events: none; }
.st-input, .st-select { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.82rem; color: var(--ink); background: var(--mist); border: 1px solid var(--line); border-radius: 2px; padding: 0.5rem 0.7rem; }
.st-input { padding-left: 2.1rem; width: 10rem; }
.st-input:focus, .st-select:focus { outline: none; border-color: var(--strike); }

/* Orders */
.st-orders { display: flex; flex-direction: column; gap: 1.25rem; }
.st-order { position: relative; background: var(--chalk); border: 1px solid var(--line); border-left: 4px solid var(--ink); padding: 1.5rem; }
.st-order--newest { border-left-color: var(--done); padding-top: 2.85rem; }
.st-order__flag { position: absolute; top: 1rem; right: 1rem; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.72rem; letter-spacing: 0.08em; text-transform: uppercase; background: var(--done); color: var(--chalk); padding: 0.25rem 0.7rem; border-radius: 999px; }

.st-order__top { display: flex; flex-wrap: wrap; justify-content: space-between; gap: 1rem; margin-bottom: 1.25rem; }
.st-order__top-left { display: flex; align-items: flex-start; gap: 1rem; }
.st-order__icon { width: 2.75rem; height: 2.75rem; flex-shrink: 0; display: grid; place-items: center; background: var(--mist); color: var(--cobalt); border-radius: 4px; }
.st-order__icon svg { width: 1.3rem; height: 1.3rem; }
.st-order__title-row { display: flex; align-items: center; gap: 0.6rem; margin-bottom: 0.4rem; }
.st-order__code { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 800; font-size: 1.15rem; color: var(--ink); margin: 0; }
.st-chip { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.68rem; letter-spacing: 0.06em; text-transform: uppercase; padding: 0.2rem 0.55rem; background: #eef0ff; color: var(--cobalt); border-radius: 999px; }
.st-order__meta { display: flex; flex-wrap: wrap; gap: 1rem; font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.82rem; color: var(--slate); }
.st-order__meta span { display: inline-flex; align-items: center; gap: 0.35rem; }
.st-order__meta svg { width: 1rem; height: 1rem; color: var(--steel); }

.st-order__top-right { text-align: right; }
.st-order__price { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 800; font-size: 1.4rem; color: var(--ink); margin: 0.4rem 0 0; }
.st-order__price--old { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.78rem; color: var(--steel); text-decoration: line-through; margin: 0.15rem 0 0; }

.st-status { display: inline-block; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.72rem; letter-spacing: 0.1em; text-transform: uppercase; padding: 0.28rem 0.65rem; white-space: nowrap; color: var(--chalk); background: var(--steel); }
.st-status--done { background: var(--done); }
.st-status--ship { background: var(--ship); }
.st-status--work { background: var(--work); }
.st-status--stop { background: var(--strike); }
.st-status--wait { background: var(--steel); }

/* Preview */
.st-preview { background: var(--mist); padding: 1rem; margin-bottom: 1.1rem; }
.st-preview__head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.75rem; }
.st-preview__head h6 { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.88rem; text-transform: uppercase; color: var(--slate); margin: 0; }
.st-link { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.8rem; letter-spacing: 0.04em; text-transform: uppercase; color: var(--cobalt); background: none; border: none; cursor: pointer; padding: 0; }
.st-preview-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(10rem, 1fr)); gap: 0.6rem; }
.st-preview-item { display: flex; align-items: center; gap: 0.6rem; background: var(--chalk); border: 1px solid var(--line); padding: 0.5rem; }
.st-preview-item__img-wrap { position: relative; flex-shrink: 0; }
.st-preview-item__img-wrap img { width: 2.5rem; height: 2.5rem; object-fit: cover; border: 1px solid var(--line); }
.st-preview-item__qty-badge { position: absolute; top: -0.4rem; right: -0.4rem; background: var(--ink); color: var(--chalk); font-size: 0.62rem; font-weight: 700; min-width: 1.1rem; height: 1.1rem; border-radius: 999px; display: grid; place-items: center; }
.st-preview-item__name { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.8rem; font-weight: 600; color: var(--ink); margin: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 8rem; }
.st-preview-item__tags { display: flex; align-items: center; gap: 0.3rem; margin: 0.2rem 0; }
.st-color-dot { width: 0.7rem; height: 0.7rem; border-radius: 50%; border: 1px solid var(--line); display: inline-block; }
.st-preview-item__size { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.65rem; font-weight: 700; background: var(--mist); padding: 0.05rem 0.35rem; border-radius: 2px; color: var(--slate); }
.st-preview-item__price { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.78rem; color: var(--strike); margin: 0; }
.st-preview-more { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 0.2rem; background: var(--chalk); border: 2px dashed var(--line); cursor: pointer; padding: 0.5rem; color: var(--slate); transition: all 0.2s ease; }
.st-preview-more:hover { border-color: var(--cobalt); color: var(--cobalt); }
.st-preview-more svg { width: 1rem; height: 1rem; }
.st-preview-more span { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.72rem; }

/* Progress */
.st-progress { margin-bottom: 1.1rem; }
.st-progress__label { display: flex; justify-content: space-between; font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.78rem; color: var(--steel); margin-bottom: 0.4rem; }
.st-progress__value { color: var(--cobalt); font-weight: 600; }
.st-progress__track { width: 100%; height: 0.4rem; background: var(--mist); border-radius: 999px; overflow: hidden; }
.st-progress__bar { height: 100%; border-radius: 999px; transition: width 0.5s ease; background: var(--steel); }
.st-progress__bar--wait { background: var(--steel); }
.st-progress__bar--work { background: var(--work); }
.st-progress__bar--ship { background: var(--ship); }
.st-progress__bar--done { background: var(--done); }
.st-progress__bar--stop { background: var(--strike); }

/* Actions */
.st-order__actions { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 0.75rem; padding-top: 1.1rem; border-top: 1px solid var(--line); }
.st-expand-btn { display: inline-flex; align-items: center; gap: 0.4rem; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.85rem; letter-spacing: 0.04em; text-transform: uppercase; color: var(--cobalt); background: transparent; border: none; cursor: pointer; padding: 0.4rem 0.6rem; }
.st-expand-btn svg { width: 1rem; height: 1rem; }
.st-order__buttons { display: flex; flex-wrap: wrap; gap: 0.5rem; }

.st-btn { display: inline-flex; align-items: center; gap: 0.4rem; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.82rem; letter-spacing: 0.04em; text-transform: uppercase; border: 1px solid var(--line); border-radius: 2px; padding: 0.55rem 1rem; cursor: pointer; text-decoration: none; background: var(--mist); color: var(--ink); transition: all 0.2s ease; }
.st-btn svg { width: 1rem; height: 1rem; }
.st-btn:hover { border-color: var(--ink); }
.st-btn:disabled { opacity: 0.6; cursor: not-allowed; }
.st-btn--primary { background: var(--ink); border-color: var(--ink); color: var(--chalk); }
.st-btn--primary:hover { background: var(--strike); border-color: var(--strike); }
.st-btn--done { background: var(--done); border-color: var(--done); color: var(--chalk); }
.st-btn--work { background: #fff6e5; border-color: #fbd38d; color: var(--work); }
.st-btn--danger { background: var(--strike); border-color: var(--strike); color: var(--chalk); }
.st-btn--danger:hover { background: #d92e0f; border-color: #d92e0f; }

/* Expanded */
.st-order__expanded { margin-top: 1.25rem; padding-top: 1.25rem; border-top: 2px solid var(--ink); display: flex; flex-direction: column; gap: 1.5rem; }
.st-detail-section__title { display: flex; align-items: center; gap: 0.5rem; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 1rem; text-transform: uppercase; color: var(--ink); margin: 0 0 1rem; }
.st-detail-section__title svg { width: 1.2rem; height: 1.2rem; color: var(--steel); }

.st-items { display: flex; flex-direction: column; gap: 0.75rem; }
.st-item { display: flex; align-items: center; gap: 1rem; padding: 0.9rem; background: var(--mist); border: 1px solid var(--line); }
.st-item__img { width: 3.75rem; height: 3.75rem; object-fit: cover; border: 1px solid var(--line); flex-shrink: 0; }
.st-item__info { flex: 1; min-width: 0; }
.st-item__name { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 600; color: var(--ink); margin: 0 0 0.2rem; }
.st-item__code { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.8rem; color: var(--steel); margin: 0 0 0.4rem; }
.st-item__tags { display: flex; flex-wrap: wrap; gap: 0.35rem; margin-bottom: 0.3rem; }
.st-tag { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.68rem; letter-spacing: 0.04em; text-transform: uppercase; padding: 0.2rem 0.6rem; border-radius: 999px; background: var(--chalk); color: var(--slate); }
.st-tag--cobalt { background: #eef0ff; color: var(--cobalt); }
.st-tag--done { background: #eafbf1; color: var(--done); }
.st-item__qty { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.82rem; color: var(--slate); margin: 0; }
.st-item__price { text-align: right; white-space: nowrap; }
.st-item__unit { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.78rem; color: var(--steel); margin: 0; }
.st-item__total { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 800; font-size: 1.05rem; color: var(--ink); margin: 0.2rem 0 0; }

.st-grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(14rem, 1fr)); gap: 1.25rem; }
.st-detail-block { background: var(--mist); padding: 1.25rem; }
.st-detail-block--accent { background: #f8efec; }
.st-detail-block__title { display: flex; align-items: center; gap: 0.5rem; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.95rem; text-transform: uppercase; color: var(--ink); margin: 0 0 0.9rem; }
.st-detail-block__title svg { width: 1.1rem; height: 1.1rem; color: var(--steel); }
.st-detail-block__hint { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.78rem; color: var(--steel); margin: 0.5rem 0 0.1rem; }
.st-detail-block__value { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 600; color: var(--ink); margin: 0; }
.st-detail-block__value--accent { color: var(--strike); }
.st-detail-block__sub { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.85rem; color: var(--slate); margin: 0; }
.st-delivery-confirm-note { grid-column: 1 / -1; padding: 0.7rem 0.85rem; border-radius: 0.6rem; background: #eff6ff; color: #1d4ed8; font-size: 0.88rem; }

.st-rows { display: flex; flex-direction: column; gap: 0.5rem; }
.st-row { display: flex; justify-content: space-between; gap: 1rem; font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.85rem; }
.st-row__label { color: var(--slate); }
.st-row__value { color: var(--ink); font-weight: 600; }
.st-row__value--done { color: var(--done); }
.st-row--total { padding-top: 0.6rem; border-top: 1px solid rgba(16,20,26,0.15); font-weight: 700; color: var(--ink); }
.st-row__grand { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 800; font-size: 1.25rem; color: var(--strike); }

/* Timeline */
.st-timeline { display: flex; flex-direction: column; }
.st-timeline__step { display: flex; align-items: flex-start; gap: 1rem; }
.st-timeline__rail { display: flex; flex-direction: column; align-items: center; }
.st-timeline__dot { width: 0.75rem; height: 0.75rem; border-radius: 50%; background: var(--line); }
.st-timeline__dot.is-done { background: var(--done); }
.st-timeline__line { width: 2px; height: 2rem; margin-top: 0.3rem; background: var(--line); }
.st-timeline__line.is-done { background: var(--done); }
.st-timeline__body { flex: 1; padding-bottom: 1rem; }
.st-timeline__head { display: flex; justify-content: space-between; gap: 1rem; }
.st-timeline__head h6 { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 600; color: var(--steel); margin: 0; }
.st-timeline__head h6.is-done { color: var(--done); }
.st-timeline__head span { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.8rem; color: var(--steel); }
.st-timeline__body p { font-family: 'Be Vietnam Pro', sans-serif; font-size: 0.82rem; color: var(--slate); margin: 0.2rem 0 0; }

/* Pager */
.st-pager { display: flex; justify-content: center; align-items: center; gap: 0.5rem; }
.st-pager__list { display: flex; gap: 0.35rem; }
.st-page-btn { min-width: 2.5rem; height: 2.5rem; display: grid; place-items: center; font-family: 'Be Vietnam Pro', sans-serif; font-weight: 700; font-size: 0.9rem; color: var(--slate); background: var(--chalk); border: 1px solid var(--line); border-radius: 2px; cursor: pointer; }
.st-page-btn svg { width: 1rem; height: 1rem; }
.st-page-btn.is-active { background: var(--ink); border-color: var(--ink); color: var(--chalk); }
.st-page-btn:disabled { opacity: 0.4; cursor: not-allowed; }

/* Empty */
.st-empty { text-align: center; background: var(--chalk); border: 1px dashed var(--line); padding: 4rem 1.5rem; }
.st-empty__icon { width: 4rem; height: 4rem; margin: 0 auto 1.25rem; color: var(--steel); }
.st-empty__title { font-family: 'Be Vietnam Pro', sans-serif; font-weight: 800; font-size: 1.5rem; text-transform: uppercase; color: var(--ink); margin: 0 0 0.6rem; }
.st-empty__hint { font-family: 'Be Vietnam Pro', sans-serif; color: var(--slate); margin: 0 0 1.5rem; max-width: 30rem; margin-left: auto; margin-right: auto; }
.st-empty__actions { display: flex; flex-direction: column; align-items: center; gap: 0.75rem; }

@keyframes st-spin { to { transform: rotate(360deg); } }

/* Skeleton */
.st-order--skeleton { display: flex; flex-direction: column; gap: 1.25rem; }
.st-skeleton-row { display: flex; align-items: center; gap: 1rem; }
.st-skeleton { background: var(--line); border-radius: 4px; animation: st-pulse 1.4s ease-in-out infinite; }
.st-skeleton--icon { width: 3rem; height: 3rem; flex-shrink: 0; }
.st-skeleton-lines { flex: 1; display: flex; flex-direction: column; gap: 0.5rem; }
.st-skeleton--line-lg { height: 1.1rem; width: 60%; }
.st-skeleton--line-sm { height: 0.9rem; width: 40%; }
.st-skeleton--block { height: 6rem; }
@keyframes st-pulse { 0%, 100% { opacity: 1; } 50% { opacity: 0.5; } }

/* Focus */
.st-btn:focus-visible, .st-input:focus-visible, .st-select:focus-visible, .st-tab:focus-visible, .st-expand-btn:focus-visible, .st-page-btn:focus-visible, .st-refresh:focus-visible {
  outline: 3px solid var(--cobalt);
  outline-offset: 2px;
}

/* Responsive */
@media (max-width: 768px) {
  .st-head__jersey { opacity: 0.4; }
  .st-order__top { flex-direction: column; }
  .st-order__top-right { text-align: left; }
}

@media (prefers-reduced-motion: reduce) {
  .st-btn, .st-refresh, .st-progress__bar { transition: none; }
  .st-refresh svg.is-spinning, .st-skeleton { animation: none; }
}

/* Modal xác nhận hủy đơn hàng */
.st-modal-overlay {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
}

.st-modal {
  background: #fff;
  border-radius: 8px;
  width: 100%;
  max-width: 500px;
  box-shadow: 0 4px 20px rgba(0,0,0,0.15);
  display: flex;
  flex-direction: column;
}

.st-modal__header {
  padding: 16px 20px;
  border-bottom: 1px solid var(--line);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.st-modal__header h3 {
  margin: 0;
  font-size: 1.2rem;
  font-weight: 700;
  color: var(--ink);
}

.st-modal__close {
  background: none;
  border: none;
  font-size: 1.5rem;
  cursor: pointer;
  color: var(--steel);
}

.st-modal__body {
  padding: 20px;
}

.st-modal__footer {
  padding: 16px 20px;
  border-top: 1px solid var(--line);
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.st-form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.st-form-label {
  font-weight: 600;
  font-size: 0.9rem;
  color: var(--ink);
}

.st-required {
  color: var(--strike);
}

.st-textarea {
  width: 100%;
  padding: 10px;
  border: 1px solid var(--line);
  border-radius: 4px;
  font-size: 0.95rem;
  outline: none;
  font-family: inherit;
  resize: vertical;
}

.st-textarea:focus {
  border-color: var(--strike);
}
</style>
