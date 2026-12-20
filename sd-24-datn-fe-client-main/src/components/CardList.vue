<script setup>
import { ref, onMounted, onUnmounted, nextTick, watch } from 'vue'
import CardSanPham from './CardSanPham.vue'

const props = defineProps({
  items: { type: Array, default: () => [] },
  label: { type: String, default: 'Danh sách sản phẩm' }
})

const emit = defineEmits(['toggle-favorite'])
const viewport = ref(null)
const canScrollBack = ref(false)
const canScrollForward = ref(false)
let resizeObserver

const updateScrollState = () => {
  const element = viewport.value
  if (!element) return
  canScrollBack.value = element.scrollLeft > 2
  canScrollForward.value = element.scrollLeft + element.clientWidth < element.scrollWidth - 2
}

const moveTrack = (direction) => {
  const element = viewport.value
  if (!element) return
  element.scrollBy({ left: direction * Math.max(element.clientWidth * 0.88, 240), behavior: 'smooth' })
}

const refreshAfterRender = async () => {
  await nextTick()
  updateScrollState()
}

onMounted(async () => {
  await refreshAfterRender()
  if (typeof ResizeObserver !== 'undefined' && viewport.value) {
    resizeObserver = new ResizeObserver(updateScrollState)
    resizeObserver.observe(viewport.value)
  }
})
onUnmounted(() => resizeObserver?.disconnect())
watch(() => props.items.length, refreshAfterRender)
</script>

<template>
  <div class="fg-card-list">
    <div v-if="items.length > 4" class="fg-card-list__controls" :aria-label="`Điều hướng ${label}`">
      <button type="button" :disabled="!canScrollBack" aria-label="Cuộn sản phẩm về trước" @click="moveTrack(-1)">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"><path d="m15 18-6-6 6-6" /></svg>
      </button>
      <button type="button" :disabled="!canScrollForward" aria-label="Cuộn sản phẩm tiếp theo" @click="moveTrack(1)">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor"><path d="m9 18 6-6-6-6" /></svg>
      </button>
    </div>
    <div
      ref="viewport"
      class="fg-card-list__viewport"
      role="region"
      :aria-label="label"
      tabindex="0"
      @scroll.passive="updateScrollState"
    >
      <div class="fg-card-list__track">
        <div v-for="item in items" :key="item.id" class="fg-card-list__item">
          <CardSanPham :item="item" @toggle-favorite="emit('toggle-favorite', $event)" />
        </div>
      </div>
    </div>
  </div>
</template>
