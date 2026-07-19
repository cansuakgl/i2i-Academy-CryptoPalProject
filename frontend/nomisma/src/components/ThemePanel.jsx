import Card from './Card.jsx'
import SegmentedControl from './SegmentedControl.jsx'
import { formatRelativeTime } from '../utils/formatters.js'

function ThemePanel({ isAuthenticated, marketStatus, theme, onThemeChange }) {
  return (
    <div className="drawer-panel">
      <Card title="Appearance">
        <div className="stack-section">
          <SegmentedControl
            label="Mode"
            onChange={onThemeChange}
            options={[
              { label: 'Light', value: 'light' },
              { label: 'Dark', value: 'dark' },
            ]}
            value={theme}
          />
        </div>
      </Card>

      <Card title="Workspace diagnostics">
        <div className="key-value-grid">
          <div>
            <span className="field__label">Market assets loaded</span>
            <strong>{marketStatus.assets.length}</strong>
          </div>
          <div>
            <span className="field__label">Polling interval</span>
            <strong>{marketStatus.pollingIntervalMs / 1000}s</strong>
          </div>
          <div>
            <span className="field__label">Last refresh seen</span>
            <strong>{formatRelativeTime(marketStatus.lastUpdatedAt)}</strong>
          </div>
          <div>
            <span className="field__label">Session mode</span>
            <strong>{isAuthenticated ? 'Authenticated' : 'Guest'}</strong>
          </div>
        </div>

        {marketStatus.error ? <p className="feedback feedback--error">{marketStatus.error}</p> : null}
      </Card>
    </div>
  )
}

export default ThemePanel
