import {
  BarChart3,
  ChevronLeft,
  ChevronRight,
  X,
} from 'lucide-react'
import { NAV_ITEMS } from '../../constants/navigation'
import './Sidebar.css'

function Sidebar({
  activePage,
  onNavigate,
  collapsed,
  onToggleCollapse,
  mobileOpen,
  onCloseMobile,
}) {
  const coreItems = NAV_ITEMS.filter((item) => item.section === 'core')
  const upcomingItems = NAV_ITEMS.filter((item) => item.section === 'upcoming')
  const systemItems = NAV_ITEMS.filter((item) => item.section === 'system')

  const handleSelect = (id) => {
    onNavigate(id)
    onCloseMobile()
  }

  return (
    <>
      {mobileOpen && (
        <div
          className="sidebar-backdrop"
          onClick={onCloseMobile}
          aria-hidden="true"
        />
      )}

      <aside
        className={`sidebar ${collapsed ? 'collapsed' : ''} ${
          mobileOpen ? 'mobile-open' : ''
        }`}
        aria-label="Primary Navigation"
      >
        <div className="sidebar-brand">
          <div className="brand-mark">
            <BarChart3 size={20} />
          </div>
          {!collapsed && (
            <div className="brand-text">
              <span className="brand-name">BizAdvisor AI</span>
              <span className="brand-tag">Intelligent Business Advisory</span>
            </div>
          )}
          <button
            type="button"
            className="sidebar-close-mobile"
            onClick={onCloseMobile}
            aria-label="Close navigation menu"
          >
            <X size={18} />
          </button>
        </div>

        <div className="sidebar-scroll">
          <div className="nav-group">
            {!collapsed && <p className="nav-group-label">Core Modules</p>}
            <nav className="nav-list">
              {coreItems.map((item) => {
                const Icon = item.icon
                const isActive = activePage === item.id
                return (
                  <button
                    key={item.id}
                    type="button"
                    className={`nav-item ${isActive ? 'active' : ''}`}
                    onClick={() => handleSelect(item.id)}
                    title={collapsed ? item.label : undefined}
                  >
                    <Icon size={18} className="nav-icon" />
                    {!collapsed && (
                      <>
                        <span className="nav-label">{item.label}</span>
                        {item.live && <span className="nav-pill-live">Live</span>}
                      </>
                    )}
                  </button>
                )
              })}
            </nav>
          </div>

          <div className="nav-group">
            {!collapsed && <p className="nav-group-label">Planned Modules</p>}
            <nav className="nav-list">
              {upcomingItems.map((item) => {
                const Icon = item.icon
                const isActive = activePage === item.id
                return (
                  <button
                    key={item.id}
                    type="button"
                    className={`nav-item nav-item-upcoming ${
                      isActive ? 'active' : ''
                    }`}
                    onClick={() => handleSelect(item.id)}
                    title={collapsed ? `${item.label} (Coming Soon)` : undefined}
                  >
                    <Icon size={18} className="nav-icon" />
                    {!collapsed && (
                      <>
                        <span className="nav-label">{item.label}</span>
                        <span className="nav-pill-soon">Soon</span>
                      </>
                    )}
                  </button>
                )
              })}
            </nav>
          </div>

          <div className="nav-group">
            {!collapsed && <p className="nav-group-label">System</p>}
            <nav className="nav-list">
              {systemItems.map((item) => {
                const Icon = item.icon
                const isActive = activePage === item.id
                return (
                  <button
                    key={item.id}
                    type="button"
                    className={`nav-item ${isActive ? 'active' : ''}`}
                    onClick={() => handleSelect(item.id)}
                    title={collapsed ? item.label : undefined}
                  >
                    <Icon size={18} className="nav-icon" />
                    {!collapsed && <span className="nav-label">{item.label}</span>}
                  </button>
                )
              })}
            </nav>
          </div>
        </div>

        <div className="sidebar-footer">
          <button
            type="button"
            className="collapse-btn"
            onClick={onToggleCollapse}
            aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
            title={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          >
            {collapsed ? <ChevronRight size={18} /> : <ChevronLeft size={18} />}
            {!collapsed && <span>Collapse Sidebar</span>}
          </button>
        </div>
      </aside>
    </>
  )
}

export default Sidebar
