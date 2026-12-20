/** Keep VND inputs as integer digit strings while presenting Vietnamese grouping. */
export const normalizeMoneyInput = (value) =>
  String(value ?? '').replace(/\D/g, '').replace(/^0+(?=\d)/, '')

export const formatMoneyInput = (value) => {
  const digits = normalizeMoneyInput(value)
  return digits.replace(/\B(?=(\d{3})+(?!\d))/g, '.')
}

export const countDigitsBefore = (value, position) =>
  String(value ?? '').slice(0, position).replace(/\D/g, '').length

export const cursorAfterDigits = (formattedValue, digitCount) => {
  if (digitCount <= 0) return 0
  let seen = 0
  for (let index = 0; index < formattedValue.length; index += 1) {
    if (/\d/.test(formattedValue[index])) seen += 1
    if (seen === digitCount) return index + 1
  }
  return formattedValue.length
}
