import { onBeforeUnmount, watch } from 'vue'

const openModals = []
let previousBodyStyles = null

const restoreBodyScroll = () => {
  if (!previousBodyStyles || typeof document === 'undefined') return

  document.body.style.overflow = previousBodyStyles.bodyOverflow
  document.body.style.paddingRight = previousBodyStyles.bodyPaddingRight
  document.documentElement.style.overflow = previousBodyStyles.htmlOverflow
  previousBodyStyles = null
}

const lockBodyScroll = () => {
  if (typeof window === 'undefined' || typeof document === 'undefined' || previousBodyStyles) return

  const scrollbarWidth = Math.max(0, window.innerWidth - document.documentElement.clientWidth)
  previousBodyStyles = {
    bodyOverflow: document.body.style.overflow,
    bodyPaddingRight: document.body.style.paddingRight,
    htmlOverflow: document.documentElement.style.overflow
  }

  document.documentElement.style.overflow = 'hidden'
  document.body.style.overflow = 'hidden'
  if (scrollbarWidth > 0) {
    const currentPadding = Number.parseFloat(getComputedStyle(document.body).paddingRight) || 0
    document.body.style.paddingRight = `${currentPadding + scrollbarWidth}px`
  }
}

const onGlobalKeydown = (event) => {
  if (event.key !== 'Escape' || !openModals.length) return

  event.preventDefault()
  event.stopPropagation()
  openModals.at(-1)?.close()
}

const registerModal = (close) => {
  const modal = { close }
  const wasClosed = openModals.length === 0
  openModals.push(modal)

  if (wasClosed) {
    lockBodyScroll()
    if (typeof window !== 'undefined') window.addEventListener('keydown', onGlobalKeydown, true)
  }

  return () => {
    const index = openModals.indexOf(modal)
    if (index < 0) return
    openModals.splice(index, 1)

    if (!openModals.length) {
      if (typeof window !== 'undefined') window.removeEventListener('keydown', onGlobalKeydown, true)
      restoreBodyScroll()
    }
  }
}

/** Keep the page behind an open dialog still and let Escape close the top dialog. */
export function useModalBehavior(isOpen, close) {
  let unregister = null

  const stopWatching = watch(isOpen, (open) => {
    if (open && !unregister) unregister = registerModal(close)
    else if (!open && unregister) {
      unregister()
      unregister = null
    }
  }, { immediate: true, flush: 'sync' })

  onBeforeUnmount(() => {
    stopWatching()
    unregister?.()
    unregister = null
  })
}
