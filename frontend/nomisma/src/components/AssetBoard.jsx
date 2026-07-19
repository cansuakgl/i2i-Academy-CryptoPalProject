import { useEffect, useState } from 'react'
import { fetchAssetTrend } from '../api/nomismaApi.js'
import Card from './Card.jsx'
import TradePanel from './TradePanel.jsx'
import { formatCurrency, formatNumber, formatRelativeTime, formatTimestamp } from '../utils/formatters.js'

function splitIntoColumns(items, columnCount) {
  return Array.from({ length: columnCount }, (_, columnIndex) =>
    items.filter((_, itemIndex) => itemIndex % columnCount === columnIndex),
  )
}

function buildSparklinePath(points, width, height) {
  if (points.length === 0) {
    return ''
  }

  if (points.length === 1) {
    const y = height / 2
    return `M 0 ${y} L ${width} ${y}`
  }

  const prices = points.map((point) => point.priceUsd)
  const minPrice = Math.min(...prices)
  const maxPrice = Math.max(...prices)
  const range = maxPrice - minPrice || 1

  return points
    .map((point, index) => {
      const x = (index / (points.length - 1)) * width
      const y = height - ((point.priceUsd - minPrice) / range) * height
      return `${index === 0 ? 'M' : 'L'} ${x} ${y}`
    })
    .join(' ')
}

function AssetTrendPanel({ asset, trendError, trendPoints, trendStatus }) {
  const path = buildSparklinePath(trendPoints, 220, 72)
  const firstPrice = trendPoints[0]?.priceUsd ?? asset.priceUsd
  const lastPrice = trendPoints.at(-1)?.priceUsd ?? asset.priceUsd
  const delta = lastPrice - firstPrice
  const deltaPercent = firstPrice === 0 ? 0 : (delta / firstPrice) * 100
  const direction = delta > 0 ? 'up' : delta < 0 ? 'down' : 'flat'

  return (
    <section className="inline-trend-panel">
      <div className="inline-trend-panel__header">
        <div>
          <p className="field__label">Historical trend</p>
          <strong>{asset.displayName}</strong>
        </div>
        <span className={`pulse-tag pulse-tag--${direction}`}>
          {direction === 'flat'
            ? 'Stable across samples'
            : `${direction === 'up' ? '+' : ''}${formatNumber(deltaPercent, 2)}% across samples`}
        </span>
      </div>

      {trendStatus === 'loading' ? (
        <div className="empty-state">
          <strong>Loading trend data...</strong>
          <p>Fetching the latest historical trend for this asset.</p>
        </div>
      ) : null}

      {trendStatus === 'error' ? (
        <div className="empty-state">
          <strong>Trend data unavailable</strong>
          <p>{trendError}</p>
        </div>
      ) : null}

      {trendStatus === 'ready' ? (
        <>
          <div className="sparkline-card" role="img" aria-label={`${asset.symbol} persisted trend line`}>
            <svg preserveAspectRatio="none" viewBox="0 0 220 72">
              <path className="sparkline-card__grid" d="M 0 12 H 220 M 0 36 H 220 M 0 60 H 220" />
              <path className={`sparkline-card__path sparkline-card__path--${direction}`} d={path} />
            </svg>
          </div>

          <div className="sparkline-card__meta">
            <span>{trendPoints.length} persisted samples</span>
            <span>{formatCurrency(firstPrice)} {'->'} {formatCurrency(lastPrice)}</span>
          </div>
        </>
      ) : null}
    </section>
  )
}

function AssetBoard({
  assets,
  expandedAssetSymbol,
  filterValue,
  isAuthenticated,
  isLoading,
  lastUpdatedAt,
  onFilterChange,
  onToggleAssetActions,
  portfolioSummary,
  sessionError,
  userWallets,
}) {
  const [trendError, setTrendError] = useState('')
  const [trendPointsBySymbol, setTrendPointsBySymbol] = useState({})
  const [trendStatusBySymbol, setTrendStatusBySymbol] = useState({})

  useEffect(() => {
    if (!expandedAssetSymbol || trendPointsBySymbol[expandedAssetSymbol]) {
      return
    }

    let cancelled = false

    const loadTrend = async () => {
      setTrendStatusBySymbol((current) => ({ ...current, [expandedAssetSymbol]: 'loading' }))
      setTrendError('')

      try {
        const response = await fetchAssetTrend(expandedAssetSymbol, 10)
        if (cancelled) {
          return
        }

        setTrendPointsBySymbol((current) => ({ ...current, [expandedAssetSymbol]: response.points }))
        setTrendStatusBySymbol((current) => ({ ...current, [expandedAssetSymbol]: 'ready' }))
      } catch (requestError) {
        if (!cancelled) {
          setTrendError(requestError.message)
          setTrendStatusBySymbol((current) => ({ ...current, [expandedAssetSymbol]: 'error' }))
        }
      }
    }

    loadTrend()

    return () => {
      cancelled = true
    }
  }, [expandedAssetSymbol, trendPointsBySymbol])

  const assetColumns = splitIntoColumns(assets, 2)

  return (
    <section className="board-layout board-layout--single">
      <Card className="board-layout__main" title="Live asset board">
        <div className="board-toolbar">
          <label className="search-field">
            <span className="field__label">Search assets</span>
            <input
              className="field__input"
              onChange={(event) => onFilterChange(event.target.value)}
              placeholder="BTC, ETH, SOL..."
              type="search"
              value={filterValue}
            />
          </label>

          <div className="board-toolbar__meta">
            <span className="status-chip">{isLoading ? 'Loading prices' : 'Live market data'}</span>
            <span className="board-toolbar__timestamp">{formatRelativeTime(lastUpdatedAt)}</span>
          </div>
        </div>

        <div className="market-table" role="table" aria-label="Asset prices">
          <div className="market-table__columns">
            {assetColumns.map((columnAssets, columnIndex) => (
              <div className="market-table__column" key={`column-${columnIndex}`}>
                <div className="market-table__header" role="row">
                  <span>Asset</span>
                  <span>Price</span>
                  <span>Pulse</span>
                  <span>Last sync</span>
                  <span>Actions</span>
                </div>

                <div className="market-table__list">
                  {columnAssets.map((asset) => {
                    const isExpanded = expandedAssetSymbol === asset.symbol
                    const trendPoints = trendPointsBySymbol[asset.symbol] ?? []
                    const trendStatus = trendStatusBySymbol[asset.symbol] ?? 'idle'

                    return (
                      <div className="asset-row-stack" key={asset.symbol}>
                        <div
                          className="market-table__row market-table__row--passive"
                          data-selected={isExpanded}
                          role="row"
                        >
                          <span className="asset-identity">
                            <strong>{asset.symbol}</strong>
                            <small>{asset.displayName}</small>
                          </span>
                          <span>{formatCurrency(asset.priceUsd)}</span>
                          <span className={`pulse-tag pulse-tag--${asset.moveDirection}`}>
                            {asset.moveDirection === 'flat'
                              ? 'No move'
                              : `${asset.moveDirection === 'up' ? '+' : ''}${formatNumber(asset.movePercent, 2)}%`}
                          </span>
                          <span>{formatTimestamp(asset.lastUpdatedAt)}</span>
                          <span className="market-table__actions">
                            <button
                              aria-expanded={isExpanded}
                              className="action-toggle"
                              onClick={() => onToggleAssetActions(asset.symbol)}
                              type="button"
                            >
                              <span>Actions</span>
                              <span
                                className={`action-toggle__chevron ${isExpanded ? 'action-toggle__chevron--open' : ''}`}
                              >
                                v
                              </span>
                            </button>
                          </span>
                        </div>

                        {isExpanded ? (
                          <div className="asset-inline-modal">
                            <div className="asset-inline-modal__grid">
                              <AssetTrendPanel
                                asset={asset}
                                trendError={trendError}
                                trendPoints={trendPoints}
                                trendStatus={trendStatus}
                              />
                              <TradePanel
                                asset={asset}
                                isAuthenticated={isAuthenticated}
                                isInline
                                portfolioSummary={portfolioSummary}
                                preferredSide="BUY"
                                sessionError={sessionError}
                                wallets={userWallets}
                              />
                            </div>
                          </div>
                        ) : null}
                      </div>
                    )
                  })}
                </div>
              </div>
            ))}
          </div>

          {!assets.length && !isLoading ? (
            <div className="empty-state">
              <strong>No assets match the current filter.</strong>
              <p>Try a different symbol or refresh the page to update market results.</p>
            </div>
          ) : null}
        </div>
      </Card>
    </section>
  )
}

export default AssetBoard
