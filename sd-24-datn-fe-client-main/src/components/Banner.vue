<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'

const props = defineProps({
  collections: { type: Array, default: () => [] },
  activeProductCount: { type: Number, default: 0 }
})

// Dữ liệu cho banner slider
const banners = [
  {
    // Ảnh chụp vận động viên thật từ Pexels, đã lưu cục bộ để banner không phụ thuộc CDN.
    image: '/hero-woman-runner-real.jpg',
    objectPosition: '50% 30%',
    title: 'Trang phục dành cho những khoảnh khắc bạn muốn <em>bứt phá</em>',
    description:
      'Vải AirFlex thấm hút nhanh, co giãn 4 chiều, phom dáng gọn gàng. Từ sân bóng, phòng gym đến đường chạy — chọn màu sắc, chất liệu và đường cắt để bạn tự tin vận động.'
  },
  {
    // Ảnh chụp nhóm chạy bộ thật từ Pexels.
    image: '/hero-running-group-real.jpg',
    objectPosition: '50% 42%',
    title: 'Bền Bỉ Trên Từng Đường Chạy',
    description:
      'Mỗi chiếc áo là một người bạn đồng hành bền bỉ, mang đến sự thoải mái và phong cách riêng cho mọi buổi tập.'
  },
  {
    // Ảnh chụp sân bóng và người chơi thật từ Pexels.
    image: '/hero-football-real.jpg',
    objectPosition: '50% 56%',
    title: 'STRIKER - Kết Nối Đam Mê',
    description:
      'Thương hiệu được sinh ra từ tình yêu thể thao. Chúng tôi mong muốn rằng những sản phẩm không chỉ để mặc, mà còn để tự hào.'
  }
]

const currentBannerIndex = ref(0)
const currentBanner = computed(() => banners[currentBannerIndex.value])
const isPointerInside = ref(false)
const isFocusInside = ref(false)
const emit = defineEmits(['scrollToProducts', 'scrollToCollection'])
let autoSlideInterval

const showBanner = (index) => {
  currentBannerIndex.value = (index + banners.length) % banners.length
}
const nextBanner = () => showBanner(currentBannerIndex.value + 1)
const prevBanner = () => showBanner(currentBannerIndex.value - 1)
const onFocusOut = (event) => {
  if (!event.currentTarget.contains(event.relatedTarget)) isFocusInside.value = false
}
const onKeydown = (event) => {
  if (event.key === 'ArrowLeft') prevBanner()
  if (event.key === 'ArrowRight') nextBanner()
}
const scrollToProducts = () => emit('scrollToProducts', 'Tất cả sản phẩm')
const advanceWhenReady = () => {
  if (!isPointerInside.value && !isFocusInside.value && document.visibilityState === 'visible') nextBanner()
}

onMounted(() => {
  autoSlideInterval = window.setInterval(advanceWhenReady, 9000)
})
onUnmounted(() => window.clearInterval(autoSlideInterval))
</script>

<template>
  <div class="w-full mt-0 mb-0">
    <section
      class="relative isolate overflow-hidden banner-container"
      aria-label="Bộ sưu tập STRIKER"
      tabindex="0"
      @pointerenter="isPointerInside = true"
      @pointerleave="isPointerInside = false"
      @focusin="isFocusInside = true"
      @focusout="onFocusOut"
      @keydown="onKeydown"
    >
      <Transition name="banner-fade">
        <img
          :key="currentBanner.image"
          :src="currentBanner.image"
          :alt="currentBanner.description"
          class="banner-image"
          :style="{ objectPosition: currentBanner.objectPosition }"
          fetchpriority="high"
        />
      </Transition>
      <div class="banner-overlay absolute inset-0"></div>
      <div class="relative z-10 flex h-full items-center text-white pointer-events-none">
        <div class="mx-auto w-full max-w-[1280px] px-6 py-16 sm:px-10 lg:px-16">
          <div :key="currentBannerIndex" class="banner-content max-w-2xl text-left pointer-events-auto">
            <span class="banner-eyebrow">STRIKER · SPORTSWEAR</span>
            <h2 class="font-semibold mb-5 leading-tight"
              v-html="currentBanner.title"></h2>
            <p class="max-w-xl mb-7 sm:mb-9 leading-relaxed text-white/85">
              {{ currentBanner.description }}
            </p>
            <div class="flex flex-wrap gap-3">
              <button @click="scrollToProducts"
                class="banner-primary inline-flex items-center justify-center font-semibold py-3.5 px-7 md:py-4 md:px-8 transition-colors text-sm sm:text-base">
                Khám phá bộ sưu tập
              </button>
              <router-link to="/discounts"
                class="banner-secondary inline-flex items-center justify-center font-semibold py-3.5 px-7 md:py-4 md:px-8 transition-colors text-sm sm:text-base">
                Xem ưu đãi
              </router-link>
            </div>
            <div class="banner-stats" aria-label="Thông tin mua sắm STRIKER">
              <div v-if="props.activeProductCount > 0"><strong>{{ props.activeProductCount }}</strong><span>SẢN PHẨM ĐANG BÁN</span></div>
              <div><strong>7 ngày</strong><span>ĐỔI TRẢ THEO CHÍNH SÁCH</span></div>
              <div><strong>Toàn quốc</strong><span>GIAO HÀNG</span></div>
            </div>
          </div>
        </div>
      </div>
      <button @click="prevBanner" aria-label="Ảnh giới thiệu trước" class="banner-arrow banner-arrow--previous">
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor">
          <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 19l-7-7 7-7" />
        </svg>
      </button>
      <button @click="nextBanner" aria-label="Ảnh giới thiệu tiếp theo" class="banner-arrow banner-arrow--next">
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor">
          <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7" />
        </svg>
      </button>
      <div class="banner-pagination" aria-label="Chọn ảnh giới thiệu">
        <button
          v-for="(banner, index) in banners"
          :key="banner.image"
          :class="['banner-pagination__dot', { 'is-active': index === currentBannerIndex }]"
          :aria-label="`Hiển thị ảnh ${index + 1}`"
          :aria-current="index === currentBannerIndex ? 'true' : undefined"
          @click="showBanner(index)"
        ></button>
      </div>
    </section>
  </div>
</template>

<style scoped>
.banner-container {
  min-height: clamp(520px, 70vh, 660px);
  background: #2b211b;
  outline: none;
}

.banner-image {
  position: absolute;
  inset: 0 auto 0 0;
  z-index: 0;
  width: 100%;
  height: 100%;
  max-width: none;
  object-fit: cover;
  filter: saturate(.78) contrast(.98) brightness(.88);
  transform-origin: center;
  will-change: opacity, transform;
  animation: banner-image-settle 9s cubic-bezier(.2, .65, .25, 1) both;
}

.banner-fade-enter-active,
.banner-fade-leave-active {
  transition: opacity .85s cubic-bezier(.22, .61, .36, 1);
}
.banner-fade-enter-from,
.banner-fade-leave-to { opacity: 0; }
.banner-fade-leave-active { z-index: 1; }

.banner-overlay {
  z-index: 2;
  background:
    linear-gradient(90deg, rgb(28 23 19 / 88%) 0%, rgb(34 27 22 / 70%) 34%, rgb(34 27 22 / 34%) 62%, rgb(34 27 22 / 8%) 100%),
    linear-gradient(0deg, rgb(24 20 17 / 42%) 0%, transparent 42%);
  pointer-events: none;
}

.banner-content {
  position: relative;
  z-index: 3;
  animation: banner-copy-in .55s cubic-bezier(.2, .72, .25, 1) both;
}
.banner-content h2 {
  max-width: 780px;
  color: #fff;
  font: 500 clamp(42px, 5vw, 74px)/1.04 'Playfair Display', Georgia, serif;
  letter-spacing: -.04em;
}
.banner-content h2 :deep(em) { font-weight: 400; }
.banner-content p {
  color: rgb(255 255 255 / 88%);
  font: 400 clamp(15px, 1.15vw, 17px)/1.75 'Be Vietnam Pro', Arial, sans-serif;
}
.banner-eyebrow {
  display: block;
  margin-bottom: 1rem;
  color: #f0b8ad;
  font: 700 11px/1.4 'Be Vietnam Pro', Arial, sans-serif;
  letter-spacing: .2em;
  text-transform: uppercase;
}
.banner-primary, .banner-secondary {
  min-height: 52px;
  border-radius: 5px;
  font-family: 'Be Vietnam Pro', Arial, sans-serif;
  text-decoration: none;
  transition: color .2s ease, background-color .2s ease, border-color .2s ease, transform .2s ease;
}
.banner-primary { border: 1px solid #fff; background: #fff; color: #1c1917; }
.banner-primary:hover { border-color: #a8372a; background: #a8372a; color: #fff; transform: translateY(-2px); }
.banner-secondary { border: 1px solid rgb(255 255 255 / 55%); background: rgb(255 255 255 / 4%); color: #fff; }
.banner-secondary:hover { border-color: #fff; background: rgb(255 255 255 / 13%); transform: translateY(-2px); }
.banner-stats { display: flex; flex-wrap: wrap; gap: clamp(22px, 4vw, 58px); margin-top: 24px; padding-top: 17px; border-top: 1px solid rgb(255 255 255 / 30%); }
.banner-stats > div { display: grid; gap: 3px; }
.banner-stats strong { color: #fff; font: 500 clamp(20px, 2vw, 28px)/1.05 'Playfair Display', Georgia, serif; }
.banner-stats span { color: rgb(255 255 255 / 76%); font: 700 10px/1.4 'Be Vietnam Pro', Arial, sans-serif; letter-spacing: .1em; }

.banner-arrow {
  position: absolute;
  z-index: 20;
  top: 50%;
  display: grid;
  width: 48px;
  height: 48px;
  place-items: center;
  padding: 9px;
  border: 1px solid rgb(255 255 255 / 26%);
  border-radius: 50%;
  color: #fff;
  background: rgb(28 25 23 / 26%);
  cursor: pointer;
  transform: translateY(-50%);
  transition: background-color .2s ease, border-color .2s ease, scale .2s ease;
}
.banner-arrow:hover { border-color: rgb(255 255 255 / 65%); background: rgb(28 25 23 / 58%); scale: 1.05; }
.banner-arrow:focus-visible, .banner-pagination__dot:focus-visible { outline: 2px solid #fff; outline-offset: 3px; }
.banner-arrow svg { width: 26px; height: 26px; }
.banner-arrow--previous { left: clamp(14px, 2vw, 34px); }
.banner-arrow--next { right: clamp(14px, 2vw, 34px); }
.banner-pagination { position: absolute; z-index: 20; bottom: 24px; left: 50%; display: flex; gap: 9px; transform: translateX(-50%); }
.banner-pagination__dot { width: 10px; height: 10px; padding: 0; border: 0; border-radius: 50%; background: rgb(255 255 255 / 45%); cursor: pointer; transition: width .25s ease, background-color .25s ease; }
.banner-pagination__dot.is-active { width: 27px; border-radius: 999px; background: #fff; }

@keyframes banner-image-settle {
  from { transform: scale(1.045); }
  to { transform: scale(1); }
}
@keyframes banner-copy-in {
  from { opacity: 0; transform: translateY(12px); }
  to { opacity: 1; transform: translateY(0); }
}

@media (max-width: 640px) {
  .banner-container { min-height: 560px; }
  .banner-image { width: 100%; object-position: 67% 40% !important; }
  .banner-overlay { background: linear-gradient(90deg, rgb(28 23 19 / 82%) 0%, rgb(34 27 22 / 62%) 58%, rgb(34 27 22 / 24%) 100%), linear-gradient(0deg, rgb(24 20 17 / 48%) 0%, transparent 46%); }
  .banner-content h2 { max-width: 560px; font-size: clamp(40px, 10vw, 54px); }
  .banner-content p { max-width: 36rem; font-size: 15px; }
  .banner-arrow { width: 40px; height: 40px; padding: 7px; }
  .banner-arrow--previous { left: 9px; }
  .banner-arrow--next { right: 9px; }
  .banner-stats { gap: 14px 22px; margin-top: 18px; }
  .banner-stats span { max-width: 110px; font-size: 9px; }
  .banner-pagination { bottom: 16px; }
}

@media (prefers-reduced-motion: reduce) {
  .banner-image, .banner-content { animation-duration: .01ms; }
  .banner-fade-enter-active, .banner-fade-leave-active { transition-duration: .01ms; }
}
</style>
