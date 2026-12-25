import './KpiCard.css'

function KpiCard({ label, value, hint, icon: Icon, tone = 'blue', badge }) {
  return (
    <div className="kpi-card">
      <div className="kpi-top">
        <span className="kpi-label">{label}</span>
        {Icon && (
          <div className={`kpi-icon kpi-icon-${tone}`}>
            <Icon size={17} />
          </div>
        )}
      </div>
      <div className="kpi-value-row">
        <span className="kpi-value">{value}</span>
        {badge && <span className={`badge badge-${tone}`}>{badge}</span>}
      </div>
      {hint && <p className="kpi-hint">{hint}</p>}
    </div>
  )
}

export default KpiCard
