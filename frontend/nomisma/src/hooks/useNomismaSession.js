import { useEffect, useState } from 'react'
import {
  fetchCurrentUser,
  fetchPortfolioSummary,
  fetchPortfolioWallets,
  fetchTradeHistory,
  loginUser,
  logoutUser,
  registerUser,
} from '../api/nomismaApi.js'
import { ApiError } from '../api/http.js'

export function useNomismaSession() {
  const [error, setError] = useState('')
  const [isAuthenticated, setIsAuthenticated] = useState(false)
  const [isBootstrapping, setIsBootstrapping] = useState(true)
  const [isSubmittingAuth, setIsSubmittingAuth] = useState(false)
  const [portfolioStatus, setPortfolioStatus] = useState('idle')
  const [registrationResult, setRegistrationResult] = useState(null)
  const [sessionExpiresAt, setSessionExpiresAt] = useState(null)
  const [summary, setSummary] = useState(null)
  const [trades, setTrades] = useState([])
  const [user, setUser] = useState(null)
  const [wallets, setWallets] = useState([])

  const loadPortfolio = async () => {
    setPortfolioStatus('loading')

    try {
      const [portfolioSummary, portfolioWallets, tradeHistory] = await Promise.all([
        fetchPortfolioSummary(),
        fetchPortfolioWallets(),
        fetchTradeHistory(),
      ])

      setSummary(portfolioSummary)
      setWallets(portfolioWallets)
      setTrades(tradeHistory)
      setPortfolioStatus('ready')
    } catch (requestError) {
      setPortfolioStatus('error')
      setError(requestError.message)
    }
  }

  const refreshSession = async () => {
    try {
      const response = await fetchCurrentUser()
      setUser(response.user)
      setSessionExpiresAt(null)
      setIsAuthenticated(true)
      setError('')
      await loadPortfolio()
    } catch (requestError) {
      if (requestError instanceof ApiError && requestError.status === 401) {
        setUser(null)
        setSummary(null)
        setWallets([])
        setTrades([])
        setIsAuthenticated(false)
        setPortfolioStatus('idle')
        setError('')
        return
      }

      setError(requestError.message)
    } finally {
      setIsBootstrapping(false)
    }
  }

  useEffect(() => {
    let cancelled = false

    const bootstrap = async () => {
      try {
        const response = await fetchCurrentUser()
        if (cancelled) {
          return
        }

        setUser(response.user)
        setSessionExpiresAt(null)
        setIsAuthenticated(true)
        setError('')
        await loadPortfolio()
      } catch (requestError) {
        if (cancelled) {
          return
        }

        if (requestError instanceof ApiError && requestError.status === 401) {
          setUser(null)
          setSummary(null)
          setWallets([])
          setTrades([])
          setIsAuthenticated(false)
          setPortfolioStatus('idle')
          setError('')
          return
        }

        setError(requestError.message)
      } finally {
        if (!cancelled) {
          setIsBootstrapping(false)
        }
      }
    }

    bootstrap()

    return () => {
      cancelled = true
    }
  }, [])

  const register = async (payload) => {
    setIsSubmittingAuth(true)

    try {
      const response = await registerUser(payload)
      setUser(response.user)
      setSessionExpiresAt(response.sessionExpiresAt)
      setIsAuthenticated(true)
      setRegistrationResult(response)
      setError('')
      await loadPortfolio()
      return response
    } catch (requestError) {
      setError(requestError.message)
      throw requestError
    } finally {
      setIsSubmittingAuth(false)
    }
  }

  const login = async (payload) => {
    setIsSubmittingAuth(true)

    try {
      const response = await loginUser(payload)
      setUser(response.user)
      setSessionExpiresAt(response.sessionExpiresAt)
      setIsAuthenticated(true)
      setError('')
      await loadPortfolio()
      return response
    } catch (requestError) {
      setError(requestError.message)
      throw requestError
    } finally {
      setIsSubmittingAuth(false)
    }
  }

  const logout = async () => {
    try {
      await logoutUser()
    } finally {
      setUser(null)
      setSummary(null)
      setWallets([])
      setTrades([])
      setSessionExpiresAt(null)
      setIsAuthenticated(false)
      setPortfolioStatus('idle')
      setError('')
      setRegistrationResult(null)
    }
  }

  return {
    error,
    isAuthenticated,
    isBootstrapping,
    isSubmittingAuth,
    login,
    logout,
    portfolioStatus,
    refreshSession,
    register,
    registrationResult,
    sessionExpiresAt,
    summary,
    trades,
    user,
    wallets,
  }
}
