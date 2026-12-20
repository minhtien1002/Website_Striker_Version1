<template>
  <section class="shared-date-filter" aria-label="Bộ lọc khoảng thời gian">
    <div v-if="heading || description || appliedLabel" class="shared-date-filter__heading">
      <div>
        <strong v-if="heading">{{ heading }}</strong>
        <span v-if="description">{{ description }}</span>
      </div>
      <span v-if="appliedLabel" class="shared-date-filter__applied">{{ appliedLabel }}</span>
    </div>

    <div class="shared-date-filter__controls">
      <div v-if="presets.length" class="shared-date-filter__presets" role="group" aria-label="Chọn nhanh khoảng thời gian">
        <button
          v-for="preset in presets"
          :key="preset.value"
          type="button"
          :class="{ active: modelValue === preset.value }"
          :disabled="loading"
          @click="select(preset.value)"
        >{{ preset.label }}</button>
      </div>

      <label v-if="options.length" class="shared-date-filter__field shared-date-filter__period">
        <span>Khoảng khác</span>
        <select :value="modelValue" :disabled="loading" @change="select($event.target.value)">
          <option v-for="option in options" :key="option.value" :value="option.value">{{ option.label }}</option>
        </select>
      </label>

      <label class="shared-date-filter__field">
        <span>Từ ngày</span>
        <input type="date" :value="startDate" :max="maxDate || undefined" :disabled="loading" @change="updateDate('startDate', $event.target.value)" />
      </label>

      <span class="shared-date-filter__separator" aria-hidden="true">→</span>

      <label class="shared-date-filter__field">
        <span>Đến ngày</span>
        <input type="date" :value="endDate" :max="maxDate || undefined" :disabled="loading" @change="updateDate('endDate', $event.target.value)" />
      </label>

      <div class="shared-date-filter__actions">
        <button type="button" class="shared-date-filter__apply" :disabled="loading" @click="$emit('apply')">
          {{ loading ? 'Đang tải…' : 'Áp dụng' }}
        </button>
        <button v-if="showReset" type="button" class="shared-date-filter__reset" :disabled="loading" @click="$emit('reset')">Đặt lại</button>
      </div>
    </div>

    <p v-if="error" class="shared-date-filter__error" role="alert">{{ error }}</p>
  </section>
</template>

<script setup>
defineProps({
  modelValue: { type: String, default: '' },
  startDate: { type: String, default: '' },
  endDate: { type: String, default: '' },
  presets: { type: Array, default: () => [] },
  options: { type: Array, default: () => [] },
  maxDate: { type: String, default: '' },
  heading: { type: String, default: '' },
  description: { type: String, default: '' },
  appliedLabel: { type: String, default: '' },
  error: { type: String, default: '' },
  loading: { type: Boolean, default: false },
  showReset: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue', 'update:startDate', 'update:endDate', 'select', 'apply', 'reset', 'date-change'])

const select = (value) => {
  emit('update:modelValue', value)
  emit('select', value)
}

const updateDate = (field, value) => {
  emit(field === 'startDate' ? 'update:startDate' : 'update:endDate', value)
  emit('update:modelValue', 'custom')
  emit('date-change')
}

</script>

<style scoped>
.shared-date-filter {
  padding: 16px 18px;
  border: 1px solid #e8e2dc;
  border-radius: 8px;
  background: linear-gradient(120deg, #fff 0%, #fcfaf8 100%);
  box-shadow: 0 2px 12px rgb(28 25 23 / 4%);
  color: #1c1917;
  font-family: var(--striker-font-ui, 'Be Vietnam Pro', sans-serif);
}
.shared-date-filter__heading,
.shared-date-filter__controls { display: flex; align-items: flex-end; justify-content: space-between; gap: 12px; }
.shared-date-filter__heading { margin-bottom: 13px; }
.shared-date-filter__heading > div { display: flex; flex-direction: column; gap: 3px; }
.shared-date-filter__heading strong { font-size: .9rem; font-weight: 700; }
.shared-date-filter__heading span { color: #8b8178; font-size: .78rem; }
.shared-date-filter__heading .shared-date-filter__applied { color: #a8372a; font-size: .78rem; font-weight: 650; white-space: nowrap; }
.shared-date-filter__controls { justify-content: flex-start; flex-wrap: wrap; }
.shared-date-filter__presets { display: flex; flex: 0 0 auto; gap: 2px; padding: 3px; border: 1px solid #eee8e2; border-radius: 7px; background: #f7f5f2; }
.shared-date-filter__presets button { min-height: 38px; padding: 0 11px; border: 1px solid transparent; border-radius: 5px; background: transparent; color: #756b62; font: 600 .8rem/1 var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); cursor: pointer; transition: .18s ease; }
.shared-date-filter__presets button:hover:not(:disabled) { color: #872b22; background: #f4e9e6; }
.shared-date-filter__presets button.active { background: #1c1917; color: #fff; }
.shared-date-filter__field { display: flex; min-width: 145px; flex: 1 1 150px; flex-direction: column; gap: 5px; color: #756b62; font-size: .75rem; font-weight: 600; }
.shared-date-filter__field select,
.shared-date-filter__field input { width: 100%; min-width: 0; min-height: 42px; padding: 0 10px; border: 1px solid #e8e2dc; border-radius: 5px; background: #fff; color: #1c1917; font: 500 .84rem var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); }
.shared-date-filter__field select:focus,
.shared-date-filter__field input:focus { border-color: #a8372a; outline: 2px solid rgb(168 55 42 / 12%); }
.shared-date-filter__period { flex-basis: 190px; }
.shared-date-filter__separator { align-self: end; padding: 0 0 12px; color: #a69b90; }
.shared-date-filter__actions { display: flex; align-items: flex-end; gap: 8px; }
.shared-date-filter__actions button { min-height: 42px; padding: 0 16px; border: 1px solid #e8e2dc; border-radius: 5px; font: 600 .84rem var(--striker-font-ui, 'Be Vietnam Pro', sans-serif); cursor: pointer; }
.shared-date-filter__apply { background: #a8372a; color: #fff; border-color: #a8372a !important; }
.shared-date-filter__apply:hover:not(:disabled) { background: #872b22; }
.shared-date-filter__reset { background: #fff; color: #756b62; }
.shared-date-filter__actions button:disabled { cursor: wait; opacity: .6; }
.shared-date-filter__error { margin: 10px 0 0; color: #a8372a; font-size: .8rem; }
body.dark .shared-date-filter { border-color: #475569; background: #1e293b; color: #f1f5f9; }
body.dark .shared-date-filter__field { color: #cbd5e1; }
body.dark .shared-date-filter__field select,
body.dark .shared-date-filter__field input { border-color: #475569; background: #273449; color: #f1f5f9; }
body.dark .shared-date-filter__presets { border-color: #475569; background: #273449; }
body.dark .shared-date-filter__presets button { color: #cbd5e1; }
body.dark .shared-date-filter__presets button.active { background: #a8372a; color: #fff; }
body.dark .shared-date-filter__reset { border-color: #475569; background: #273449; color: #f1f5f9; }
@media (max-width: 900px) {
  .shared-date-filter__controls { align-items: stretch; }
  .shared-date-filter__presets { flex-basis: 100%; }
  .shared-date-filter__period { flex-basis: calc(50% - 8px); }
  .shared-date-filter__separator { display: none; }
  .shared-date-filter__actions { align-self: end; }
}
@media (max-width: 560px) {
  .shared-date-filter { padding: 14px; }
  .shared-date-filter__heading { flex-direction: column; align-items: flex-start; }
  .shared-date-filter__controls { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
  .shared-date-filter__presets { grid-column: 1 / -1; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .shared-date-filter__field { min-width: 0; }
  .shared-date-filter__period { grid-column: 1 / -1; }
  .shared-date-filter__actions { grid-column: 1 / -1; display: grid; grid-template-columns: 1fr 1fr; }
}
</style>
