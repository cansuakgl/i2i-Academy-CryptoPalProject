import { apiRequest } from './http.js'

export function fetchLatestAssets() {
  return apiRequest('/api/assets/latest')
}

export function fetchAssetTrend(symbol, limit = 10) {
  return apiRequest(`/api/assets/trends/${symbol}?limit=${limit}`)
}

export function registerUser(payload) {
  return apiRequest('/api/auth/register', {
    body: JSON.stringify(payload),
    method: 'POST',
  })
}

export function loginUser(payload) {
  return apiRequest('/api/auth/login', {
    body: JSON.stringify(payload),
    method: 'POST',
  })
}

export function fetchCurrentUser() {
  return apiRequest('/api/auth/me')
}

export function logoutUser() {
  return apiRequest('/api/auth/logout', {
    method: 'POST',
  })
}

export function fetchPortfolioSummary() {
  return apiRequest('/api/portfolio/summary')
}

export function fetchPortfolioWallets() {
  return apiRequest('/api/portfolio/wallets')
}

export function fetchTradeHistory(limit = 20) {
  return apiRequest(`/api/trades/history?limit=${limit}`)
}

export function createTradeQuote(payload) {
  return apiRequest('/api/trades/quotes', {
    body: JSON.stringify(payload),
    method: 'POST',
  })
}

export function executeTradeQuote(payload) {
  return apiRequest('/api/trades/execute', {
    body: JSON.stringify(payload),
    method: 'POST',
  })
}

export function fetchChatSessions() {
  return apiRequest('/api/chat/sessions')
}

export function createChatSession(payload) {
  return apiRequest('/api/chat/sessions', {
    body: JSON.stringify(payload),
    method: 'POST',
  })
}

export function fetchChatMessages(sessionId) {
  return apiRequest(`/api/chat/sessions/${sessionId}/messages`)
}

export function sendChatMessage(sessionId, payload) {
  return apiRequest(`/api/chat/sessions/${sessionId}/messages`, {
    body: JSON.stringify(payload),
    method: 'POST',
  })
}
