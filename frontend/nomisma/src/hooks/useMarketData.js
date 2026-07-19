import { useEffect, useRef, useState } from 'react'
import { fetchLatestAssets } from '../api/nomismaApi.js'

const DEFAULT_POLLING_INTERVAL_MS = 15000

const assetNameBySymbol = {
  ADA: 'Cardano',
  APT: 'Aptos',
  AVAX: 'Avalanche',
  BCH: 'Bitcoin Cash',
  BNB: 'BNB',
  BTC: 'Bitcoin',
  DOGE: 'Dogecoin',
  DOT: 'Polkadot',
  ETC: 'Ethereum Classic',
  ETH: 'Ethereum',
  HBAR: 'Hedera',
  HYPE: 'Hyperliquid',
  LEO: 'LEO Token',
  LINK: 'Chainlink',
  LTC: 'Litecoin',
  NEAR: 'NEAR',
  ONDO: 'Ondo',
  PEPE: 'Pepe',
  SHIB: 'Shiba Inu',
  SOL: 'Solana',
  SUI: 'Sui',
  TAO: 'Bittensor',
  TRX: 'TRON',
  UNI: 'Uniswap',
  USDC: 'USD Coin',
  USDT: 'Tether',
  XLM: 'Stellar',
  XMR: 'Monero',
  XRP: 'XRP',
}

function mapAssetPayload([symbol, payload], previousPricesBySymbol) {
  const currentPrice = Number(payload.priceUsd ?? 0)
  const previousPrice = previousPricesBySymbol[symbol] ?? currentPrice
  const moveDelta = currentPrice - previousPrice
  const movePercent = previousPrice === 0 ? 0 : (moveDelta / previousPrice) * 100

  return {
    displayName: assetNameBySymbol[symbol] ?? symbol,
    lastUpdatedAt: payload.lastUpdatedAt ?? null,
    moveDelta,
    moveDirection: moveDelta > 0 ? 'up' : moveDelta < 0 ? 'down' : 'flat',
    movePercent,
    priceUsd: currentPrice,
    source: payload.source ?? 'REDIS',
    symbol,
  }
}

export function useMarketData() {
  const [assets, setAssets] = useState([])
  const [error, setError] = useState('')
  const [isLoading, setIsLoading] = useState(true)
  const [lastUpdatedAt, setLastUpdatedAt] = useState(null)
  const previousPricesBySymbolRef = useRef({})

  useEffect(() => {
    let cancelled = false

    const loadAssets = async () => {
      try {
        const payload = await fetchLatestAssets()
        if (cancelled) {
          return
        }

        const mappedAssets = Object.entries(payload)
          .map((entry) => mapAssetPayload(entry, previousPricesBySymbolRef.current))
          .sort((left, right) => right.priceUsd - left.priceUsd)

        previousPricesBySymbolRef.current = Object.fromEntries(
          mappedAssets.map((asset) => [asset.symbol, asset.priceUsd]),
        )

        setAssets(mappedAssets)
        setLastUpdatedAt(
          mappedAssets.reduce((latest, asset) => {
            if (!asset.lastUpdatedAt) {
              return latest
            }

            return latest && latest > asset.lastUpdatedAt ? latest : asset.lastUpdatedAt
          }, null),
        )
        setError('')
      } catch (requestError) {
        if (!cancelled) {
          setError(requestError.message)
        }
      } finally {
        if (!cancelled) {
          setIsLoading(false)
        }
      }
    }

    loadAssets()

    const intervalId = window.setInterval(() => {
      loadAssets()
    }, DEFAULT_POLLING_INTERVAL_MS)

    return () => {
      cancelled = true
      window.clearInterval(intervalId)
    }
  }, [])

  return {
    assets,
    error,
    isLoading,
    lastUpdatedAt,
    pollingIntervalMs: DEFAULT_POLLING_INTERVAL_MS,
  }
}
