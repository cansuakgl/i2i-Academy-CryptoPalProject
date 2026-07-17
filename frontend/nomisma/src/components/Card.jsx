function Card({ title, children, className = '' }) {
  return (
    <section className={`card ${className}`.trim()}>
      {title ? (
        <header className="card__header">
          <h2 className="card__title">{title}</h2>
        </header>
      ) : null}
      <div className="card__body">{children}</div>
    </section>
  )
}

export default Card
