export function attachAuthToken(axiosInstance) {
  axiosInstance.interceptors.request.use((config) => {
    const token = localStorage.getItem('auth_token')
    const baseUrl = config.baseURL || window.location.origin
    const requestUrl = new URL(config.url || '', baseUrl)
    const basePath = config.baseURL ? new URL(config.baseURL, window.location.origin).pathname : ''
    // API clients use both `/api` and resource-specific bases such as `/api/hoa-don`.
    // Match an `/api` path segment in either URL, without attaching staff tokens to third-party calls.
    const isApiRequest = /(^|\/)api(?:\/|$)/.test(requestUrl.pathname)
      || /(^|\/)api(?:\/|$)/.test(basePath)
    if (token && isApiRequest) config.headers.Authorization = `Bearer ${token}`
    config.__staffApiRequest = isApiRequest
    return config
  })

  axiosInstance.interceptors.response.use(
    (response) => response,
    (error) => {
      if (error.response?.status === 401 && error.config?.__staffApiRequest
        && localStorage.getItem('auth_token')) {
        localStorage.removeItem('user_info')
        localStorage.removeItem('auth_token')
        localStorage.removeItem('is_logged_in')
        localStorage.removeItem('remember_me')

        // A backend restart invalidates in-memory sessions; don't leave the UI
        // looking logged in while every protected request fails with 401.
        if (window.location.pathname !== '/login') window.location.replace('/login')
      }
      return Promise.reject(error)
    }
  )
  return axiosInstance
}
