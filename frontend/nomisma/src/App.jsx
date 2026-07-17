import { useEffect, useState } from 'react'
import './App.css'
import Button from './components/Button.jsx'
import Card from './components/Card.jsx'
import SegmentedControl from './components/SegmentedControl.jsx'
import StatCard from './components/StatCard.jsx'

const paletteOptions = [
  { label: 'Palette 1', value: 'palette-1' },
  { label: 'Palette 2', value: 'palette-2' },
]

const themeOptions = [
  { label: 'Light', value: 'light' },
  { label: 'Dark', value: 'dark' },
]

const watchlistRows = [
  { asset: 'BTC', price: '$64,210.40', move: '+2.4%' },
  { asset: 'ETH', price: '$3,418.12', move: '+1.1%' },
  { asset: 'SOL', price: '$148.66', move: '-0.8%' },
]

function App() {
  const [palette, setPalette] = useState('palette-1')
  const [theme, setTheme] = useState('light')

  useEffect(() => {
    document.documentElement.dataset.palette = palette
    document.documentElement.dataset.theme = theme
  }, [palette, theme])

  return (
    <main className="app-shell">
      <header className="topbar">
        <div>
          <p className="eyebrow">CryptoPal</p>
          <h1>Trading workspace</h1>
        </div>
        <div className="theme-controls">
          <SegmentedControl
            label="Palette"
            onChange={setPalette}
            options={paletteOptions}
            value={palette}
          />
          <SegmentedControl
            label="Mode"
            onChange={setTheme}
            options={themeOptions}
            value={theme}
          />
        </div>
      </header>

      <section className="stats-grid" aria-label="Portfolio overview">
        <StatCard label="Portfolio value" trend="+4.2% today" value="$42,860.22" />
        <StatCard label="Available USD" trend="$1,240 reserved" value="$8,420.00" />
        <StatCard label="Open chats" trend="2 active sessions" value="7" />
      </section>

      <section className="content-grid">
        <Card title="Watchlist">
          <div className="market-list">
            {watchlistRows.map((row) => (
              <div className="market-row" key={row.asset}>
                <span className="asset-symbol">{row.asset}</span>
                <span>{row.price}</span>
                <span className={row.move.startsWith('+') ? 'positive' : 'negative'}>
                  {row.move}
                </span>
              </div>
            ))}
          </div>
        </Card>

        <Card title="Assistant">
          <div className="assistant-panel">
            <p>
              Ask about portfolio movement, recent trades, or asset trends. The reusable
              theme tokens now drive this layout.
            </p>
            <div className="button-row">
              <Button>Start chat</Button>
              <Button variant="secondary">View history</Button>
            </div>
          </div>
        </Card>
      </section>
    </main>
  )
}

export default App
