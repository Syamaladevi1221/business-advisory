import { Activity, Database, Globe, RefreshCw } from 'lucide-react'
import { API_BASE_URL } from '../services/api'

function SettingsPage({ backendStatus, onRetryConnection }) {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20, maxWidth: 820 }}>
      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">
              <Globe size={18} />
              Backend API Configuration
            </h2>
            <p className="card-subtitle">
              Runtime connection details for the Spring Boot REST API
            </p>
          </div>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={onRetryConnection}
          >
            <RefreshCw size={14} className={backendStatus === 'checking' ? 'spin' : ''} />
            Test Connection
          </button>
        </div>

        <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', paddingBottom: 12, borderBottom: '1px solid var(--border-color)' }}>
            <div>
              <div style={{ fontSize: 13, fontWeight: 600 }}>API Base URL</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>
                Configured via <code>VITE_API_BASE_URL</code>
              </div>
            </div>
            <code style={{ fontFamily: 'var(--font-mono)', fontSize: 13, background: 'var(--bg-subtle)', padding: '5px 10px', borderRadius: 6, border: '1px solid var(--border-color)' }}>
              {API_BASE_URL}
            </code>
          </div>

          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div>
              <div style={{ fontSize: 13, fontWeight: 600 }}>Connection Status</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-muted)' }}>
                Verified against <code>GET /api/locations/recommend</code>
              </div>
            </div>
            <span
              className={`badge ${
                backendStatus === 'connected'
                  ? 'badge-emerald'
                  : backendStatus === 'checking'
                  ? 'badge-amber'
                  : 'badge-rose'
              }`}
            >
              <Activity size={12} />
              {backendStatus === 'connected'
                ? 'Connected'
                : backendStatus === 'checking'
                ? 'Checking...'
                : 'Unreachable'}
            </span>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">
              <Database size={18} />
              Spatial Dataset & Methodology Notes
            </h2>
            <p className="card-subtitle">
              PostgreSQL / PostGIS data sources used by the active modules
            </p>
          </div>
        </div>
        <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 10, fontSize: 13.5, color: 'var(--text-secondary)' }}>
          <p>
            <strong>Competitor Analysis:</strong> Queries <code>public.restaurant_coordinates</code>{' '}
            using PostGIS <code>ST_DWithin</code> / <code>ST_Distance</code> (SRID 4326) and enriches
            records via case-insensitive exact name matching against <code>public.restaurants</code>.
            Coordinate-only records without an attribute match display &ldquo;Not available&rdquo;
            rather than fabricated ratings or prices.
          </p>
          <p>
            <strong>Location Recommendation:</strong> Scores candidate locations from{' '}
            <code>public.candidate_locations</code> and <code>public.location_analysis</code> using
            transparent weighted counts of nearby schools, colleges, universities, and restaurants.
          </p>
        </div>
      </div>
    </div>
  )
}

export default SettingsPage
