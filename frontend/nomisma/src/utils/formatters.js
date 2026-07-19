export function formatCurrency(value) {
  return new Intl.NumberFormat('en-US', {
    currency: 'USD',
    maximumFractionDigits: value >= 100 ? 2 : 6,
    minimumFractionDigits: value >= 100 ? 2 : 2,
    style: 'currency',
  }).format(Number(value ?? 0))
}

export function formatCompactCurrency(value) {
  return new Intl.NumberFormat('en-US', {
    currency: 'USD',
    maximumFractionDigits: 2,
    notation: 'compact',
    style: 'currency',
  }).format(Number(value ?? 0))
}

export function formatNumber(value, maximumFractionDigits = 6) {
  return new Intl.NumberFormat('en-US', {
    maximumFractionDigits,
    minimumFractionDigits: 0,
  }).format(Number(value ?? 0))
}

export function formatRelativeTime(isoDateTime) {
  if (!isoDateTime) {
    return 'No sync yet'
  }

  const now = Date.now()
  const target = new Date(isoDateTime).getTime()
  const seconds = Math.round((target - now) / 1000)

  const formatter = new Intl.RelativeTimeFormat('en', { numeric: 'auto' })

  if (Math.abs(seconds) < 60) {
    return formatter.format(seconds, 'second')
  }

  const minutes = Math.round(seconds / 60)
  if (Math.abs(minutes) < 60) {
    return formatter.format(minutes, 'minute')
  }

  const hours = Math.round(minutes / 60)
  return formatter.format(hours, 'hour')
}

export function formatTimestamp(isoDateTime) {
  if (!isoDateTime) {
    return 'Unavailable'
  }

  return new Intl.DateTimeFormat('en-US', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(isoDateTime))
}
