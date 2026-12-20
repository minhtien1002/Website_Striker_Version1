const configuredApiBase = import.meta.env.VITE_API_BASE_URL?.trim()
const configuredAssetOrigin = import.meta.env.VITE_ASSET_ORIGIN?.trim()

// Same-origin /api is production-safe behind a reverse proxy, and Vite forwards
// it to the local Spring API while developing.
export const API_BASE_URL = (configuredApiBase || '/api').replace(/\/+$/, '')

const absoluteOrigin = (value) => {
  if (!value || !/^https?:\/\//i.test(value)) return ''
  try { return new URL(value).origin } catch { return '' }
}

export const BACKEND_ORIGIN = absoluteOrigin(configuredAssetOrigin)
  || absoluteOrigin(configuredApiBase)
  || (import.meta.env.DEV ? 'http://localhost:8085' : '')
