<template>
  <input
    type="text"
    inputmode="numeric"
    autocomplete="off"
    :value="formatMoneyInput(modelValue)"
    v-bind="$attrs"
    @input="onInput"
  />
</template>

<script setup>
import { nextTick } from 'vue'
import { countDigitsBefore, cursorAfterDigits, formatMoneyInput, normalizeMoneyInput } from '@/utils/moneyInput.js'

defineOptions({ inheritAttrs: false })
defineProps({ modelValue: { type: [String, Number], default: '' } })
const emit = defineEmits(['update:modelValue'])

const onInput = (event) => {
  const input = event.target
  const digitCursor = countDigitsBefore(input.value, input.selectionStart ?? input.value.length)
  const raw = normalizeMoneyInput(input.value)
  const formatted = formatMoneyInput(raw)

  emit('update:modelValue', raw)
  input.value = formatted
  const cursor = cursorAfterDigits(formatted, Math.min(digitCursor, raw.length))
  nextTick(() => {
    if (document.activeElement === input) input.setSelectionRange(cursor, cursor)
  })
}
</script>
