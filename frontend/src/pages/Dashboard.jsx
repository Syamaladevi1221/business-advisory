import { useEffect, useState } from 'react'
import {
  ArrowRight,
  ClipboardList,
  Compass,
  Database,
  FileSpreadsheet,
  MapPin,
  MessageSquareText,
  ShieldAlert,
  Sparkles,
  Store,
} from 'lucide-react'
import { recommendLocations } from '../services/locationService'
import KpiCard from '../components/common/KpiCard'
import './Dashboard.css'

const UPCOMING_MODULES = [
  {
    id: 'reviews',
    title: 'Customer Insights',
    description: 'NLP sentiment scoring and customer pain-point extraction across restaurant reviews.',
    icon: MessageSquareText,
  },
  {
    id: 'market-gap',
    title: 'Market Opportunities',
    description: 'Identify underserved cuisine categories and unmet local demand.',
    icon: Compass,
  },
  {
    id: 'financial',
    title: 'Financial Planner',
    description: 'Startup capex, operating cost, and break-even projections.',
    icon: FileSpreadsheet,
  },
  {
    id: 'risk',
    title: 'Business Risk Analysis',
    description: 'Evaluate saturation, pricing pressure, and location risk indicators.',
    icon: ShieldAlert,
  },
  {
    id: 'recommendations',
    title: 'AI Business Recommendations',
    description: 'Unified decision-support summary combining spatial and market signals.',
    icon: Sparkles,
  },
]

function Dashboard({ onNavigate, backendStatus }) {
  const [liveStats, setLiveStats] = useState(null)

  useEffect(() => {
    if (backendStatus !== 'connected') {
      return
    }
    const controller = new AbortController()
    Promise.all([
      recommendLocations({ area: 'Kommadi', limit: 1, signal: controller.signal }),
      recommendLocations({ area: 'Madhurawada', limit: 1, signal: controller.signal }),
    ])
      .then(([kommadiRes, madhurawadaRes]) => {
        setLiveStats({
          kommadiCount: kommadiRes?.meta?.totalCandidatesInArea ?? null,
          madhurawadaCount: madhurawadaRes?.meta?.totalCandidatesInArea ?? null,
          totalDataset: kommadiRes?.meta?.totalCandidatesInDataset ?? null,
          topKommadiScore: kommadiRes?.data?.[0]?.suitabilityScore ?? null,
          topMadhurawadaScore: madhurawadaRes?.data?.[0]?.suitabilityScore ?? null,
        })
      })
      .catch(() => {
        // Keep stats hidden when backend data cannot be retrieved
      })

    return () => controller.abort()
  }, [backendStatus])

  const showLiveStats = backendStatus === 'connected' && liveStats !== null

  return (
    <div className="dashboard-page">
      {/* Welcome Banner */}
      <section className="hero-banner card">
        <div className="hero-content">
          <div className="hero-eyebrow">
            <Database size={14} />
            <span>BizAdvisor AI · Intelligent Business Advisory</span>
          </div>
          <h2>Make Smarter Business Decisions Before Investing Capital</h2>
          <p>
            Evaluate local restaurant competition, nearby educational institutions, and spatial
            suitability across Visakhapatnam using real PostgreSQL/PostGIS data. Start with your
            business requirements or explore a specific spatial module.
          </p>
          <div className="hero-actions">
            <button
              type="button"
              className="btn btn-primary btn-lg"
              onClick={() => onNavigate('business-input')}
            >
              <ClipboardList size={17} />
              Start Your Analysis
              <ArrowRight size={16} />
            </button>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => onNavigate('competitors')}
            >
              <Store size={16} />
              Market & Competitor Insights
            </button>
            <button
              type="button"
              className="btn btn-teal"
              onClick={() => onNavigate('locations')}
            >
              <MapPin size={16} />
              Smart Location Finder
            </button>
          </div>
        </div>

        <div className="hero-steps-panel">
          <div className="steps-panel-title">How BizAdvisor AI Works</div>
          <div className="step-item">
            <span className="step-num">1</span>
            <div>
              <strong>Enter Business Requirements</strong>
              <p>Specify your business type, investment details, and profile.</p>
            </div>
          </div>
          <div className="step-item">
            <span className="step-num">2</span>
            <div>
              <strong>Inspect Market & Competitors</strong>
              <p>Analyze restaurant density, ratings, and pricing on an interactive map.</p>
            </div>
          </div>
          <div className="step-item">
            <span className="step-num">3</span>
            <div>
              <strong>Compare Smart Locations</strong>
              <p>Review preliminary heuristic scores backed by PostGIS spatial counts.</p>
            </div>
          </div>
        </div>
      </section>

      {/* Live Backend Dataset Statistics (shown ONLY when real backend data exists) */}
      {showLiveStats && (
        <section className="section-block">
          <div className="section-heading">
            <h3>Live Dataset Statistics</h3>
            <p>Retrieved directly from your connected Spring Boot & PostGIS backend</p>
          </div>
          <div className="kpi-grid">
            <KpiCard
              label="Total Candidate Sites"
              value={liveStats.totalDataset ?? '—'}
              hint="Indexed in public.location_analysis"
              icon={Database}
              tone="blue"
            />
            <KpiCard
              label="Kommadi Candidates"
              value={liveStats.kommadiCount ?? '—'}
              hint={
                liveStats.topKommadiScore != null
                  ? `Top preliminary score: ${liveStats.topKommadiScore} / 100`
                  : 'Spatial candidates in Kommadi'
              }
              icon={MapPin}
              tone="teal"
            />
            <KpiCard
              label="Madhurawada Candidates"
              value={liveStats.madhurawadaCount ?? '—'}
              hint={
                liveStats.topMadhurawadaScore != null
                  ? `Top preliminary score: ${liveStats.topMadhurawadaScore} / 100`
                  : 'Spatial candidates in Madhurawada'
              }
              icon={MapPin}
              tone="emerald"
            />
          </div>
        </section>
      )}

      {/* Available Modules */}
      <section className="section-block">
        <div className="section-heading">
          <h3>Available Advisory Modules</h3>
          <p>Connected directly to Spring Boot REST APIs and PostGIS spatial queries</p>
        </div>

        <div className="live-modules-grid">
          <article className="module-card card">
            <div className="module-card-top">
              <div className="module-icon module-icon-navy">
                <ClipboardList size={22} />
              </div>
              <span className="badge badge-emerald">Live Module</span>
            </div>
            <h4>Start Business Analysis</h4>
            <p>
              Enter your business concept, investment details, customer assumptions, and profile to
              run an integrated feasibility and spatial opportunity check.
            </p>
            <ul className="module-highlights">
              <li>Guided 3-part entrepreneur intake form</li>
              <li>Financial break-even & payback calculation</li>
              <li>Actionable next steps & key findings</li>
            </ul>
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => onNavigate('business-input')}
            >
              Start Your Analysis
              <ArrowRight size={15} />
            </button>
          </article>

          <article className="module-card card">
            <div className="module-card-top">
              <div className="module-icon module-icon-blue">
                <Store size={22} />
              </div>
              <span className="badge badge-emerald">Live Module</span>
            </div>
            <h4>Market & Competitor Insights</h4>
            <p>
              Analyze restaurants within 500 m, 1 km, and 2 km of any coordinate. Inspect density
              classifications, available ratings, parsed prices, and food types.
            </p>
            <ul className="module-highlights">
              <li>PostGIS radius calculation (SRID 4326)</li>
              <li>Interactive Leaflet map with click-to-select</li>
              <li>Search, sort, and food-type filtering</li>
            </ul>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => onNavigate('competitors')}
            >
              Explore Competitors
              <ArrowRight size={15} />
            </button>
          </article>

          <article className="module-card card">
            <div className="module-card-top">
              <div className="module-icon module-icon-teal">
                <MapPin size={22} />
              </div>
              <span className="badge badge-emerald">Live Module</span>
            </div>
            <h4>Smart Location Finder</h4>
            <p>
              Rank candidate business locations in Kommadi and Madhurawada using preliminary
              heuristic scoring of nearby institutions and competition.
            </p>
            <ul className="module-highlights">
              <li>Transparent heuristic score breakdown per radius</li>
              <li>Synchronized candidate cards, table, and map</li>
              <li>Area boundary polygons & tier indicators</li>
            </ul>
            <button
              type="button"
              className="btn btn-teal"
              onClick={() => onNavigate('locations')}
            >
              Find Smart Locations
              <ArrowRight size={15} />
            </button>
          </article>
        </div>
      </section>

      {/* Planned Modules */}
      <section className="section-block">
        <div className="section-heading">
          <h3>Upcoming Modules</h3>
          <p>Planned capabilities in the BizAdvisor AI decision-support roadmap</p>
        </div>

        <div className="upcoming-grid">
          {UPCOMING_MODULES.map((mod) => {
            const Icon = mod.icon
            return (
              <div
                key={mod.id}
                className="upcoming-card card"
                onClick={() => onNavigate(mod.id)}
                role="button"
                tabIndex={0}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault()
                    onNavigate(mod.id)
                  }
                }}
              >
                <div className="upcoming-card-head">
                  <div className="upcoming-icon">
                    <Icon size={18} />
                  </div>
                  <span className="badge badge-slate">Coming Soon</span>
                </div>
                <h4>{mod.title}</h4>
                <p>{mod.description}</p>
              </div>
            )
          })}
        </div>
      </section>
    </div>
  )
}

export default Dashboard
