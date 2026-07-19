import { useState } from 'react'
import Button from './Button.jsx'
import Card from './Card.jsx'
import SegmentedControl from './SegmentedControl.jsx'
import { formatCurrency, formatRelativeTime } from '../utils/formatters.js'

const authModeOptions = [
  { label: 'Sign in', value: 'login' },
  { label: 'Register', value: 'register' },
]

const emptyRegistration = {
  displayName: '',
  email: '',
  password: '',
  confirmPassword: '',
}

const emptyLogin = {
  email: '',
  password: '',
}

function AuthForm({ mode, onLogin, onRegister, isSubmitting, onAuthSuccess }) {
  const [loginForm, setLoginForm] = useState(emptyLogin)
  const [registerForm, setRegisterForm] = useState(emptyRegistration)
  const [formError, setFormError] = useState('')

  const submit = async (event) => {
    event.preventDefault()

    if (mode === 'register') {
      if (registerForm.password !== registerForm.confirmPassword) {
        setFormError('Passwords do not match.')
        return
      }

      setFormError('')

      try {
        await onRegister(registerForm)
        onAuthSuccess?.()
      } catch (requestError) {
        setFormError(requestError?.message ?? 'Unable to register.')
      }

      return
    }

    try {
      await onLogin(loginForm)
      onAuthSuccess?.()
    } catch (requestError) {
      setFormError(requestError?.message ?? 'Unable to sign in.')
    }
  }

  return (
    <form className="stack-form" onSubmit={submit}>
      {mode === 'register' ? (
        <label className="field">
          <span className="field__label">Display name</span>
          <input
            className="field__input"
            onChange={(event) =>
              setRegisterForm((current) => ({ ...current, displayName: event.target.value }))
            }
            placeholder="JohnDoe"
            required
            type="text"
            value={registerForm.displayName}
          />
        </label>
      ) : null}

      <label className="field">
        <span className="field__label">Email</span>
        <input
          className="field__input"
          onChange={(event) =>
            mode === 'register'
              ? setRegisterForm((current) => ({ ...current, email: event.target.value }))
              : setLoginForm((current) => ({ ...current, email: event.target.value }))
          }
          placeholder="johndoe@example.com"
          required
          type="email"
          value={mode === 'register' ? registerForm.email : loginForm.email}
        />
      </label>

      <label className="field">
        <span className="field__label">Password</span>
        <input
          className="field__input"
          minLength="8"
          onChange={(event) =>
            mode === 'register'
              ? setRegisterForm((current) => ({ ...current, password: event.target.value }))
              : setLoginForm((current) => ({ ...current, password: event.target.value }))
          }
          placeholder="At least 8 characters"
          required
          type="password"
          value={mode === 'register' ? registerForm.password : loginForm.password}
        />
      </label>

      {mode === 'register' ? (
        <label className="field">
          <span className="field__label">Confirm password</span>
          <input
            className="field__input"
            minLength="8"
            onChange={(event) =>
              setRegisterForm((current) => ({ ...current, confirmPassword: event.target.value }))
            }
            placeholder="Repeat your password"
            required
            type="password"
            value={registerForm.confirmPassword}
          />
        </label>
      ) : null}

      {formError ? <p className="feedback feedback--error">{formError}</p> : null}

      <Button disabled={isSubmitting} type="submit">
        {isSubmitting ? 'Working...' : mode === 'register' ? 'Create account' : 'Sign in'}
      </Button>
    </form>
  )
}

function AccountPanel({ initialMode = 'login', session, theme, onThemeChange, onAuthSuccess, compact = false }) {
  const [authMode, setAuthMode] = useState(initialMode)

  if (!session.isAuthenticated) {
    const authContent = (
      <div className="stack-section">
        {!compact ? (
          <p className="panel-copy">
            Sign in to access portfolio balances, recent trades, and AI-powered trade guidance.
          </p>
        ) : null}
        <SegmentedControl
          label="Mode"
          onChange={setAuthMode}
          options={authModeOptions}
          value={authMode}
        />
        <AuthForm
          isSubmitting={session.isSubmittingAuth}
          mode={authMode}
          onLogin={session.login}
          onRegister={session.register}
          onAuthSuccess={onAuthSuccess}
        />

        {session.registrationResult ? (
          <div className="notice-card">
            <p className="notice-card__title">Account created</p>
            <p className="notice-card__text">
              You are now signed in. Starting balance: {formatCurrency(session.registrationResult.startingBalance)} in{' '}
              {session.registrationResult.balanceAssetSymbol}.
            </p>
          </div>
        ) : null}

        {session.error ? <p className="feedback feedback--error">{session.error}</p> : null}
      </div>
    )

    return (
      <div className={compact ? 'auth-popup-panel' : 'drawer-panel'}>
        {compact ? authContent : <Card className="card--muted" title="Authentication">{authContent}</Card>}

        {!compact ? (
          <Card title="Workspace preference">
            <div className="stack-section">
              <p className="panel-copy">
                Switch between light and dark mode anytime to match your workflow.
              </p>
              <SegmentedControl
                label="Color mode"
                onChange={onThemeChange}
                options={[
                  { label: 'Light', value: 'light' },
                  { label: 'Dark', value: 'dark' },
                ]}
                value={theme}
              />
            </div>
          </Card>
        ) : null}
      </div>
    )
  }

  return (
    <div className="drawer-panel">
      <Card title="Profile">
        <div className="stack-section">
          <div className="key-value-grid">
            <div>
              <span className="field__label">Display name</span>
              <strong>{session.user.displayName}</strong>
            </div>
            <div>
              <span className="field__label">Email</span>
              <strong>{session.user.email}</strong>
            </div>
          </div>
        </div>
      </Card>
    </div>
  )
}

export default AccountPanel
