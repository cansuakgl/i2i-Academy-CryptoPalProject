import Card from './Card.jsx'
import { formatCompactCurrency, formatCurrency, formatTimestamp } from '../utils/formatters.js'

function PortfolioPanel({ isAuthenticated, sessionError, summary, trades, wallets }) {
  if (!isAuthenticated) {
    return (
      <div className="drawer-panel">
        <Card title="Portfolio">
          <div className="empty-state">
            <strong>Login required</strong>
            <p>Please sign in to view your portfolio.</p>
            {sessionError ? <p className="feedback feedback--error">{sessionError}</p> : null}
          </div>
        </Card>
      </div>
    )
  }

  return (
    <div className="drawer-panel">
      <Card title="Portfolio summary">
        <div className="wallet-strip">
          <div className="wallet-strip__item">
            <span>Available USD</span>
            <strong>{formatCurrency(summary?.availableUsdBalance ?? 0)}</strong>
          </div>
          <div className="wallet-strip__item">
            <span>Total value</span>
            <strong>{formatCompactCurrency(summary?.totalEstimatedValueUsd ?? 0)}</strong>
          </div>
          <div className="wallet-strip__item">
            <span>Wallet count</span>
            <strong>{summary?.walletCount ?? 0}</strong>
          </div>
        </div>
      </Card>

      <Card title="Wallets">
        <div className="list-table">
          {wallets.map((wallet) => (
            <article className="list-table__row" key={wallet.assetSymbol}>
              <div>
                <strong>{wallet.assetSymbol}</strong>
                <p>{wallet.assetName}</p>
              </div>
              <div>
                <span>Total balance</span>
                <strong>{wallet.totalBalance}</strong>
              </div>
              <div>
                <span>Estimated value</span>
                <strong>{formatCurrency(wallet.estimatedValueUsd)}</strong>
              </div>
            </article>
          ))}
        </div>
      </Card>

      <Card title="Recent trades">
        <div className="list-table">
          {trades.length ? (
            trades.slice(0, 5).map((trade) => (
              <article className="list-table__row" key={trade.tradeId}>
                <div>
                  <strong>{trade.side} {trade.assetSymbol}</strong>
                  <p>{formatTimestamp(trade.executedAt)}</p>
                </div>
                <div>
                  <span>Quantity</span>
                  <strong>{trade.quantity}</strong>
                </div>
                <div>
                  <span>Gross</span>
                  <strong>{formatCurrency(trade.grossAmount)}</strong>
                </div>
              </article>
            ))
          ) : (
            <p className="feedback">No trades yet. Open any asset row and use its inline actions to create your first quote.</p>
          )}
        </div>
      </Card>
    </div>
  )
}

export default PortfolioPanel
