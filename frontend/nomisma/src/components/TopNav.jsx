import Button from './Button.jsx'

function TopNav({ isAuthenticated, onLoginClick, onLogoutClick, onSignupClick }) {
  return (
    <header className="top-nav">
      <div className="top-nav__brand">
        <div className="top-nav__copy">
          <strong>NOMISMA</strong>
        </div>
      </div>

      <div className="top-nav__actions">
        {isAuthenticated ? (
          <Button onClick={onLogoutClick} size="sm" variant="secondary">
            Logout
          </Button>
        ) : (
          <>
            <Button onClick={onLoginClick} size="sm" variant="secondary">
              Login
            </Button>
            <Button onClick={onSignupClick} size="sm">
              Sign up
            </Button>
          </>
        )}
      </div>
    </header>
  )
}

export default TopNav
