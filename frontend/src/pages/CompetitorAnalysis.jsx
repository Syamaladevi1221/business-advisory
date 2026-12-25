import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import {
  AlertCircle,
  ArrowUpDown,
  Compass,
  DollarSign,
  Info,
  MapPin,
  RefreshCw,
  Search,
  Star,
  Store,
} from 'lucide-react'
import { analyzeCompetitors } from '../services/competitorService'
import KpiCard from '../components/common/KpiCard'
import {
  EmptyState,
  ErrorState,
  LoadingSkeleton,
  SuccessBanner,
} from '../components/common/StateViews'
import CompetitorMap from '../components/maps/CompetitorMap'
import BarComparisonChart from '../components/charts/BarComparisonChart'
import './CompetitorAnalysis.css'

const PRESET_LOCATIONS = [
  { label: 'Kommadi Center', lat: '17.827952', lon: '83.351634' },
  { label: 'Madhurawada Hub', lat: '17.801500', lon: '83.342000' },
  { label: 'PM Palem / Cricket Stadium', lat: '17.798500', lon: '83.351200' },
]

const DENSITY_TONE = {
  LOW: 'emerald',
  MODERATE: 'teal',
  HIGH: 'amber',
  VERY_HIGH: 'rose',
}

function CompetitorAnalysis({ onLocationContextChange }) {
  const [latitude, setLatitude] = useState('17.827952')
  const [longitude, setLongitude] = useState('83.351634')
  const [radiusMeters, setRadiusMeters] = useState('2000')
  const [formErrors, setFormErrors] = useState({})

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [responsePayload, setResponsePayload] = useState(null)
  const [successMsg, setSuccessMsg] = useState('')

  // Table filter & sort state
  const [searchQuery, setSearchQuery] = useState('')
  const [foodTypeFilter, setFoodTypeFilter] = useState('ALL')
  const [recordTypeFilter, setRecordTypeFilter] = useState('ALL')
  const [sortBy, setSortBy] = useState('distance_asc')
  const [selectedCompetitor, setSelectedCompetitor] = useState(null)

  const abortRef = useRef(null)

  const validateInputs = useCallback((latStr, lonStr, radStr) => {
    const errors = {}
    const lat = Number(latStr)
    const lon = Number(lonStr)
    const rad = Number(radStr)

    if (latStr.trim() === '' || !Number.isFinite(lat) || lat < -90 || lat > 90) {
      errors.latitude = 'Enter a valid latitude between -90 and 90.'
    }
    if (lonStr.trim() === '' || !Number.isFinite(lon) || lon < -180 || lon > 180) {
      errors.longitude = 'Enter a valid longitude between -180 and 180.'
    }
    if (radStr.trim() === '' || !Number.isFinite(rad) || rad < 100 || rad > 10000) {
      errors.radiusMeters = 'Radius must be between 100 and 10,000 metres.'
    }
    return { errors, lat, lon, rad }
  }, [])

  const runAnalysis = useCallback(
    async (latVal, lonVal, radVal) => {
      if (abortRef.current) {
        abortRef.current.abort()
      }
      const controller = new AbortController()
      abortRef.current = controller

      setLoading(true)
      setError(null)
      setSelectedCompetitor(null)

      try {
        const res = await analyzeCompetitors({
          latitude: latVal,
          longitude: lonVal,
          radiusMeters: radVal,
          signal: controller.signal,
        })
        setResponsePayload(res)
        setSuccessMsg(
          `Loaded ${res.data?.nearbyCompetitors?.length ?? 0} competitor(s) within ${radVal} m.`
        )
        if (onLocationContextChange) {
          onLocationContextChange(`${latVal.toFixed(4)}, ${lonVal.toFixed(4)} (${radVal}m)`)
        }
      } catch (err) {
        if (err.code === 'ABORTED') return
        setError(err.message || 'Failed to load competitor analysis.')
      } finally {
        setLoading(false)
      }
    },
    [onLocationContextChange]
  )

  // Initial load on mount
  useEffect(() => {
    const controller = new AbortController()
    abortRef.current = controller

    analyzeCompetitors({
      latitude: 17.827952,
      longitude: 83.351634,
      radiusMeters: 2000,
      signal: controller.signal,
    })
      .then((res) => {
        setResponsePayload(res)
        setSuccessMsg(
          `Loaded ${res.data?.nearbyCompetitors?.length ?? 0} competitor(s) within 2000 m.`
        )
        if (onLocationContextChange) {
          onLocationContextChange('17.8280, 83.3516 (2000m)')
        }
        setLoading(false)
      })
      .catch((err) => {
        if (err.code === 'ABORTED') return
        setError(err.message || 'Failed to load competitor analysis.')
        setLoading(false)
      })

    return () => {
      controller.abort()
    }
  }, [onLocationContextChange])

  const handleSubmit = (e) => {
    e.preventDefault()
    const { errors, lat, lon, rad } = validateInputs(latitude, longitude, radiusMeters)
    setFormErrors(errors)
    if (Object.keys(errors).length > 0) return
    runAnalysis(lat, lon, rad)
  }

  const handlePresetClick = (preset) => {
    setLatitude(preset.lat)
    setLongitude(preset.lon)
    setFormErrors({})
    runAnalysis(Number(preset.lat), Number(preset.lon), Number(radiusMeters) || 2000)
  }

  const handleMapClick = useCallback((lat, lon) => {
    setLatitude(String(lat))
    setLongitude(String(lon))
    setFormErrors({})
  }, [])

  const analysis = responsePayload?.data || null
  const meta = responsePayload?.meta || null

  const availableFoodTypes = useMemo(() => {
    if (!analysis?.foodTypeDistribution) return []
    return Object.keys(analysis.foodTypeDistribution)
  }, [analysis])

  const filteredCompetitors = useMemo(() => {
    if (!analysis?.nearbyCompetitors) return []

    const query = searchQuery.trim().toLowerCase()
    const filtered = analysis.nearbyCompetitors.filter((item) => {
      if (query && !item.name?.toLowerCase().includes(query)) {
        return false
      }
      if (recordTypeFilter === 'MATCHED' && !item.attributeMatched) {
        return false
      }
      if (recordTypeFilter === 'UNMATCHED' && item.attributeMatched) {
        return false
      }
      if (foodTypeFilter !== 'ALL') {
        const ft = (item.foodType || '').toLowerCase()
        if (!ft.includes(foodTypeFilter.toLowerCase())) {
          return false
        }
      }
      return true
    })

    return [...filtered].sort((a, b) => {
      if (sortBy === 'distance_asc') return a.distanceMeters - b.distanceMeters
      if (sortBy === 'distance_desc') return b.distanceMeters - a.distanceMeters
      if (sortBy === 'rating_desc') {
        const ra = a.rating != null ? Number(a.rating) : -1
        const rb = b.rating != null ? Number(b.rating) : -1
        return rb - ra
      }
      if (sortBy === 'rating_asc') {
        const ra = a.rating != null ? Number(a.rating) : 999
        const rb = b.rating != null ? Number(b.rating) : 999
        return ra - rb
      }
      return 0
    })
  }, [analysis, searchQuery, recordTypeFilter, foodTypeFilter, sortBy])

  const radiusChartItems = useMemo(() => {
    if (!analysis) return []
    return [
      { label: 'Within 500 metres', value: analysis.countWithin500m, tone: 'teal' },
      { label: 'Within 1 kilometre', value: analysis.countWithin1km, tone: 'blue' },
      { label: 'Within 2 kilometres', value: analysis.countWithin2km, tone: 'emerald' },
    ]
  }, [analysis])

  const foodTypeChartItems = useMemo(() => {
    if (!analysis?.foodTypeDistribution) return []
    return Object.entries(analysis.foodTypeDistribution)
      .slice(0, 8)
      .map(([name, count]) => ({
        label: name,
        value: Number(count),
        tone: 'blue',
      }))
  }, [analysis])

  const ratingChartItems = useMemo(() => {
    if (!analysis?.nearbyCompetitors) return []
    return analysis.nearbyCompetitors
      .filter((c) => c.rating != null)
      .slice(0, 8)
      .map((c) => ({
        label: c.name,
        value: Number(c.rating),
        displayValue: `${c.rating} / 5`,
        tone: 'teal',
      }))
  }, [analysis])

  const priceChartItems = useMemo(() => {
    if (!analysis?.nearbyCompetitors) return []
    return analysis.nearbyCompetitors
      .filter((c) => c.averagePrice != null)
      .map((c) => {
        const match = String(c.averagePrice).replace(/,/g, '').match(/(\d+(?:\.\d+)?)/)
        return match
          ? {
              label: c.name,
              value: Number(match[1]),
              displayValue: c.averagePrice,
              tone: 'amber',
            }
          : null
      })
      .filter(Boolean)
      .slice(0, 8)
  }, [analysis])

  return (
    <div className="competitor-page">
      {/* Input Form */}
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">
              <Compass size={18} />
              Spatial Competitor Search
            </h2>
            <p className="card-subtitle">
              Enter coordinates or click anywhere on the map below to analyze nearby restaurants
            </p>
          </div>

          <div className="preset-pills">
            {PRESET_LOCATIONS.map((preset) => (
              <button
                key={preset.label}
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => handlePresetClick(preset)}
              >
                <MapPin size={13} />
                {preset.label}
              </button>
            ))}
          </div>
        </div>

        <div className="card-body">
          <form onSubmit={handleSubmit} className="form-grid" noValidate>
            <div className="form-field">
              <label className="form-label" htmlFor="comp-lat">
                Latitude
              </label>
              <input
                id="comp-lat"
                type="number"
                step="any"
                className="form-input"
                value={latitude}
                onChange={(e) => setLatitude(e.target.value)}
                placeholder="e.g. 17.827952"
              />
              {formErrors.latitude ? (
                <span className="form-error">{formErrors.latitude}</span>
              ) : (
                <span className="form-hint">Range: -90 to 90 (WGS84)</span>
              )}
            </div>

            <div className="form-field">
              <label className="form-label" htmlFor="comp-lon">
                Longitude
              </label>
              <input
                id="comp-lon"
                type="number"
                step="any"
                className="form-input"
                value={longitude}
                onChange={(e) => setLongitude(e.target.value)}
                placeholder="e.g. 83.351634"
              />
              {formErrors.longitude ? (
                <span className="form-error">{formErrors.longitude}</span>
              ) : (
                <span className="form-hint">Range: -180 to 180 (WGS84)</span>
              )}
            </div>

            <div className="form-field">
              <label className="form-label" htmlFor="comp-radius">
                Analysis Radius (metres)
              </label>
              <select
                id="comp-radius"
                className="form-select"
                value={radiusMeters}
                onChange={(e) => setRadiusMeters(e.target.value)}
              >
                <option value="500">500 m (Immediate)</option>
                <option value="1000">1,000 m (1 km)</option>
                <option value="2000">2,000 m (2 km)</option>
                <option value="5000">5,000 m (5 km)</option>
              </select>
              {formErrors.radiusMeters ? (
                <span className="form-error">{formErrors.radiusMeters}</span>
              ) : (
                <span className="form-hint">Supported: 100 m – 10,000 m</span>
              )}
            </div>

            <div className="form-actions-inline">
              <button type="submit" className="btn btn-primary" disabled={loading}>
                <Search size={15} />
                {loading ? 'Analyzing...' : 'Analyze Competitors'}
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                disabled={loading}
                onClick={() => {
                  const { errors, lat, lon, rad } = validateInputs(
                    latitude,
                    longitude,
                    radiusMeters
                  )
                  setFormErrors(errors)
                  if (Object.keys(errors).length === 0) {
                    runAnalysis(lat, lon, rad)
                  }
                }}
                title="Refresh analysis from backend"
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

      {loading && <LoadingSkeleton rows={5} />}

      {!loading && error && (
        <ErrorState
          title="Competitor Analysis Failed"
          message={error}
          onRetry={() => {
            const { errors, lat, lon, rad } = validateInputs(latitude, longitude, radiusMeters)
            if (Object.keys(errors).length === 0) runAnalysis(lat, lon, rad)
          }}
        />
      )}

      {!loading && !error && analysis && (
        <>
          {/* KPI Grid */}
          <section className="kpi-grid">
            <KpiCard
              label="Within 500 Metres"
              value={analysis.countWithin500m}
              hint="Immediate walking-distance competitors"
              icon={Store}
              tone="teal"
            />
            <KpiCard
              label="Within 1 Kilometre"
              value={analysis.countWithin1km}
              hint="Primary local competition zone"
              icon={Store}
              tone="blue"
            />
            <KpiCard
              label="Within 2 Kilometres"
              value={analysis.countWithin2km}
              hint="Broader neighbourhood catchment"
              icon={Store}
              tone="emerald"
            />
            <KpiCard
              label="Competitor Density"
              value={analysis.densityLevel}
              hint={analysis.densityExplanation}
              icon={AlertCircle}
              tone={DENSITY_TONE[analysis.densityLevel] || 'slate'}
              badge="1 km"
            />
            <KpiCard
              label="Average Rating"
              value={
                analysis.ratingSummary?.averageRating != null
                  ? `${analysis.ratingSummary.averageRating} / 5`
                  : 'Not available'
              }
              hint={
                analysis.ratingSummary?.ratedCompetitorCount > 0
                  ? `Based on ${analysis.ratingSummary.ratedCompetitorCount} rated record(s)`
                  : 'No matched rating records in this radius'
              }
              icon={Star}
              tone={analysis.ratingSummary?.averageRating != null ? 'amber' : 'slate'}
            />
            <KpiCard
              label="Avg Parsed Price"
              value={
                analysis.priceSummary?.averageParsedPrice != null
                  ? `₹${analysis.priceSummary.averageParsedPrice}`
                  : 'Not available'
              }
              hint={
                analysis.priceSummary?.parsedPriceCount > 0
                  ? `Parsed from ${analysis.priceSummary.parsedPriceCount} record(s)`
                  : 'No matched price records in this radius'
              }
              icon={DollarSign}
              tone={analysis.priceSummary?.averageParsedPrice != null ? 'blue' : 'slate'}
            />
          </section>

          {/* Density & Data Accuracy Banner */}
          <section className="disclaimer-banner">
            <Info size={18} style={{ flexShrink: 0, marginTop: 2, color: 'var(--blue-600)' }} />
            <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
              <div>
                <strong>Density Classification ({analysis.densityLevel}):</strong>{' '}
                {analysis.densityExplanation}
              </div>
              <div>
                <strong>Data Accuracy:</strong> {analysis.matchedWithRestaurantDetailsCount} matched
                business record(s) with ratings/pricing and {analysis.unmatchedCoordinateOnlyCount}{' '}
                coordinate-only record(s).{' '}
                {meta?.dataNote ||
                  'Coordinate-only records display "Not available" for missing attributes.'}
              </div>
            </div>
          </section>

          {/* Interactive Map */}
          <section className="card">
            <div className="card-header">
              <div>
                <h3 className="card-title">
                  <MapPin size={18} />
                  Competitor Spatial Map
                </h3>
                <p className="card-subtitle">
                  Query point ({analysis.queryLatitude.toFixed(5)},{' '}
                  {analysis.queryLongitude.toFixed(5)}) · {analysis.nearbyCompetitors.length}{' '}
                  competitor(s) shown
                </p>
              </div>
              <span className="badge badge-blue">
                {meta?.listRadiusMeters ? `${meta.listRadiusMeters} m` : `${radiusMeters} m`} radius
              </span>
            </div>
            <CompetitorMap
              centerLat={analysis.queryLatitude}
              centerLon={analysis.queryLongitude}
              radiusMeters={meta?.listRadiusMeters || Number(radiusMeters) || 2000}
              competitors={analysis.nearbyCompetitors}
              selectedCompetitor={selectedCompetitor}
              onMapClick={handleMapClick}
            />
          </section>

          {/* Charts */}
          <section className="two-col-grid">
            <BarComparisonChart
              title="Competitors by Radius"
              subtitle="Cumulative PostGIS count at 500 m, 1 km, and 2 km"
              items={radiusChartItems}
            />
            <BarComparisonChart
              title="Food Type Distribution"
              subtitle="Available only for matched restaurant attribute records"
              items={foodTypeChartItems}
              emptyMessage="No food type attributes matched for competitors in this radius."
            />
          </section>

          {(ratingChartItems.length > 0 || priceChartItems.length > 0) && (
            <section className="two-col-grid">
              <BarComparisonChart
                title="Competitor Ratings"
                subtitle="Rated matched restaurants (scale 0–5)"
                items={ratingChartItems}
                maxValue={5}
                emptyMessage="No rated competitors in this radius."
              />
              <BarComparisonChart
                title="Parsed Average Prices"
                subtitle={analysis.priceSummary?.note || 'Extracted first numeric figure'}
                items={priceChartItems}
                emptyMessage="No parsed price data available in this radius."
              />
            </section>
          )}

          {/* Competitor Comparison Table */}
          <section className="card">
            <div className="card-header table-header-wrap">
              <div>
                <h3 className="card-title">Competitor Comparison Table</h3>
                <p className="card-subtitle">
                  Showing {filteredCompetitors.length} of {analysis.nearbyCompetitors.length}{' '}
                  competitor(s) · Click a row to focus on map
                </p>
              </div>

              <div className="table-controls">
                <div className="search-input-wrap">
                  <Search size={14} />
                  <input
                    type="text"
                    className="form-input table-search-input"
                    placeholder="Search restaurant name..."
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                  />
                </div>

                <select
                  className="form-select table-select"
                  value={recordTypeFilter}
                  onChange={(e) => setRecordTypeFilter(e.target.value)}
                  aria-label="Filter by record type"
                >
                  <option value="ALL">All Records</option>
                  <option value="MATCHED">Matched Details Only</option>
                  <option value="UNMATCHED">Coordinate-Only</option>
                </select>

                <select
                  className="form-select table-select"
                  value={foodTypeFilter}
                  onChange={(e) => setFoodTypeFilter(e.target.value)}
                  aria-label="Filter by food type"
                  disabled={availableFoodTypes.length === 0}
                >
                  <option value="ALL">
                    {availableFoodTypes.length === 0 ? 'No Food Types' : 'All Food Types'}
                  </option>
                  {availableFoodTypes.map((ft) => (
                    <option key={ft} value={ft}>
                      {ft}
                    </option>
                  ))}
                </select>

                <div className="sort-wrap">
                  <ArrowUpDown size={14} />
                  <select
                    className="form-select table-select"
                    value={sortBy}
                    onChange={(e) => setSortBy(e.target.value)}
                    aria-label="Sort competitors"
                  >
                    <option value="distance_asc">Distance (Nearest)</option>
                    <option value="distance_desc">Distance (Farthest)</option>
                    <option value="rating_desc">Rating (High to Low)</option>
                    <option value="rating_asc">Rating (Low to High)</option>
                  </select>
                </div>
              </div>
            </div>

            {analysis.nearbyCompetitors.length === 0 ? (
              <div className="card-body">
                <EmptyState
                  icon={Store}
                  title="No competitors found in this radius"
                  description="Try increasing the analysis radius or selecting another location on the map."
                />
              </div>
            ) : filteredCompetitors.length === 0 ? (
              <div className="card-body">
                <EmptyState
                  icon={Search}
                  title="No matching competitors"
                  description="No competitors match your current search or filter criteria."
                  action={
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => {
                        setSearchQuery('')
                        setFoodTypeFilter('ALL')
                        setRecordTypeFilter('ALL')
                      }}
                    >
                      Clear Filters
                    </button>
                  }
                />
              </div>
            ) : (
              <div className="table-wrapper">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Restaurant</th>
                      <th>Record Type</th>
                      <th>Address</th>
                      <th>Distance</th>
                      <th>Rating</th>
                      <th>Food Type</th>
                      <th>Avg Price</th>
                      <th>Vegetarian</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredCompetitors.map((comp, idx) => {
                      const isSelected =
                        selectedCompetitor &&
                        selectedCompetitor.name === comp.name &&
                        selectedCompetitor.latitude === comp.latitude &&
                        selectedCompetitor.longitude === comp.longitude

                      return (
                        <tr
                          key={`${comp.name}-${comp.latitude}-${idx}`}
                          className={isSelected ? 'row-selected' : ''}
                          onClick={() => setSelectedCompetitor(comp)}
                          style={{ cursor: 'pointer' }}
                        >
                          <td style={{ fontWeight: 600 }}>{comp.name}</td>
                          <td>
                            {comp.attributeMatched ? (
                              <span className="badge badge-teal">Matched</span>
                            ) : (
                              <span className="badge badge-slate">Coordinate-Only</span>
                            )}
                          </td>
                          <td className="cell-muted">{comp.address || 'Not available'}</td>
                          <td style={{ fontVariantNumeric: 'tabular-nums', whiteSpace: 'nowrap' }}>
                            {comp.distanceMeters} m
                          </td>
                          <td>
                            {comp.rating != null ? (
                              <span className="badge badge-amber">{comp.rating} / 5</span>
                            ) : (
                              <span className="cell-muted">Not available</span>
                            )}
                          </td>
                          <td className="cell-muted">{comp.foodType || 'Not available'}</td>
                          <td className="cell-muted">{comp.averagePrice || 'Not available'}</td>
                          <td className="cell-muted">{comp.vegetarian || 'Not available'}</td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}
    </div>
  )
}

export default CompetitorAnalysis
