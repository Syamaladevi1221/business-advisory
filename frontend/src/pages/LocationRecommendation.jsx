import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import {
  Award,
  Building2,
  GraduationCap,
  HelpCircle,
  Info,
  MapPin,
  RefreshCw,
  School,
  Sparkles,
  Store,
} from 'lucide-react'
import {
  SUPPORTED_AREAS,
  getLocationMapData,
  recommendLocations,
} from '../services/locationService'
import KpiCard from '../components/common/KpiCard'
import {
  EmptyState,
  ErrorState,
  LoadingSkeleton,
  SuccessBanner,
} from '../components/common/StateViews'
import LocationMap from '../components/maps/LocationMap'
import BarComparisonChart from '../components/charts/BarComparisonChart'
import './LocationRecommendation.css'

const DISCLAIMER_TEXT =
  'These recommendations are based on preliminary weighted spatial analysis of available restaurant and educational institution datasets. They are decision-support indicators, not guaranteed predictions of business success.'

function getScoreTier(score) {
  if (score >= 75) return { label: 'High Suitability', badge: 'emerald', tone: 'emerald' }
  if (score >= 45) return { label: 'Moderate Suitability', badge: 'amber', tone: 'amber' }
  return { label: 'Lower Suitability', badge: 'slate', tone: 'slate' }
}

const BREAKDOWN_LABELS = {
  schools500m: 'Schools (500 m)',
  schools1km: 'Schools (1 km)',
  schools2km: 'Schools (2 km)',
  colleges500m: 'Colleges (500 m)',
  colleges1km: 'Colleges (1 km)',
  colleges2km: 'Colleges (2 km)',
  universities500m: 'Universities (500 m)',
  universities1km: 'Universities (1 km)',
  universities2km: 'Universities (2 km)',
  restaurants500m: 'Competitors (500 m)',
  restaurants1km: 'Competitors (1 km)',
  restaurants2km: 'Competitors (2 km)',
}

function LocationRecommendation({ onLocationContextChange }) {
  const [area, setArea] = useState('Kommadi')
  const [limit, setLimit] = useState('10')

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [recommendPayload, setRecommendPayload] = useState(null)
  const [mapPayload, setMapPayload] = useState(null)
  const [selectedCandidateId, setSelectedCandidateId] = useState(null)
  const [successMsg, setSuccessMsg] = useState('')

  const abortRef = useRef(null)
  const mapSectionRef = useRef(null)

  const fetchRecommendations = useCallback(
    async (selectedArea, selectedLimit) => {
      if (abortRef.current) {
        abortRef.current.abort()
      }
      const controller = new AbortController()
      abortRef.current = controller

      setLoading(true)
      setError(null)

      try {
        const [recRes, mapRes] = await Promise.all([
          recommendLocations({
            area: selectedArea,
            limit: selectedLimit,
            signal: controller.signal,
          }),
          getLocationMapData({
            area: selectedArea,
            signal: controller.signal,
          }),
        ])

        setRecommendPayload(recRes)
        setMapPayload(mapRes)
        const first = recRes?.data?.[0] || null
        setSelectedCandidateId(first ? first.candidateId : null)
        setSuccessMsg(
          `Loaded ${recRes?.data?.length ?? 0} recommended location(s) in ${selectedArea}.`
        )
        if (onLocationContextChange) {
          onLocationContextChange(`Area: ${selectedArea}`)
        }
      } catch (err) {
        if (err.code === 'ABORTED') return
        setError(err.message || 'Failed to load location recommendations.')
      } finally {
        setLoading(false)
      }
    },
    [onLocationContextChange]
  )

  useEffect(() => {
    const controller = new AbortController()
    abortRef.current = controller

    Promise.all([
      recommendLocations({
        area: 'Kommadi',
        limit: 10,
        signal: controller.signal,
      }),
      getLocationMapData({
        area: 'Kommadi',
        signal: controller.signal,
      }),
    ])
      .then(([recRes, mapRes]) => {
        setRecommendPayload(recRes)
        setMapPayload(mapRes)
        const first = recRes?.data?.[0] || null
        setSelectedCandidateId(first ? first.candidateId : null)
        setSuccessMsg(
          `Loaded ${recRes?.data?.length ?? 0} recommended location(s) in Kommadi.`
        )
        if (onLocationContextChange) {
          onLocationContextChange('Area: Kommadi')
        }
        setLoading(false)
      })
      .catch((err) => {
        if (err.code === 'ABORTED') return
        setError(err.message || 'Failed to load location recommendations.')
        setLoading(false)
      })

    return () => {
      controller.abort()
    }
  }, [onLocationContextChange])

  const handleSubmit = (e) => {
    e.preventDefault()
    fetchRecommendations(area, Number(limit) || 10)
  }

  const recommendations = useMemo(
    () => recommendPayload?.data || [],
    [recommendPayload]
  )
  const meta = recommendPayload?.meta || null
  const topCandidate = recommendations[0] || null

  const selectedCandidate = useMemo(() => {
    if (!recommendations.length) return null
    return (
      recommendations.find((c) => c.candidateId === selectedCandidateId) ||
      recommendations[0]
    )
  }, [recommendations, selectedCandidateId])

  const handleViewOnMap = (candidate) => {
    setSelectedCandidateId(candidate.candidateId)
    mapSectionRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
  }

  const scoreChartItems = useMemo(() => {
    return recommendations.slice(0, 8).map((c) => {
      const tier = getScoreTier(c.suitabilityScore)
      return {
        label: `#${c.rank} · Candidate ${c.candidateId}`,
        value: c.suitabilityScore,
        displayValue: `${c.suitabilityScore} / 100`,
        tone: tier.tone === 'slate' ? 'blue' : tier.tone,
      }
    })
  }, [recommendations])

  const institutionVsCompetitorItems = useMemo(() => {
    if (!selectedCandidate) return []
    return [
      {
        label: 'Schools (1 km)',
        value: selectedCandidate.schools1km,
        tone: 'teal',
      },
      {
        label: 'Colleges (1 km)',
        value: selectedCandidate.colleges1km,
        tone: 'blue',
      },
      {
        label: 'Universities (1 km)',
        value: selectedCandidate.universities1km,
        tone: 'emerald',
      },
      {
        label: 'Restaurants (1 km)',
        value: selectedCandidate.restaurants1km,
        tone: 'rose',
      },
    ]
  }, [selectedCandidate])

  return (
    <div className="location-page">
      {/* Input Section */}
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">
              <MapPin size={18} />
              Location Recommendation Query
            </h2>
            <p className="card-subtitle">
              Select a target Visakhapatnam area to rank candidate sites using PostGIS spatial counts
            </p>
          </div>
        </div>

        <div className="card-body">
          <form onSubmit={handleSubmit} className="form-grid">
            <div className="form-field">
              <label className="form-label" htmlFor="loc-area">
                Target Area
              </label>
              <select
                id="loc-area"
                className="form-select"
                value={area}
                onChange={(e) => setArea(e.target.value)}
              >
                {SUPPORTED_AREAS.map((a) => (
                  <option key={a} value={a}>
                    {a}
                  </option>
                ))}
              </select>
              <span className="form-hint">Supported areas: Kommadi, Madhurawada</span>
            </div>

            <div className="form-field">
              <label className="form-label" htmlFor="loc-limit">
                Top Candidates to Show
              </label>
              <select
                id="loc-limit"
                className="form-select"
                value={limit}
                onChange={(e) => setLimit(e.target.value)}
              >
                <option value="5">Top 5</option>
                <option value="10">Top 10</option>
                <option value="20">Top 20</option>
                <option value="50">Top 50 (Max)</option>
              </select>
              <span className="form-hint">Ranked by suitability score</span>
            </div>

            <div className="form-actions-inline">
              <button type="submit" className="btn btn-teal" disabled={loading}>
                <Sparkles size={15} />
                {loading ? 'Scoring...' : 'Recommend Locations'}
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                disabled={loading}
                onClick={() => fetchRecommendations(area, Number(limit) || 10)}
              >
                <RefreshCw size={15} className={loading ? 'spin' : ''} />
                Refresh
              </button>
            </div>
          </form>
        </div>
      </section>

      {successMsg && !loading && !error && (
        <SuccessBanner message={successMsg} onDismiss={() => setSuccessMsg('')} />
      )}

      {loading && <LoadingSkeleton rows={6} />}

      {!loading && error && (
        <ErrorState
          title="Location Recommendation Failed"
          message={error}
          onRetry={() => fetchRecommendations(area, Number(limit) || 10)}
        />
      )}

      {!loading && !error && recommendations.length === 0 && (
        <EmptyState
          icon={MapPin}
          title="No candidate locations returned"
          description="No candidate locations were found for the selected area."
        />
      )}

      {!loading && !error && recommendations.length > 0 && (
        <>
          {/* Summary KPI Grid */}
          <section className="kpi-grid">
            <KpiCard
              label="Total Candidates in Area"
              value={meta?.totalCandidatesInArea ?? '—'}
              hint={`Selected area: ${meta?.area || area}`}
              icon={MapPin}
              tone="blue"
            />
            <KpiCard
              label="Recommended Returned"
              value={meta?.returnedCount ?? recommendations.length}
              hint={`Top ${meta?.limit ?? limit} ranked candidates`}
              icon={Award}
              tone="teal"
            />
            <KpiCard
              label="Top Candidate"
              value={topCandidate ? `#${topCandidate.candidateId}` : '—'}
              hint={
                topCandidate
                  ? `${topCandidate.latitude.toFixed(4)}, ${topCandidate.longitude.toFixed(4)}`
                  : ''
              }
              icon={Sparkles}
              tone="emerald"
              badge={topCandidate ? `Score ${topCandidate.suitabilityScore}` : undefined}
            />
            <KpiCard
              label="Competitors (1 km)"
              value={selectedCandidate?.restaurants1km ?? 0}
              hint={`Selected #${selectedCandidate?.candidateId} · 500m: ${selectedCandidate?.restaurants500m}, 2km: ${selectedCandidate?.restaurants2km}`}
              icon={Store}
              tone="rose"
            />
            <KpiCard
              label="Schools (1 km)"
              value={selectedCandidate?.schools1km ?? 0}
              hint={`500m: ${selectedCandidate?.schools500m} · 2km: ${selectedCandidate?.schools2km}`}
              icon={School}
              tone="teal"
            />
            <KpiCard
              label="Colleges & Universities (1 km)"
              value={
                (selectedCandidate?.colleges1km ?? 0) +
                (selectedCandidate?.universities1km ?? 0)
              }
              hint={`Colleges: ${selectedCandidate?.colleges1km} · Univ: ${selectedCandidate?.universities1km}`}
              icon={GraduationCap}
              tone="blue"
            />
          </section>

          {/* Disclaimer Banner */}
          <section className="disclaimer-banner">
            <Info size={18} style={{ flexShrink: 0, marginTop: 2, color: 'var(--teal-600)' }} />
            <div>
              <strong>Preliminary Heuristic Scoring ({meta?.scoreType || 'PRELIMINARY_HEURISTIC'}):</strong>{' '}
              {DISCLAIMER_TEXT}
            </div>
          </section>

          {/* Top Recommendation Cards */}
          <section className="section-block">
            <div className="section-heading">
              <h3>Top Recommended Candidates (Preliminary Heuristic)</h3>
              <p>
                Click &ldquo;View on Map&rdquo; to inspect any candidate&apos;s spatial context and
                score breakdown
              </p>
            </div>

            <div className="candidate-cards-grid">
              {recommendations.slice(0, 6).map((cand) => {
                const tier = getScoreTier(cand.suitabilityScore)
                const isSelected = cand.candidateId === selectedCandidate?.candidateId
                const totalEdu1km =
                  cand.schools1km + cand.colleges1km + cand.universities1km

                return (
                  <article
                    key={cand.candidateId}
                    className={`candidate-card card ${isSelected ? 'candidate-selected' : ''}`}
                  >
                    <div className="candidate-card-top">
                      <span className="rank-pill">Rank #{cand.rank}</span>
                      <span className={`badge badge-${tier.badge}`}>{tier.label}</span>
                    </div>

                    <div className="candidate-score-row">
                      <div>
                        <div className="candidate-id">Candidate #{cand.candidateId}</div>
                        <div className="candidate-coords">
                          {cand.areaName} · {cand.latitude.toFixed(5)}, {cand.longitude.toFixed(5)}
                        </div>
                      </div>
                      <div className="score-circle">
                        <span className="score-num">{cand.suitabilityScore}</span>
                        <span className="score-denom">/100</span>
                      </div>
                    </div>

                    <div className="candidate-metrics">
                      <div className="metric-chip">
                        <Store size={13} />
                        <span>
                          Competitors: <strong>{cand.restaurants1km}</strong> (1 km)
                        </span>
                      </div>
                      <div className="metric-chip">
                        <Building2 size={13} />
                        <span>
                          Institutions: <strong>{totalEdu1km}</strong> (1 km)
                        </span>
                      </div>
                    </div>

                    <button
                      type="button"
                      className={`btn btn-sm ${isSelected ? 'btn-teal' : 'btn-secondary'}`}
                      onClick={() => handleViewOnMap(cand)}
                    >
                      <MapPin size={14} />
                      View on Map
                    </button>
                  </article>
                )
              })}
            </div>
          </section>

          {/* Interactive Map + Explainability Split */}
          <section className="map-explain-grid" ref={mapSectionRef}>
            <div className="card">
              <div className="card-header">
                <div>
                  <h3 className="card-title">
                    <MapPin size={18} />
                    Candidate Locations Map ({meta?.area || area})
                  </h3>
                  <p className="card-subtitle">
                    Click any recommended marker to inspect its score breakdown
                  </p>
                </div>
                {selectedCandidate && (
                  <span className="badge badge-teal">
                    Selected: #{selectedCandidate.candidateId}
                  </span>
                )}
              </div>
              <LocationMap
                recommended={recommendations}
                allCandidates={mapPayload?.data?.candidates || []}
                areaBoundaries={mapPayload?.data?.areaBoundaries || []}
                selectedCandidateId={selectedCandidate?.candidateId}
                onSelectCandidate={(cand) => setSelectedCandidateId(cand.candidateId)}
              />
            </div>

            {/* Explainability Panel */}
            <div className="card">
              <div className="card-header">
                <div>
                  <h3 className="card-title">
                    <HelpCircle size={18} />
                    Why is this location recommended?
                  </h3>
                  <p className="card-subtitle">
                    {selectedCandidate
                      ? `Rank #${selectedCandidate.rank} · Candidate #${selectedCandidate.candidateId} (Raw weighted score: ${selectedCandidate.rawWeightedScore})`
                      : 'Select a candidate to view its breakdown'}
                  </p>
                </div>
              </div>

              {selectedCandidate && (
                <div className="card-body explain-body">
                  <p className="explain-summary">
                    Candidate <strong>#{selectedCandidate.candidateId}</strong> in{' '}
                    <strong>{selectedCandidate.areaName}</strong> achieved a normalized suitability
                    score of <strong>{selectedCandidate.suitabilityScore} / 100</strong>. Within 1
                    km, it has{' '}
                    <strong>
                      {selectedCandidate.schools1km} school(s), {selectedCandidate.colleges1km}{' '}
                      college(s), and {selectedCandidate.universities1km} university(ies)
                    </strong>{' '}
                    against <strong>{selectedCandidate.restaurants1km}</strong> existing
                    restaurant(s).
                  </p>

                  <div className="breakdown-list">
                    {Object.entries(selectedCandidate.scoreBreakdown || {}).map(([key, val]) => {
                      const isPositive = val > 0
                      const isNegative = val < 0
                      return (
                        <div key={key} className="breakdown-row">
                          <span className="breakdown-key">
                            {BREAKDOWN_LABELS[key] || key}
                          </span>
                          <span
                            className={`breakdown-val ${
                              isPositive
                                ? 'val-pos'
                                : isNegative
                                ? 'val-neg'
                                : 'val-zero'
                            }`}
                          >
                            {val > 0 ? `+${val}` : val}
                          </span>
                        </div>
                      )
                    })}
                  </div>

                  {meta?.dataNote && (
                    <p className="explain-note">{meta.dataNote}</p>
                  )}
                </div>
              )}
            </div>
          </section>

          {/* Charts */}
          <section className="two-col-grid">
            <BarComparisonChart
              title="Suitability Score Comparison"
              subtitle="Min-max scaled 0–100 across dataset"
              items={scoreChartItems}
              maxValue={100}
            />
            <BarComparisonChart
              title={`1 km Context: Candidate #${selectedCandidate?.candidateId}`}
              subtitle="Nearby educational institutions vs restaurant competitors"
              items={institutionVsCompetitorItems}
            />
          </section>

          {/* Ranked Comparison Table */}
          <section className="card">
            <div className="card-header">
              <div>
                <h3 className="card-title">Ranked Location Comparison Table</h3>
                <p className="card-subtitle">
                  Click any row to highlight it on the map and inspect its score breakdown
                </p>
              </div>
            </div>

            <div className="table-wrapper">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Rank</th>
                    <th>Candidate ID</th>
                    <th>Latitude</th>
                    <th>Longitude</th>
                    <th>Suitability Score</th>
                    <th>Restaurants (500m / 1km / 2km)</th>
                    <th>Schools (500m / 1km / 2km)</th>
                    <th>Colleges (500m / 1km / 2km)</th>
                    <th>Universities (500m / 1km / 2km)</th>
                  </tr>
                </thead>
                <tbody>
                  {recommendations.map((cand) => {
                    const tier = getScoreTier(cand.suitabilityScore)
                    const isSelected = cand.candidateId === selectedCandidate?.candidateId
                    return (
                      <tr
                        key={cand.candidateId}
                        className={isSelected ? 'row-selected' : ''}
                        onClick={() => setSelectedCandidateId(cand.candidateId)}
                        style={{ cursor: 'pointer' }}
                      >
                        <td style={{ fontWeight: 700 }}>#{cand.rank}</td>
                        <td style={{ fontWeight: 600 }}>#{cand.candidateId}</td>
                        <td style={{ fontVariantNumeric: 'tabular-nums' }}>
                          {cand.latitude.toFixed(5)}
                        </td>
                        <td style={{ fontVariantNumeric: 'tabular-nums' }}>
                          {cand.longitude.toFixed(5)}
                        </td>
                        <td>
                          <span className={`badge badge-${tier.badge}`}>
                            {cand.suitabilityScore}
                          </span>
                        </td>
                        <td style={{ fontVariantNumeric: 'tabular-nums' }}>
                          {cand.restaurants500m} / {cand.restaurants1km} / {cand.restaurants2km}
                        </td>
                        <td style={{ fontVariantNumeric: 'tabular-nums' }}>
                          {cand.schools500m} / {cand.schools1km} / {cand.schools2km}
                        </td>
                        <td style={{ fontVariantNumeric: 'tabular-nums' }}>
                          {cand.colleges500m} / {cand.colleges1km} / {cand.colleges2km}
                        </td>
                        <td style={{ fontVariantNumeric: 'tabular-nums' }}>
                          {cand.universities500m} / {cand.universities1km} / {cand.universities2km}
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}
    </div>
  )
}

export default LocationRecommendation
