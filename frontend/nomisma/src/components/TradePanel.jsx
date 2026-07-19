import { useEffect, useMemo, useState } from 'react'
import Button from './Button.jsx'
import Card from './Card.jsx'
import { createTradeQuote, executeTradeQuote } from '../api/nomismaApi.js'
import { formatCurrency, formatNumber, formatTimestamp } from '../utils/formatters.js'

const amountTypeOptions = [
  { label: 'USD amount', value: 'USD_AMOUNT' },
  { label: 'Asset quantity', value: 'CRYPTO_QUANTITY' },
]

function TradePanel({
  asset,
  isAuthenticated,
  isInline = false,
  portfolioSummary,
  preferredSide,
  sessionError,
  wallets,
}) {
  const [amount, setAmount] = useState('0')
  const [amountType, setAmountType] = useState('USD_AMOUNT')
  const [error, setError] = useState('')
  const [isExecuting, setIsExecuting] = useState(false)
  const [isPopupOpen, setIsPopupOpen] = useState(false)
  const [isPricing, setIsPricing] = useState(false)
  const [remainingSeconds, setRemainingSeconds] = useState(0)
  const [side, setSide] = useState(preferredSide)
  const [successMessage, setSuccessMessage] = useState('')
  const [orderWindow, setOrderWindow] = useState(null)

  const totalWindowSeconds = useMemo(() => {
    if (!orderWindow) {
      return 15
    }

    return Math.max(
      1,
      Math.round((new Date(orderWindow.expiresAt).getTime() - new Date(orderWindow.createdAt).getTime()) / 1000),
    )
  }, [orderWindow])

  const sellWallet = useMemo(() => {
    if (asset) {
      return wallets.find((wallet) => wallet.assetSymbol === asset.symbol) ?? null
    }

    return null
  }, [asset, wallets])

  const countdownProgress = useMemo(() => {
    if (!orderWindow) {
      return 1
    }

    return Math.min(1, Math.max(0, remainingSeconds / totalWindowSeconds))
  }, [orderWindow, remainingSeconds, totalWindowSeconds])

  const countdownCircumference = 2 * Math.PI * 42
  const countdownOffset = countdownCircumference * (1 - countdownProgress)
  const containerClassName = isInline ? 'inline-panel-shell' : 'drawer-panel'
  const normalizedAmount = Number(amount) || 0
  const derivedOrderAmount =
    amountType === 'USD_AMOUNT' ? normalizedAmount : normalizedAmount * (asset?.priceUsd ?? 0)
  const derivedAssetQuantity =
    amountType === 'CRYPTO_QUANTITY' ? normalizedAmount : normalizedAmount / (asset?.priceUsd || 1)
  const displayOrderAmount = derivedOrderAmount
  const displayAssetQuantity = derivedAssetQuantity
  const shouldShowPopupError = Boolean(error) && !String(error).toLowerCase().includes('bad request')

  useEffect(() => {
    setSide(preferredSide)
  }, [preferredSide])

  useEffect(() => {
    if (!orderWindow) {
      return
    }

    const tick = () => {
      const seconds = Math.max(0, Math.ceil((new Date(orderWindow.expiresAt).getTime() - Date.now()) / 1000))
      setRemainingSeconds(seconds)
    }

    tick()
    const intervalId = window.setInterval(tick, 500)
    return () => window.clearInterval(intervalId)
  }, [orderWindow])

  useEffect(() => {
    setIsPopupOpen(false)
    setOrderWindow(null)
    setError('')
    setSuccessMessage('')
  }, [asset?.symbol])

  useEffect(() => {
    if (!isPopupOpen || !isAuthenticated || !asset || normalizedAmount <= 0 || isPricing) {
      return
    }

    if (orderWindow && remainingSeconds > 0) {
      return
    }

    let cancelled = false
    const timeoutId = window.setTimeout(async () => {
      setIsPricing(true)
      setError('')

      try {
        const response = await createTradeQuote({
          amount,
          amountType,
          assetSymbol: asset.symbol,
          side,
        })

        if (!cancelled) {
          setOrderWindow(response)
          setSuccessMessage('')
        }
      } catch (requestError) {
        if (!cancelled) {
          setError(requestError.message)
        }
      } finally {
        if (!cancelled) {
          setIsPricing(false)
        }
      }
    }, 250)

    return () => {
      cancelled = true
      window.clearTimeout(timeoutId)
    }
  }, [
    amount,
    amountType,
    asset,
    isAuthenticated,
    isPopupOpen,
    normalizedAmount,
    orderWindow,
    remainingSeconds,
    side,
  ])

  const handleOpenOrderPopup = (nextSide) => {
    setSide(nextSide)
    setAmount('250')
    setAmountType('USD_AMOUNT')
    setOrderWindow(null)
    setRemainingSeconds(15)
    setIsPopupOpen(true)
    setError('')
    setSuccessMessage('')
  }

  const handleExecuteOrder = async () => {
    if (!orderWindow) {
      return
    }

    setIsExecuting(true)
    setError('')

    try {
      const response = await executeTradeQuote({ quoteId: orderWindow.quoteId })
      setOrderWindow(null)
      setIsPopupOpen(false)
      setSuccessMessage(`Order executed at ${formatTimestamp(response.executedAt)}.`)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setIsExecuting(false)
    }
  }

  if (!asset) {
    return (
      <div className={containerClassName}>
        <Card title="Trading">
          <div className="empty-state">
            <strong>No asset selected yet.</strong>
            <p>Choose an asset from the market board and reopen the actions drawer.</p>
          </div>
        </Card>
      </div>
    )
  }

  if (!isAuthenticated) {
    return (
      <div className={containerClassName}>
        <Card title="Trading">
          <div className="empty-state">
            <strong>Login required</strong>
            <p>Please sign in to place orders.</p>
            {sessionError ? <p className="feedback feedback--error">{sessionError}</p> : null}
          </div>
        </Card>
      </div>
    )
  }

  return (
    <div className={containerClassName}>
      <Card title="Trading">
        <div className="trade-action-panel">
          <div className="trade-action-panel__header">
            <div>
              <span className="field__label">Asset</span>
              <strong>{asset.displayName}</strong>
            </div>
            <div>
              <span className="field__label">Price</span>
              <strong>{formatCurrency(asset.priceUsd)}</strong>
            </div>
          </div>

          <div className="trade-action-panel__stats">
            <div>
              <span className="field__label">Available USD</span>
              <strong>{formatCurrency(portfolioSummary?.availableUsdBalance ?? 0)}</strong>
            </div>
            <div>
              <span className="field__label">Held quantity</span>
              <strong>{formatNumber(sellWallet?.totalBalance ?? 0)}</strong>
            </div>
          </div>

          <div className="trade-action-panel__buttons">
            <Button onClick={() => handleOpenOrderPopup('BUY')} type="button">
              Buy
            </Button>
            <Button onClick={() => handleOpenOrderPopup('SELL')} type="button" variant="secondary">
              Sell
            </Button>
          </div>

          {successMessage ? <p className="feedback feedback--success">{successMessage}</p> : null}
          {shouldShowPopupError && !isPopupOpen ? <p className="feedback feedback--error">{error}</p> : null}
        </div>
      </Card>

      {isPopupOpen ? (
        <div className="trade-order-dialog" role="dialog" aria-modal="true" aria-label={`${side} ${asset.symbol}`}>
          <button
            aria-label="Close order popup"
            className="trade-order-dialog__backdrop"
            onClick={() => setIsPopupOpen(false)}
            type="button"
          />

          <div className="trade-order-dialog__card">
            <div className="trade-order-dialog__header">
              <div>
                <span className="field__label">{side === 'BUY' ? 'Buy order' : 'Sell order'}</span>
                <h3>{asset.symbol} - {asset.displayName}</h3>
              </div>
              <button className="icon-button" onClick={() => setIsPopupOpen(false)} type="button">
                Close
              </button>
            </div>

            <div className="trade-order-dialog__body">
              <div className="trade-countdown">
                <div className="trade-countdown__ring" aria-label={`${remainingSeconds} seconds remaining`}>
                  <svg viewBox="0 0 100 100">
                    <circle className="trade-countdown__track" cx="50" cy="50" r="42" />
                    <circle
                      className="trade-countdown__progress"
                      cx="50"
                      cy="50"
                      r="42"
                      strokeDasharray={countdownCircumference}
                      strokeDashoffset={countdownOffset}
                    />
                  </svg>
                  <div className="trade-countdown__value">
                    <strong>{remainingSeconds}</strong>
                    <span>sec</span>
                  </div>
                </div>

                <div className="trade-countdown__meta">
                  <strong>{isPricing ? 'Refreshing live price...' : '15-second order window'}</strong>
                  <p>
                    {orderWindow
                      ? `${formatCurrency(orderWindow.executionPrice)} locked for ${formatNumber(orderWindow.assetQuantity)} ${orderWindow.assetSymbol}`
                      : 'Preparing the latest live price.'}
                  </p>
                </div>
              </div>

              <div className="trade-amount-toggle" aria-label="Amount input mode">
                {amountTypeOptions.map((option) => (
                  <button
                    aria-pressed={option.value === amountType}
                    className="trade-amount-toggle__option"
                    key={option.value}
                    onClick={() => setAmountType(option.value)}
                    type="button"
                  >
                    {option.label}
                  </button>
                ))}
              </div>

              <label className="field">
                <input
                  aria-label={amountType === 'USD_AMOUNT' ? 'USD amount' : `${asset.symbol} quantity`}
                  className="field__input trade-order-dialog__amount-input"
                  min="0"
                  onChange={(event) => setAmount(event.target.value)}
                  placeholder="0"
                  required
                  step="0.00000001"
                  type="number"
                  value={amount}
                />
              </label>

              {orderWindow ? (
                <div className="trade-order-dialog__summary">
                  <div>
                    <span className="field__label">Order amount</span>
                    <strong>{formatCurrency(displayOrderAmount)}</strong>
                  </div>
                  <div>
                    <span className="field__label">Asset quantity</span>
                    <strong>{formatNumber(displayAssetQuantity)}</strong>
                  </div>
                </div>
              ) : (
                <div className="trade-order-dialog__summary">
                  <div>
                    <span className="field__label">Order amount</span>
                    <strong>{formatCurrency(displayOrderAmount)}</strong>
                  </div>
                  <div>
                    <span className="field__label">Asset quantity</span>
                    <strong>{formatNumber(displayAssetQuantity)}</strong>
                  </div>
                </div>
              )}

              {shouldShowPopupError ? <p className="feedback feedback--error">{error}</p> : null}
            </div>

            <div className="trade-order-dialog__footer">
              <Button
                disabled={isExecuting || isPricing || !orderWindow || remainingSeconds === 0}
                onClick={handleExecuteOrder}
                type="button"
              >
                {isExecuting ? 'Executing order...' : remainingSeconds === 0 ? 'Order window expired' : 'Execute order'}
              </Button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  )
}

export default TradePanel
