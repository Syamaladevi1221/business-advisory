import {
  Activity,
  MapPin,
  Menu,
  RefreshCw,
  User,
} from 'lucide-react'
import './Topbar.css'

function Topbar({
  title,
  subtitle,
  locationContext,
  backendStatus,
  onRetryConnection,
  onOpenMobileMenu,
}) {
  const statusConfig = {
    connected: {
      label: 'Spring Boot Connected',
      className: 'status-connected',
    },
    checking: {
      label: 'Checking Backend...',
      className: 'status-checking',
    },
    offline: {
      label: 'Backend Unreachable',
      className: 'status-offline',
    },
  }[backendStatus] || {
    label: 'Checking Backend...',
    className: 'status-checking',
  }

  return (
    <header className="topbar">
      <div className="topbar-left">
        <button
          type="button"
          className="mobile-menu-btn"
          onClick={onOpenMobileMenu}
          aria-label="Open navigation menu"
        >
          <Menu size={20} />
        </button>

        <div className="topbar-heading">
          <h1 className="topbar-title">{title}</h1>
          {subtitle && <p className="topbar-subtitle">{subtitle}</p>}
        </div>
      </div>

      <div className="topbar-right">
        {locationContext && (
          <div className="context-pill" title="Current spatial analysis context">
            <MapPin size={14} />
            <span>{locationContext}</span>
          </div>
        )}

        <button
          type="button"
          className={`backend-status-pill ${statusConfig.className}`}
          onClick={onRetryConnection}
          title="Click to re-check Spring Boot API connection"
        >
          <Activity size={14} />
          <span>{statusConfig.label}</span>
          <RefreshCw
            size={12}
            className={backendStatus === 'checking' ? 'spin' : ''}
          />
        </button>

        <div className="profile-pill" title="User Profile">
          <div className="profile-avatar">
            <User size={15} />
          </div>
          <div className="profile-meta">
            <span className="profile-name">Entrepreneur</span>
            <span className="profile-role">Decision Analyst</span>
          </div>
        </div>
      </div>
    </header>
  )
}

export default Topbar
