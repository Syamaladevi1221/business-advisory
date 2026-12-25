import { ArrowLeft, Clock, MapPin, Store } from 'lucide-react'

function ComingSoonPage({ moduleTitle, onNavigate }) {
  return (
    <div className="card" style={{ padding: '40px 28px', textAlign: 'center', maxWidth: 680, margin: '20px auto' }}>
      <div
        style={{
          width: 54,
          height: 54,
          borderRadius: 14,
          background: 'var(--blue-50)',
          color: 'var(--blue-600)',
          display: 'inline-flex',
          alignItems: 'center',
          justifyContent: 'center',
          marginBottom: 16,
        }}
      >
        <Clock size={26} />
      </div>

      <div style={{ marginBottom: 10 }}>
        <span className="badge badge-slate">Coming Soon</span>
      </div>

      <h2 style={{ fontSize: 22, fontWeight: 700, marginBottom: 10 }}>
        {moduleTitle}
      </h2>

      <p style={{ fontSize: 14.5, color: 'var(--text-secondary)', maxWidth: 500, margin: '0 auto 24px' }}>
        This module is part of the AI-Powered Business Opportunity Discovery & Decision Support
        roadmap and is not yet enabled in this release. You can use the two live spatial
        intelligence modules right now.
      </p>

      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10, justifyContent: 'center' }}>
        <button
          type="button"
          className="btn btn-secondary"
          onClick={() => onNavigate('dashboard')}
        >
          <ArrowLeft size={15} />
          Back to Overview
        </button>
        <button
          type="button"
          className="btn btn-primary"
          onClick={() => onNavigate('competitors')}
        >
          <Store size={15} />
          Market & Competitor Insights
        </button>
        <button
          type="button"
          className="btn btn-teal"
          onClick={() => onNavigate('locations')}
        >
          <MapPin size={15} />
          Smart Location Finder
        </button>
      </div>
    </div>
  )
}

export default ComingSoonPage
