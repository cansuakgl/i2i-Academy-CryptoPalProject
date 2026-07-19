function DrawerModal({ children, isOpen, onClose, subtitle, title }) {
  if (!isOpen) {
    return null
  }

  return (
    <div className="drawer-root" data-open={isOpen}>
      <button
        aria-hidden={isOpen ? 'false' : 'true'}
        className="drawer-root__scrim"
        onClick={onClose}
        tabIndex={isOpen ? 0 : -1}
        type="button"
      />

      <aside className="drawer-panel-shell" role="dialog" aria-modal="true" aria-label={title}>
        <header className="drawer-panel-shell__header">
          <div>
            <p className="hero-kicker">Modal panel</p>
            <h2>{title}</h2>
            <p className="panel-copy">{subtitle}</p>
          </div>
          <button className="icon-button" onClick={onClose} type="button">
            Close
          </button>
        </header>

        <div className="drawer-panel-shell__body">{children}</div>
      </aside>
    </div>
  )
}

export default DrawerModal
