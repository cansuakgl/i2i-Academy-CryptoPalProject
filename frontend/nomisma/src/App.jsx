import { startTransition, useDeferredValue, useEffect, useMemo, useState } from 'react'
import './App.css'
import ActionRail from './components/ActionRail.jsx'
import AccountPanel from './components/AccountPanel.jsx'
import AssetBoard from './components/AssetBoard.jsx'
import ChatPanel from './components/ChatPanel.jsx'
import DrawerModal from './components/DrawerModal.jsx'
import PortfolioPanel from './components/PortfolioPanel.jsx'
import ThemePanel from './components/ThemePanel.jsx'
import TopNav from './components/TopNav.jsx'
import { useLocalStorageState } from './hooks/useLocalStorageState.js'
import { useMarketData } from './hooks/useMarketData.js'
import { useNomismaSession } from './hooks/useNomismaSession.js'

const panelRegistry = {
  account: {
    title: 'Account',
    subtitle: 'Handle authentication, portfolio balances, and recent trading activity.',
  },
  chat: {
    title: 'AI Assistant',
    subtitle: 'Ask portfolio, trade, and market questions with AI support.',
  },
  portfolio: {
    title: 'Portfolio',
    subtitle: 'Review balances, wallet positions, and recent trade activity.',
  },
  preferences: {
    title: 'Preferences',
    subtitle: 'Tune appearance and polling behavior for this temporary frontend shell.',
  },
}

function App() {
  const [theme, setTheme] = useLocalStorageState('nomisma-theme', 'light')
  const [activePanel, setActivePanel] = useState(null)
  const [accountIntent, setAccountIntent] = useState('login')
  const [authPopupOpen, setAuthPopupOpen] = useState(false)
  const [authPopupMode, setAuthPopupMode] = useState('login')
  const [expandedAssetSymbol, setExpandedAssetSymbol] = useState(null)
  const [assetFilter, setAssetFilter] = useState('')
  const deferredAssetFilter = useDeferredValue(assetFilter)

  const marketData = useMarketData()
  const session = useNomismaSession()

  useEffect(() => {
    document.documentElement.dataset.theme = theme
  }, [theme])

  const filteredAssets = useMemo(() => {
    const normalizedFilter = deferredAssetFilter.trim().toUpperCase()
    if (!normalizedFilter) {
      return marketData.assets
    }

    return marketData.assets.filter((asset) =>
      [asset.symbol, asset.displayName].some((value) => value.toUpperCase().includes(normalizedFilter)),
    )
  }, [deferredAssetFilter, marketData.assets])

  const handleOpenPanel = (panelId) => {
    startTransition(() => {
      setActivePanel(panelId)
    })
  }

  const handleOpenAuthPopup = (mode) => {
    setAuthPopupMode(mode)
    setActivePanel(null)
    setAuthPopupOpen(true)
  }

  const activePanelMeta = activePanel ? panelRegistry[activePanel] : null

  return (
    <main className="workspace-shell">
      <TopNav
        isAuthenticated={session.isAuthenticated}
        onLoginClick={() => {
          handleOpenAuthPopup('login')
        }}
        onLogoutClick={session.logout}
        onSignupClick={() => {
          handleOpenAuthPopup('register')
        }}
      />

      <section className="workspace-main">
        <section className="workspace-content">
          <AssetBoard
            assets={filteredAssets}
            expandedAssetSymbol={expandedAssetSymbol}
            filterValue={assetFilter}
            isAuthenticated={session.isAuthenticated}
            isLoading={marketData.isLoading}
            lastUpdatedAt={marketData.lastUpdatedAt}
            onFilterChange={setAssetFilter}
            onToggleAssetActions={(symbol) =>
              setExpandedAssetSymbol((current) => (current === symbol ? null : symbol))
            }
            portfolioSummary={session.summary}
            sessionError={session.error}
            userWallets={session.wallets}
          />

          <ActionRail
            activePanel={activePanel}
            isAuthenticated={session.isAuthenticated}
            onOpenPanel={handleOpenPanel}
          />
        </section>
      </section>

      <DrawerModal
        isOpen={Boolean(activePanel)}
        onClose={() => setActivePanel(null)}
        subtitle={activePanelMeta?.subtitle}
        title={activePanelMeta?.title}
      >
        {activePanel === 'account' ? (
          <AccountPanel
            initialMode={accountIntent}
            key={`account-${accountIntent}-${session.isAuthenticated ? 'auth' : 'guest'}`}
            session={session}
            theme={theme}
            onThemeChange={setTheme}
          />
        ) : null}

        {activePanel === 'chat' ? (
          <ChatPanel
            isAuthenticated={session.isAuthenticated}
            sessionError={session.error}
          />
        ) : null}

        {activePanel === 'portfolio' ? (
          <PortfolioPanel
            isAuthenticated={session.isAuthenticated}
            sessionError={session.error}
            summary={session.summary}
            trades={session.trades}
            wallets={session.wallets}
          />
        ) : null}

        {activePanel === 'preferences' ? (
          <ThemePanel
            isAuthenticated={session.isAuthenticated}
            marketStatus={marketData}
            theme={theme}
            onThemeChange={setTheme}
          />
        ) : null}
      </DrawerModal>

      {authPopupOpen ? (
        <div className="auth-popup-root">
          <button
            aria-hidden={authPopupOpen ? 'false' : 'true'}
            className="auth-popup-backdrop"
            onClick={() => setAuthPopupOpen(false)}
            tabIndex={authPopupOpen ? 0 : -1}
            type="button"
          />
          <div
            className="auth-popup-card"
            role="dialog"
            aria-modal="true"
            aria-label={authPopupMode === 'register' ? 'Register' : 'Sign in'}
          >
            <header className="auth-popup-card__header">
              <div>
                <p className="hero-kicker">Authentication</p>
                <h2>{authPopupMode === 'register' ? 'Register' : 'Sign in'}</h2>
                <p className="panel-copy">
                  Sign in to access portfolio balances, recent trades, and AI-powered trade guidance.
                </p>
              </div>
              <button className="icon-button" onClick={() => setAuthPopupOpen(false)} type="button">
                Close
              </button>
            </header>
            <div className="auth-popup-card__body">
              <AccountPanel
                initialMode={authPopupMode}
                key={`auth-popup-${authPopupMode}`}
                session={session}
                theme={theme}
                onThemeChange={setTheme}
                onAuthSuccess={() => setAuthPopupOpen(false)}
                compact
              />
            </div>
          </div>
        </div>
      ) : null}
    </main>
  )
}

export default App
