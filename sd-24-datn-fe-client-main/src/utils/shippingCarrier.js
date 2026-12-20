const CARRIER_LABELS = {
  GHN: 'Giao Hàng Nhanh (GHN)',
  GHTK: 'Giao Hàng Tiết Kiệm (GHTK)',
  VIETTEL_POST: 'Viettel Post',
  SPX: 'SPX Express',
  NOI_BO: 'Giao hàng nội bộ'
}

export const getShippingCarrierLabel = (value) => {
  const raw = String(value || '').trim()
  if (!raw) return ''
  const normalized = raw.toUpperCase().replace(/[\s-]+/g, '_')
  return CARRIER_LABELS[normalized] || raw
}
