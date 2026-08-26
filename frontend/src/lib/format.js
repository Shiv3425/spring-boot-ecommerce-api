export const DEFAULT_CURRENCY = import.meta.env.VITE_CURRENCY || 'USD'

export const currency = (value, code = DEFAULT_CURRENCY) => {
  const number = Number(value || 0)
  try {
    return new Intl.NumberFormat('en-US', {
      style: 'currency',
      currency: code,
      maximumFractionDigits: 2,
    }).format(number)
  } catch {
    return `$${number.toFixed(2)}`
  }
}

export const shortDate = (value) => {
  if (!value) return '—'
  return new Intl.DateTimeFormat('en-US', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(value))
}

export const initials = (value = '') =>
  value
    .split(/[\s@._-]+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join('') || 'NC'

export const decodeJwt = (token) => {
  try {
    const payload = token.split('.')[1]
    const normalized = payload.replace(/-/g, '+').replace(/_/g, '/')
    const json = decodeURIComponent(
      atob(normalized)
        .split('')
        .map((c) => `%${`00${c.charCodeAt(0).toString(16)}`.slice(-2)}`)
        .join(''),
    )
    return JSON.parse(json)
  } catch {
    return null
  }
}

export const categoryGradient = (category = '', id = 0) => {
  const key = `${category}-${id}`.toLowerCase()
  const palettes = [
    ['from-violet-500', 'via-fuchsia-500', 'to-cyan-400'],
    ['from-cyan-400', 'via-blue-500', 'to-violet-500'],
    ['from-amber-400', 'via-orange-500', 'to-pink-500'],
    ['from-emerald-400', 'via-cyan-500', 'to-blue-500'],
    ['from-pink-500', 'via-rose-500', 'to-orange-400'],
    ['from-indigo-500', 'via-violet-500', 'to-fuchsia-400'],
  ]
  const hash = [...key].reduce((acc, char) => acc + char.charCodeAt(0), 0)
  return palettes[hash % palettes.length]
}
