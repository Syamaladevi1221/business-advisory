import { useEffect, useRef } from 'react'
import L from 'leaflet'
import './MapStyles.css'

function getTierColor(score) {
  if (score >= 75) return '#059669'
  if (score >= 45) return '#d97706'
  return '#64748b'
}

function LocationMap({
  recommended = [],
  allCandidates = [],
  areaBoundaries = [],
  selectedCandidateId,
  onSelectCandidate,
}) {
  const containerRef = useRef(null)
  const mapRef = useRef(null)
  const layerGroupRef = useRef(null)
  const markersByIdRef = useRef(new Map())
  const onSelectRef = useRef(onSelectCandidate)

  useEffect(() => {
    onSelectRef.current = onSelectCandidate
  }, [onSelectCandidate])

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return

    const map = L.map(containerRef.current, {
      center: [17.815, 83.348],
      zoom: 13,
      zoomControl: true,
    })

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors',
      maxZoom: 19,
    }).addTo(map)

    layerGroupRef.current = L.layerGroup().addTo(map)
    mapRef.current = map

    return () => {
      map.remove()
      mapRef.current = null
      layerGroupRef.current = null
    }
  }, [])

  useEffect(() => {
    const map = mapRef.current
    const group = layerGroupRef.current
    if (!map || !group) return

    group.clearLayers()
    markersByIdRef.current.clear()

    const bounds = L.latLngBounds([])

    // Render area boundary polygons if available
    areaBoundaries.forEach((boundary) => {
      if (!boundary.geoJson) return
      try {
        const parsed = JSON.parse(boundary.geoJson)
        const geoLayer = L.geoJSON(parsed, {
          style: {
            color: '#1e3a6d',
            weight: 2,
            dashArray: '4, 4',
            fillColor: '#2563eb',
            fillOpacity: 0.04,
          },
        }).addTo(group)
        const layerBounds = geoLayer.getBounds()
        if (layerBounds.isValid()) {
          bounds.extend(layerBounds)
        }
      } catch {
        // Ignore malformed GeoJSON gracefully
      }
    })

    const recommendedById = new Map(recommended.map((c) => [c.candidateId, c]))

    // Render non-recommended candidates in the background first
    allCandidates.forEach((cand) => {
      if (recommendedById.has(cand.candidateId)) return
      if (!Number.isFinite(cand.latitude) || !Number.isFinite(cand.longitude)) return

      const marker = L.circleMarker([cand.latitude, cand.longitude], {
        radius: 4.5,
        color: '#ffffff',
        weight: 1,
        fillColor: '#94a3b8',
        fillOpacity: 0.65,
      }).addTo(group)

      marker.bindPopup(
        `<div class="map-popup">
          <div class="map-popup-title">Candidate #${cand.candidateId}</div>
          <div class="map-popup-row"><span class="map-popup-label">Area:</span><span>${cand.areaName}</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Score:</span><span>${cand.suitabilityScore}</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Restaurants (1 km):</span><span>${cand.restaurants1km}</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Schools (1 km):</span><span>${cand.schools1km}</span></div>
        </div>`
      )

      bounds.extend([cand.latitude, cand.longitude])
    })

    // Render recommended candidates prominently
    recommended.forEach((cand) => {
      if (!Number.isFinite(cand.latitude) || !Number.isFinite(cand.longitude)) return

      const isSelected = cand.candidateId === selectedCandidateId
      const tierColor = getTierColor(cand.suitabilityScore)

      const marker = L.circleMarker([cand.latitude, cand.longitude], {
        radius: isSelected ? 11 : 8,
        color: isSelected ? '#e11d48' : '#ffffff',
        weight: isSelected ? 3 : 2,
        fillColor: tierColor,
        fillOpacity: 0.95,
      }).addTo(group)

      marker.bindPopup(
        `<div class="map-popup">
          <div class="map-popup-title">Rank #${cand.rank} · Candidate #${cand.candidateId}</div>
          <div class="map-popup-row"><span class="map-popup-label">Area:</span><span>${cand.areaName}</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Suitability Score:</span><span><strong>${cand.suitabilityScore}</strong> / 100</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Restaurants (500m / 1km / 2km):</span><span>${cand.restaurants500m} / ${cand.restaurants1km} / ${cand.restaurants2km}</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Schools (500m / 1km / 2km):</span><span>${cand.schools500m} / ${cand.schools1km} / ${cand.schools2km}</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Colleges (500m / 1km / 2km):</span><span>${cand.colleges500m} / ${cand.colleges1km} / ${cand.colleges2km}</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Universities (500m / 1km / 2km):</span><span>${cand.universities500m} / ${cand.universities1km} / ${cand.universities2km}</span></div>
        </div>`
      )

      marker.on('click', () => {
        if (onSelectRef.current) {
          onSelectRef.current(cand)
        }
      })

      markersByIdRef.current.set(cand.candidateId, marker)
      bounds.extend([cand.latitude, cand.longitude])
    })

    if (bounds.isValid()) {
      map.fitBounds(bounds, { padding: [36, 36], maxZoom: 15 })
    }
  }, [recommended, allCandidates, areaBoundaries, selectedCandidateId])

  useEffect(() => {
    if (!selectedCandidateId || !mapRef.current) return
    const marker = markersByIdRef.current.get(selectedCandidateId)
    if (marker) {
      mapRef.current.panTo(marker.getLatLng(), { animate: true })
      marker.openPopup()
    }
  }, [selectedCandidateId])

  return (
    <div className="map-card-body">
      <div className="map-legend">
        <span className="legend-item">
          <span className="legend-dot legend-dot-high" />
          High Score (75+)
        </span>
        <span className="legend-item">
          <span className="legend-dot legend-dot-medium" />
          Medium Score (45–74.9)
        </span>
        <span className="legend-item">
          <span className="legend-dot legend-dot-low" />
          Lower Score (&lt;45)
        </span>
        <span className="legend-item">
          <span className="legend-dot" style={{ background: '#94a3b8' }} />
          Other Area Candidates
        </span>
        <span className="legend-item">
          <span className="legend-dot legend-dot-selected" />
          Selected Candidate
        </span>
      </div>
      <div ref={containerRef} className="leaflet-container-box" />
    </div>
  )
}

export default LocationMap
