import { ref } from 'vue'
import authService from '@/services/authService.js'
import { customerAPI } from '@/api/customerAPI.js'

const favoriteIds = ref([])
let loadedForToken = null
let pendingLoad = null
let pendingToken = null
let loadSequence = 0

const normalizedId = (id) => Number(id)

export function useFavorites() {
  const refresh = async ({ force = false } = {}) => {
    const token = localStorage.getItem('token')
    if (!authService.isAuthenticated() || !token) {
      favoriteIds.value = []
      loadedForToken = null
      return []
    }
    if (!force && loadedForToken === token) return favoriteIds.value
    if (pendingLoad && pendingToken === token && !force) return pendingLoad

    const sequence = ++loadSequence
    pendingToken = token
    const request = customerAPI.getFavorites()
      .then((response) => {
        if (sequence !== loadSequence || localStorage.getItem('token') !== token || !authService.isAuthenticated()) return favoriteIds.value
        favoriteIds.value = Array.isArray(response?.data) ? response.data.map(normalizedId) : []
        loadedForToken = token
        return favoriteIds.value
      })
      .finally(() => {
        if (pendingLoad === request) {
          pendingLoad = null
          pendingToken = null
        }
      })
    pendingLoad = request
    return request
  }

  const isFavorite = (productId) => favoriteIds.value.includes(normalizedId(productId))

  const toggle = async (productId) => {
    if (!authService.isAuthenticated() || !localStorage.getItem('token')) {
      throw new Error('Vui lòng đăng nhập để lưu sản phẩm yêu thích')
    }
    await refresh()
    const id = normalizedId(productId)
    const response = isFavorite(id)
      ? await customerAPI.removeFavorite(id)
      : await customerAPI.addFavorite(id)
    favoriteIds.value = Array.isArray(response?.data) ? response.data.map(normalizedId) : favoriteIds.value
    window.dispatchEvent(new CustomEvent('favorites-updated', { detail: { productId: id, isFavorite: isFavorite(id) } }))
    return isFavorite(id)
  }

  return { favoriteIds, refresh, isFavorite, toggle }
}
