import { useState } from 'react'
import {
  AlertTriangle,
  ArrowRight,
  Briefcase,
  CheckCircle2,
  ClipboardList,
  DollarSign,
  MapPin,
  RotateCcw,
  Sparkles,
  Store,
  UserCheck,
} from 'lucide-react'
import { analyzeBusinessRequirements } from '../services/businessService'
import { SUPPORTED_AREAS } from '../services/locationService'
import KpiCard from '../components/common/KpiCard'
import { ErrorState, LoadingSkeleton, SuccessBanner } from '../components/common/StateViews'
import './BusinessInput.css'

const BUSINESS_TYPES = [
  'Restaurant',
  'Cafe / Coffee Shop',
  'Quick Service Restaurant',
  'Bakery & Desserts',
  'Cloud Kitchen',
  'Biryani / Family Dining',
]

const TARGET_CUSTOMER_GROUPS = [
  'Students',
  'Families',
  'Working Professionals',
  'General Public',
  'Other',
  'Not Sure',
]

const ENTREPRENEUR_GOALS = [
  'Launch a profitable neighborhood outlet',
  'Capture student & campus footfall',
  'Test a low-investment cloud kitchen',
  'Expand an existing food brand',
]

const INITIAL_FORM = {
  // 1. Business Information
  businessType: 'Restaurant',
  businessIdea: '',
  targetCustomerGroup: '',
  area: 'Kommadi',
  topLocationsLimit: '5',
  latitude: '',
  longitude: '',

  // 2. Investment Details
  includeFinancials: true,
  initialInvestment: '1500000',
  expectedSellingPrice: '250',
  monthlyRent: '45000',
  employeeExpenses: '90000',
  otherOperatingExpenses: '35000',
  operatingDaysPerMonth: '26',

  // 3. Entrepreneur Profile
  skills: '',
  primaryGoal: ENTREPRENEUR_GOALS[0],
}

function BusinessInput({ onNavigate, onLocationContextChange }) {
  const [form, setForm] = useState(INITIAL_FORM)
  const [errors, setErrors] = useState({})
  const [loading, setLoading] = useState(false)
  const [apiError, setApiError] = useState(null)
  const [result, setResult] = useState(null)
  const [meta, setMeta] = useState(null)
  const [successMsg, setSuccessMsg] = useState('')

  const handleChange = (e) => {
    const { name, value, type, checked } = e.target
    setForm((prev) => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : value,
    }))
    if (errors[name]) {
      setErrors((prev) => ({ ...prev, [name]: undefined }))
    }
  }

  const validate = () => {
    const nextErrors = {}
    if (!form.businessType.trim()) {
      nextErrors.businessType = 'Select a business type.'
    }
    const hasLat = form.latitude.trim() !== ''
    const hasLon = form.longitude.trim() !== ''
    if (hasLat !== hasLon) {
      nextErrors.latitude = 'Provide both latitude and longitude, or leave both blank.'
      nextErrors.longitude = 'Provide both latitude and longitude, or leave both blank.'
    } else if (hasLat && hasLon) {
      const lat = Number(form.latitude)
      const lon = Number(form.longitude)
      if (!Number.isFinite(lat) || lat < -90 || lat > 90) {
        nextErrors.latitude = 'Latitude must be between -90 and 90.'
      }
      if (!Number.isFinite(lon) || lon < -180 || lon > 180) {
        nextErrors.longitude = 'Longitude must be between -180 and 180.'
      }
    }

    const limitNum = Number(form.topLocationsLimit)
    if (!Number.isInteger(limitNum) || limitNum < 1 || limitNum > 20) {
      nextErrors.topLocationsLimit = 'Enter a whole number between 1 and 20.'
    }

    if (form.includeFinancials) {
      const inv = Number(form.initialInvestment)
      const price = Number(form.expectedSellingPrice)
      const rent = Number(form.monthlyRent)
      const emp = Number(form.employeeExpenses)
      const other = Number(form.otherOperatingExpenses)
      const days = Number(form.operatingDaysPerMonth)

      if (!Number.isFinite(inv) || inv <= 0) nextErrors.initialInvestment = 'Must be greater than 0.'
      if (!Number.isFinite(price) || price <= 0) {
        nextErrors.expectedSellingPrice = 'Must be greater than 0.'
      }
      if (!Number.isFinite(rent) || rent < 0) nextErrors.monthlyRent = 'Cannot be negative.'
      if (!Number.isFinite(emp) || emp < 0) nextErrors.employeeExpenses = 'Cannot be negative.'
      if (!Number.isFinite(other) || other < 0) {
        nextErrors.otherOperatingExpenses = 'Cannot be negative.'
      }
      if (!Number.isInteger(days) || days < 1 || days > 31) {
        nextErrors.operatingDaysPerMonth = 'Must be between 1 and 31 days.'
      }
    }

    return nextErrors
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    const validationErrors = validate()
    setErrors(validationErrors)
    if (Object.keys(validationErrors).length > 0) return

    setLoading(true)
    setApiError(null)
    setSuccessMsg('')

    const payload = {
      businessType: form.businessType.trim(),
      area: form.area || null,
      latitude: form.latitude.trim() !== '' ? Number(form.latitude) : null,
      longitude: form.longitude.trim() !== '' ? Number(form.longitude) : null,
      topLocationsLimit: Number(form.topLocationsLimit) || 5,
      financials: form.includeFinancials
        ? {
            businessType: form.businessType.trim(),
            initialInvestment: Number(form.initialInvestment),
            expectedSellingPrice: Number(form.expectedSellingPrice),
            estimatedDailyCustomers: 50,
            monthlyRent: Number(form.monthlyRent),
            employeeExpenses: Number(form.employeeExpenses),
            otherOperatingExpenses: Number(form.otherOperatingExpenses),
            operatingDaysPerMonth: Number(form.operatingDaysPerMonth),
          }
        : null,
    }

    try {
      const res = await analyzeBusinessRequirements(payload)
      setResult(res.data)
      setMeta(res.meta || null)
      setSuccessMsg('Business opportunity analysis completed using Spring Boot & PostGIS.')
      if (onLocationContextChange && res.data?.targetArea) {
        onLocationContextChange(`Area: ${res.data.targetArea}`)
      }
    } catch (err) {
      setApiError(err.message || 'Failed to analyze business requirements.')
    } finally {
      setLoading(false)
    }
  }

  const handleReset = () => {
    setForm(INITIAL_FORM)
    setErrors({})
    setApiError(null)
    setResult(null)
    setSuccessMsg('')
  }

  return (
    <div className="business-input-page">
      <form onSubmit={handleSubmit} className="bi-form" noValidate>
        {/* Header */}
        <section className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">
                <ClipboardList size={18} />
                Start Business Analysis
              </h2>
              <p className="card-subtitle">
                Complete the three sections below to evaluate spatial competition, location
                suitability, and investment feasibility.
              </p>
            </div>
            <button type="button" className="btn btn-secondary btn-sm" onClick={handleReset}>
              <RotateCcw size={14} />
              Reset Defaults
            </button>
          </div>
        </section>

        {/* Section 1: Business Information */}
        <section className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">
                <Briefcase size={17} />
                1. Business Information
              </h3>
              <p className="card-subtitle">
                Define your food business category, target area, and optional customer group
              </p>
            </div>
          </div>
          <div className="card-body bi-section-body">
            <div className="form-grid">
              <div className="form-field">
                <label className="form-label" htmlFor="bi-type">
                  Business Type
                </label>
                <select
                  id="bi-type"
                  name="businessType"
                  className="form-select"
                  value={form.businessType}
                  onChange={handleChange}
                >
                  {BUSINESS_TYPES.map((t) => (
                    <option key={t} value={t}>
                      {t}
                    </option>
                  ))}
                </select>
                {errors.businessType ? (
                  <span className="form-error">{errors.businessType}</span>
                ) : (
                  <span className="form-hint">Example: Restaurant, Cafe / Coffee Shop</span>
                )}
              </div>

              <div className="form-field">
                <label className="form-label" htmlFor="bi-area">
                  Target Area
                </label>
                <select
                  id="bi-area"
                  name="area"
                  className="form-select"
                  value={form.area}
                  onChange={handleChange}
                >
                  {SUPPORTED_AREAS.map((a) => (
                    <option key={a} value={a}>
                      {a}
                    </option>
                  ))}
                </select>
                <span className="form-hint">Available PostGIS areas: Kommadi, Madhurawada</span>
              </div>

              <div className="form-field">
                <label className="form-label" htmlFor="bi-customer-group">
                  Target Customer Group (Optional)
                </label>
                <select
                  id="bi-customer-group"
                  name="targetCustomerGroup"
                  className="form-select"
                  value={form.targetCustomerGroup}
                  onChange={handleChange}
                >
                  <option value="">Select target customer group (Optional)</option>
                  {TARGET_CUSTOMER_GROUPS.map((group) => (
                    <option key={group} value={group}>
                      {group}
                    </option>
                  ))}
                </select>
                <span className="form-hint">Optional: Helps frame your business focus</span>
              </div>

              <div className="form-field">
                <label className="form-label" htmlFor="bi-limit">
                  Candidate Locations to Evaluate
                </label>
                <input
                  id="bi-limit"
                  name="topLocationsLimit"
                  type="number"
                  min="1"
                  max="20"
                  className="form-input"
                  value={form.topLocationsLimit}
                  onChange={handleChange}
                />
                {errors.topLocationsLimit ? (
                  <span className="form-error">{errors.topLocationsLimit}</span>
                ) : (
                  <span className="form-hint">Recommended: 5 to 10 sites (max 20)</span>
                )}
              </div>
            </div>

            <div className="form-grid">
              <div className="form-field">
                <label className="form-label" htmlFor="bi-idea">
                  Business Concept (Optional)
                </label>
                <input
                  id="bi-idea"
                  name="businessIdea"
                  type="text"
                  className="form-input"
                  placeholder="Example: Quick-service South Indian & coffee cafe"
                  value={form.businessIdea}
                  onChange={handleChange}
                />
              </div>

              <div className="form-field">
                <label className="form-label" htmlFor="bi-lat">
                  Custom Latitude (Optional)
                </label>
                <input
                  id="bi-lat"
                  name="latitude"
                  type="number"
                  step="any"
                  className="form-input"
                  placeholder="e.g. 17.827952 (blank = top area site)"
                  value={form.latitude}
                  onChange={handleChange}
                />
                {errors.latitude && <span className="form-error">{errors.latitude}</span>}
              </div>

              <div className="form-field">
                <label className="form-label" htmlFor="bi-lon">
                  Custom Longitude (Optional)
                </label>
                <input
                  id="bi-lon"
                  name="longitude"
                  type="number"
                  step="any"
                  className="form-input"
                  placeholder="e.g. 83.351634 (blank = top area site)"
                  value={form.longitude}
                  onChange={handleChange}
                />
                {errors.longitude && <span className="form-error">{errors.longitude}</span>}
              </div>
            </div>
          </div>
        </section>

        {/* Section 2: Investment Details */}
        <section className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">
                <DollarSign size={17} />
                2. Investment Details
              </h3>
              <p className="card-subtitle">
                Estimate startup capital, pricing, and monthly fixed operating costs in INR (₹)
              </p>
            </div>
            <label className="bi-checkbox-label">
              <input
                type="checkbox"
                name="includeFinancials"
                checked={form.includeFinancials}
                onChange={handleChange}
              />
              <span>Include Financial Feasibility</span>
            </label>
          </div>

          {form.includeFinancials && (
            <div className="card-body">
              <div className="form-grid">
                <div className="form-field">
                  <label className="form-label" htmlFor="bi-inv">
                    Initial Investment (₹)
                  </label>
                  <input
                    id="bi-inv"
                    name="initialInvestment"
                    type="number"
                    className="form-input"
                    value={form.initialInvestment}
                    onChange={handleChange}
                  />
                  {errors.initialInvestment ? (
                    <span className="form-error">{errors.initialInvestment}</span>
                  ) : (
                    <span className="form-hint">Example: 1500000 (₹15 Lakhs setup)</span>
                  )}
                </div>

                <div className="form-field">
                  <label className="form-label" htmlFor="bi-price">
                    Expected Selling Price (₹)
                  </label>
                  <input
                    id="bi-price"
                    name="expectedSellingPrice"
                    type="number"
                    className="form-input"
                    value={form.expectedSellingPrice}
                    onChange={handleChange}
                  />
                  {errors.expectedSellingPrice ? (
                    <span className="form-error">{errors.expectedSellingPrice}</span>
                  ) : (
                    <span className="form-hint">Average ticket price (e.g. ₹250)</span>
                  )}
                </div>

                <div className="form-field">
                  <label className="form-label" htmlFor="bi-rent">
                    Monthly Rent (₹)
                  </label>
                  <input
                    id="bi-rent"
                    name="monthlyRent"
                    type="number"
                    className="form-input"
                    value={form.monthlyRent}
                    onChange={handleChange}
                  />
                  {errors.monthlyRent ? (
                    <span className="form-error">{errors.monthlyRent}</span>
                  ) : (
                    <span className="form-hint">Example: 45000 / month</span>
                  )}
                </div>

                <div className="form-field">
                  <label className="form-label" htmlFor="bi-emp">
                    Staff & Payroll / Month (₹)
                  </label>
                  <input
                    id="bi-emp"
                    name="employeeExpenses"
                    type="number"
                    className="form-input"
                    value={form.employeeExpenses}
                    onChange={handleChange}
                  />
                  {errors.employeeExpenses ? (
                    <span className="form-error">{errors.employeeExpenses}</span>
                  ) : (
                    <span className="form-hint">Example: 90000 / month</span>
                  )}
                </div>

                <div className="form-field">
                  <label className="form-label" htmlFor="bi-other">
                    Utilities & Other Fixed Costs (₹)
                  </label>
                  <input
                    id="bi-other"
                    name="otherOperatingExpenses"
                    type="number"
                    className="form-input"
                    value={form.otherOperatingExpenses}
                    onChange={handleChange}
                  />
                  {errors.otherOperatingExpenses ? (
                    <span className="form-error">{errors.otherOperatingExpenses}</span>
                  ) : (
                    <span className="form-hint">Example: 35000 (electricity, marketing)</span>
                  )}
                </div>

                <div className="form-field">
                  <label className="form-label" htmlFor="bi-days">
                    Operating Days / Month
                  </label>
                  <input
                    id="bi-days"
                    name="operatingDaysPerMonth"
                    type="number"
                    min="1"
                    max="31"
                    className="form-input"
                    value={form.operatingDaysPerMonth}
                    onChange={handleChange}
                  />
                  {errors.operatingDaysPerMonth ? (
                    <span className="form-error">{errors.operatingDaysPerMonth}</span>
                  ) : (
                    <span className="form-hint">Between 1 and 31 days</span>
                  )}
                </div>
              </div>
            </div>
          )}
        </section>

        {/* Section 3: Entrepreneur Profile */}
        <section className="card">
          <div className="card-header">
            <div>
              <h3 className="card-title">
                <UserCheck size={17} />
                3. Entrepreneur Profile
              </h3>
              <p className="card-subtitle">
                Capture your primary business objective and operational background
              </p>
            </div>
          </div>
          <div className="card-body">
            <div className="form-grid">
              <div className="form-field">
                <label className="form-label" htmlFor="bi-goal">
                  Primary Business Goal
                </label>
                <select
                  id="bi-goal"
                  name="primaryGoal"
                  className="form-select"
                  value={form.primaryGoal}
                  onChange={handleChange}
                >
                  {ENTREPRENEUR_GOALS.map((g) => (
                    <option key={g} value={g}>
                      {g}
                    </option>
                  ))}
                </select>
              </div>

              <div className="form-field">
                <label className="form-label" htmlFor="bi-skills">
                  Relevant Skills / Experience (Optional)
                </label>
                <input
                  id="bi-skills"
                  name="skills"
                  type="text"
                  className="form-input"
                  placeholder="Example: 3 years in hospitality, operations & vendor management"
                  value={form.skills}
                  onChange={handleChange}
                />
              </div>
            </div>
          </div>
        </section>

        <div className="bi-submit-row">
          <button type="submit" className="btn btn-primary btn-lg" disabled={loading}>
            <Sparkles size={17} />
            {loading ? 'Analyzing Business Opportunities...' : 'Find Business Opportunities'}
          </button>
        </div>
      </form>

      {successMsg && !loading && !apiError && (
        <SuccessBanner message={successMsg} onDismiss={() => setSuccessMsg('')} />
      )}

      {loading && <LoadingSkeleton rows={4} />}

      {!loading && apiError && (
        <ErrorState title="Business Analysis Failed" message={apiError} />
      )}

      {!loading && !apiError && result && (
        <div className="bi-results">
          <section className="kpi-grid">
            <KpiCard
              label="Business Type"
              value={result.businessType}
              hint={`Target area: ${result.targetArea || 'Custom Coordinates'}`}
              icon={ClipboardList}
              tone="blue"
            />
            <KpiCard
              label="Nearby Competitors (1 km)"
              value={result.competitorAnalysis?.countWithin1km ?? '—'}
              hint={result.competitorAnalysis?.densityExplanation || 'Spatial competitor check'}
              icon={Store}
              tone="teal"
              badge={result.competitorAnalysis?.densityLevel}
            />
            <KpiCard
              label="Top Recommended Locations"
              value={result.topRecommendedLocations?.length ?? 0}
              hint={
                result.topRecommendedLocations?.[0]
                  ? `Top #${result.topRecommendedLocations[0].candidateId} (Preliminary Score ${result.topRecommendedLocations[0].suitabilityScore})`
                  : 'No area candidates'
              }
              icon={MapPin}
              tone="emerald"
            />
            {result.financialFeasibility && (
              <KpiCard
                label="Est. Monthly Profit"
                value={`₹${Number(result.financialFeasibility.estimatedMonthlyProfit ?? 0).toLocaleString('en-IN')}`}
                hint={`Payback: ${
                  result.financialFeasibility.paybackMonths != null
                    ? `${result.financialFeasibility.paybackMonths} months`
                    : result.financialFeasibility.breakEvenStatus || 'N/A'
                }`}
                icon={DollarSign}
                tone={result.financialFeasibility.profitable ? 'emerald' : 'rose'}
              />
            )}
          </section>

          {result.recommendation && (
            <section className="card">
              <div className="card-header">
                <div>
                  <h3 className="card-title">
                    <Sparkles size={18} />
                    Advisory Summary
                  </h3>
                  <p className="card-subtitle">
                    Mode: {meta?.generationMode || result.recommendation.generationMode} ·
                    Coordinates source: {result.coordinatesSource}
                  </p>
                </div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={() => onNavigate('competitors')}
                  >
                    Market & Competitor Insights
                    <ArrowRight size={13} />
                  </button>
                  <button
                    type="button"
                    className="btn btn-teal btn-sm"
                    onClick={() => onNavigate('locations')}
                  >
                    Smart Location Finder
                    <ArrowRight size={13} />
                  </button>
                </div>
              </div>

              <div className="card-body bi-summary-body">
                <p className="bi-summary-text">{result.recommendation.summary}</p>

                <div className="two-col-grid">
                  <div className="bi-list-box">
                    <h4>
                      <CheckCircle2 size={15} />
                      Key Findings
                    </h4>
                    <ul>
                      {(result.recommendation.keyFindings || []).map((item, idx) => (
                        <li key={idx}>{item}</li>
                      ))}
                    </ul>
                  </div>

                  <div className="bi-list-box">
                    <h4>
                      <AlertTriangle size={15} />
                      Actionable Next Steps
                    </h4>
                    <ul>
                      {(result.recommendation.actionableNextSteps || []).map((item, idx) => (
                        <li key={idx}>{item}</li>
                      ))}
                    </ul>
                  </div>
                </div>
              </div>
            </section>
          )}
        </div>
      )}
    </div>
  )
}

export default BusinessInput
