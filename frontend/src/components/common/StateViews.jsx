import { AlertTriangle, CheckCircle2, Inbox, RefreshCw } from 'lucide-react'
import './StateViews.css'

export function LoadingSkeleton({ rows = 4 }) {
  return (
    <div className="state-skeleton-group" aria-busy="true" aria-label="Loading data">
      <div className="kpi-grid">
        {Array.from({ length: 4 }).map((_, idx) => (
          <div key={idx} className="kpi-skeleton card">
            <div className="skeleton" style={{ height: 14, width: '55%' }} />
            <div className="skeleton" style={{ height: 28, width: '40%', marginTop: 12 }} />
            <div className="skeleton" style={{ height: 12, width: '75%', marginTop: 10 }} />
          </div>
        ))}
      </div>
      <div className="card" style={{ padding: 22 }}>
        <div className="skeleton" style={{ height: 18, width: '30%', marginBottom: 16 }} />
        {Array.from({ length: rows }).map((_, idx) => (
          <div
            key={idx}
            className="skeleton"
            style={{ height: 38, width: '100%', marginBottom: idx === rows - 1 ? 0 : 10 }}
          />
        ))}
      </div>
    </div>
  )
}

export function EmptyState({ icon: Icon = Inbox, title, description, action }) {
  return (
    <div className="state-box card">
      <div className="state-icon state-icon-neutral">
        <Icon size={24} />
      </div>
      <h3 className="state-title">{title}</h3>
      <p className="state-desc">{description}</p>
      {action && <div className="state-action">{action}</div>}
    </div>
  )
}

export function ErrorState({ title = 'Unable to load analysis', message, onRetry }) {
  return (
    <div className="state-box state-box-error card" role="alert">
      <div className="state-icon state-icon-error">
        <AlertTriangle size={24} />
      </div>
      <h3 className="state-title">{title}</h3>
      <p className="state-desc">{message}</p>
      {onRetry && (
        <div className="state-action">
          <button type="button" className="btn btn-primary btn-sm" onClick={onRetry}>
            <RefreshCw size={14} />
            Retry Request
          </button>
        </div>
      )}
    </div>
  )
}

export function SuccessBanner({ message, onDismiss }) {
  if (!message) return null
  return (
    <div className="success-banner" role="status">
      <CheckCircle2 size={16} />
      <span>{message}</span>
      {onDismiss && (
        <button type="button" className="banner-dismiss" onClick={onDismiss}>
          Dismiss
        </button>
      )}
    </div>
  )
}
