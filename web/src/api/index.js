// 统一请求封装：注入 JWT、解析 {code,message,data}、错误抛异常
const BASE = ''

export async function request(path, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) }
  const token = localStorage.getItem('token')
  if (token) headers.Authorization = 'Bearer ' + token
  const resp = await fetch(BASE + path, { ...options, headers })
  let body = null
  try { body = await resp.json() } catch { body = { code: resp.status, message: '响应解析失败' } }
  if (!resp.ok) {
    const err = new Error(body?.message || ('HTTP ' + resp.status))
    err.status = resp.status
    throw err
  }
  return body ? body.data : null
}

export const authApi = {
  register: (data) => request('/api/auth/register', { method: 'POST', body: JSON.stringify(data) }),
  login: (data) => request('/api/auth/login', { method: 'POST', body: JSON.stringify(data) }),
  me: () => request('/api/users/me'),
  creditLogs: (page = 1, size = 20) => request(`/api/users/me/credit-logs?page=${page}&size=${size}`)
}

export const uploadApi = {
  image: async (file) => {
    const fd = new FormData()
    fd.append('file', file)
    const token = localStorage.getItem('token')
    const resp = await fetch('/api/upload', {
      method: 'POST',
      headers: token ? { Authorization: 'Bearer ' + token } : {},
      body: fd
    })
    const body = await resp.json().catch(() => ({ message: '响应解析失败' }))
    if (!resp.ok) throw new Error(body.message || ('HTTP ' + resp.status))
    return body.data
  }
}

export const productApi = {
  page: (params = {}) => request('/api/products?' + new URLSearchParams(params).toString()),
  search: (keyword) => request('/api/products/search?keyword=' + encodeURIComponent(keyword)),
  detail: (id) => request('/api/products/' + id),
  create: (data) => request('/api/products', { method: 'POST', body: JSON.stringify(data) }),
  update: (id, data) => request('/api/products/' + id, { method: 'PUT', body: JSON.stringify(data) }),
  offShelf: (id) => request(`/api/products/${id}/off-shelf`, { method: 'PUT', body: '{}' }),
  onSale: (id) => request(`/api/products/${id}/on-sale`, { method: 'PUT', body: '{}' }),
  remove: (id) => request('/api/products/' + id, { method: 'DELETE' }),
  favorite: (id) => request(`/api/products/${id}/favorite`, { method: 'POST', body: '{}' }),
  categories: () => request('/api/categories')
}

export const orderApi = {
  create: (data) => request('/api/orders', { method: 'POST', body: JSON.stringify(data) }),
  buying: () => request('/api/orders/buying'),
  selling: () => request('/api/orders/selling'),
  confirm: (id) => request(`/api/orders/${id}/confirm`, { method: 'PUT', body: '{}' }),
  reject: (id) => request(`/api/orders/${id}/reject`, { method: 'PUT', body: '{}' }),
  complete: (id, remark) => request(`/api/orders/${id}/complete`, { method: 'PUT', body: JSON.stringify({ remark }) }),
  cancel: (id) => request(`/api/orders/${id}/cancel`, { method: 'PUT', body: '{}' })
}

export const reviewApi = {
  create: (data) => request('/api/reviews', { method: 'POST', body: JSON.stringify(data) }),
  received: (userId) => request(`/api/users/${userId}/reviews`)
}

export const reportApi = {
  create: (data) => request('/api/reports', { method: 'POST', body: JSON.stringify(data) }),
  mine: () => request('/api/reports/mine'),
  overThreshold: (threshold = 3) => request(`/api/admin/reports/over-threshold?threshold=${threshold}`),
  handle: (id, data) => request(`/api/admin/reports/${id}/handle`, { method: 'PUT', body: JSON.stringify(data) }),
  freeze: (id) => request(`/api/admin/users/${id}/freeze`, { method: 'PUT', body: '{}' }),
  unfreeze: (id) => request(`/api/admin/users/${id}/unfreeze`, { method: 'PUT', body: '{}' })
}

export const statsApi = {
  category: () => request('/api/stats/category'),
  lowCreditSellers: (threshold = 80) => request(`/api/stats/low-credit-sellers?threshold=${threshold}`),
  sellers: () => request('/api/stats/sellers'),
  monthly: () => request('/api/stats/monthly')
}
