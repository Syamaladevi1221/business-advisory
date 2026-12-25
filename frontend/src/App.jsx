import { useCallback, useEffect, useState } from 'react'
import Sidebar from './components/layout/Sidebar'
import { NAV_ITEMS } from './constants/navigation'
import Topbar from './components/layout/Topbar'
import Dashboard from './pages/Dashboard'
import BusinessInput from './pages/BusinessInput'
import CompetitorAnalysis from './pages/CompetitorAnalysis'
import LocationRecommendation from './pages/LocationRecommendation'
import ComingSoonPage from './pages/ComingSoonPage'
import SettingsPage from './pages/SettingsPage'
import { checkBackendConnection } from './services/locationService'

const PAGE_META = {
  dashboard: {
    title: 'Overview',
    subtitle: 'BizAdvisor AI · Intelligent Business Advisory',
  },
  'business-input': {
    title: 'Start Business Analysis',
    subtitle: 'Enter business, investment, and entrepreneur details to discover opportunities',
  },
  competitors: {
    title: 'Market & Competitor Insights',
    subtitle: 'PostGIS spatial density, ratings, pricing, and nearby restaurant comparison',
  },
  locations: {
    title: 'Smart Location Finder',
    subtitle: 'Preliminary heuristic spatial suitability scoring across Kommadi and Madhurawada',
  },
  reviews: {
    title: 'Customer Insights',
    subtitle: 'Customer review sentiment and topic extraction (Coming Soon)',
  },
  'market-gap': {
    title: 'Market Opportunities',
    subtitle: 'Underserved cuisine and demand gap analysis (Coming Soon)',
  },
  financial: {
    title: 'Financial Planner',
    subtitle: 'Capital expenditure and break-even modeling (Coming Soon)',
  },
  risk: {
    title: 'Business Risk Analysis',
    subtitle: 'Competition saturation and market risk indicators (Coming Soon)',
  },
  recommendations: {
    title: 'AI Business Recommendations',
    subtitle: 'Integrated AI advisory summary (Coming Soon)',
  },
  settings: {
    title: 'Settings',
    subtitle: 'Backend API endpoint configuration and spatial dataset diagnostics',
  },
}

function App() {
  const [activePage, setActivePage] = useState('dashboard')
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false)
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const [backendStatus, setBackendStatus] = useState('checking')
  const [locationContext, setLocationContext] = useState('Visakhapatnam · Kommadi / Madhurawada')

  const verifyBackend = useCallback(async () => {
    setBackendStatus('checking')
    try {
      await checkBackendConnection()
      setBackendStatus('connected')
    } catch {
      setBackendStatus('offline')
    }
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    checkBackendConnection({ signal: controller.signal })
      .then(() => {
        if (!controller.signal.aborted) setBackendStatus('connected')
      })
      .catch((err) => {
        if (err.code !== 'ABORTED' && !controller.signal.aborted) {
          setBackendStatus('offline')
        }
      })
    return () => controller.abort()
  }, [])

  const currentMeta = PAGE_META[activePage] || PAGE_META.dashboard
  const activeNav = NAV_ITEMS.find((item) => item.id === activePage)

  return (
    <div className="app-shell">
      <Sidebar
        activePage={activePage}
        onNavigate={setActivePage}
        collapsed={sidebarCollapsed}
        onToggleCollapse={() => setSidebarCollapsed((prev) => !prev)}
        mobileOpen={mobileMenuOpen}
        onCloseMobile={() => setMobileMenuOpen(false)}
      />

      <div className="main-workspace">
        <Topbar
          title={currentMeta.title}
          subtitle={currentMeta.subtitle}
          locationContext={locationContext}
          backendStatus={backendStatus}
          onRetryConnection={verifyBackend}
          onOpenMobileMenu={() => setMobileMenuOpen(true)}
        />

        <main className="page-container">
          {activePage === 'dashboard' && (
            <Dashboard onNavigate={setActivePage} backendStatus={backendStatus} />
          )}

          {activePage === 'business-input' && (
            <BusinessInput
              onNavigate={setActivePage}
              onLocationContextChange={setLocationContext}
            />
          )}

          {activePage === 'competitors' && (
            <CompetitorAnalysis onLocationContextChange={setLocationContext} />
          )}

          {activePage === 'locations' && (
            <LocationRecommendation onLocationContextChange={setLocationContext} />
          )}

          {activePage === 'settings' && (
            <SettingsPage
              backendStatus={backendStatus}
              onRetryConnection={verifyBackend}
            />
          )}

          {activeNav?.comingSoon && (
            <ComingSoonPage
              moduleTitle={activeNav.label}
              onNavigate={setActivePage}
            />
          )}
        </main>
      </div>
    </div>
  )
}

export default App
