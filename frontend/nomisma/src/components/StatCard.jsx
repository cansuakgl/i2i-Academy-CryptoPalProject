function StatCard({ label, value, trend }) {
  return (
    <article className="card stat-card">
      <p className="stat-card__label">{label}</p>
      <p className="stat-card__value">{value}</p>
      <p className="stat-card__trend">{trend}</p>
    </article>
  )
}

export default StatCard
