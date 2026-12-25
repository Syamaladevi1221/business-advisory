import './BarComparisonChart.css'

/**
 * Clean, responsive horizontal bar chart for real numeric series.
 * Shows an explicit empty state when no data points are available.
 */
function BarComparisonChart({
  title,
  subtitle,
  items = [],
  unit = '',
  emptyMessage = 'No data available for this chart.',
  maxValue: explicitMax,
}) {
  const validItems = items.filter(
    (item) => typeof item.value === 'number' && Number.isFinite(item.value)
  )

  const maxValue =
    explicitMax ??
    (validItems.length > 0
      ? Math.max(...validItems.map((i) => i.value), 1)
      : 1)

  return (
    <div className="card chart-card">
      <div className="card-header">
        <div>
          <h3 className="card-title">{title}</h3>
          {subtitle && <p className="card-subtitle">{subtitle}</p>}
        </div>
      </div>

      <div className="card-body">
        {validItems.length === 0 ? (
          <div className="chart-empty">{emptyMessage}</div>
        ) : (
          <div className="bar-chart-list">
            {validItems.map((item) => {
              const pct = Math.max(0, Math.min(100, (item.value / maxValue) * 100))
              return (
                <div key={item.label} className="bar-row">
                  <div className="bar-row-head">
                    <span className="bar-label">{item.label}</span>
                    <span className="bar-value">
                      {item.displayValue ?? `${item.value}${unit}`}
                    </span>
                  </div>
                  <div className="bar-track">
                    <div
                      className={`bar-fill bar-fill-${item.tone || 'blue'}`}
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                </div>
              )
            })}
          </div>
        )}
      </div>
    </div>
  )
}

export default BarComparisonChart
