import { useEffect, useRef } from 'react'
import L from 'leaflet'
import './MapStyles.css'

function escapeHtml(str) {
  return String(str ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
}

function CompetitorMap({
  centerLat,
  centerLon,
  radiusMeters = 2000,
  competitors = [],
  selectedCompetitor,
  onMapClick,
}) {
  const containerRef = useRef(null)
  const mapRef = useRef(null)
  const layerGroupRef = useRef(null)
  const markersByKeyRef = useRef(new Map())
  const onMapClickRef = useRef(onMapClick)

  useEffect(() => {
    onMapClickRef.current = onMapClick
  }, [onMapClick])

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return

    const map = L.map(containerRef.current, {
      center: [17.827952, 83.351634],
      zoom: 14,
      zoomControl: true,
    })

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors',
      maxZoom: 19,
    }).addTo(map)

    layerGroupRef.current = L.layerGroup().addTo(map)

    map.on('click', (event) => {
      if (onMapClickRef.current) {
        onMapClickRef.current(
          Number(event.latlng.lat.toFixed(6)),
          Number(event.latlng.lng.toFixed(6))
        )
      }
    })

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
    markersByKeyRef.current.clear()

    if (!Number.isFinite(centerLat) || !Number.isFinite(centerLon)) return

    const queryLatLng = [centerLat, centerLon]

    // Analysis radius ring
    L.circle(queryLatLng, {
      radius: radiusMeters,
      color: '#2563eb',
      weight: 1.5,
      dashArray: '5, 5',
      fillColor: '#2563eb',
      fillOpacity: 0.05,
    }).addTo(group)

    // Selected query point marker
    const queryMarker = L.circleMarker(queryLatLng, {
      radius: 9,
      color: '#ffffff',
      weight: 2.5,
      fillColor: '#e11d48',
      fillOpacity: 1,
    }).addTo(group)

    queryMarker.bindPopup(
      `<div class="map-popup">
        <div class="map-popup-title">Selected Analysis Point</div>
        <div class="map-popup-row"><span class="map-popup-label">Lat:</span><span>${centerLat.toFixed(6)}</span></div>
        <div class="map-popup-row"><span class="map-popup-label">Lon:</span><span>${centerLon.toFixed(6)}</span></div>
        <div class="map-popup-row"><span class="map-popup-label">Radius:</span><span>${radiusMeters} m</span></div>
      </div>`
    )

    const bounds = L.latLngBounds([queryLatLng])

    competitors.forEach((comp, index) => {
      if (!Number.isFinite(comp.latitude) || !Number.isFinite(comp.longitude)) return

      const key = `${comp.name}-${comp.latitude}-${comp.longitude}-${index}`
      const isMatched = Boolean(comp.attributeMatched)
      const isSelected =
        selectedCompetitor &&
        selectedCompetitor.name === comp.name &&
        selectedCompetitor.latitude === comp.latitude &&
        selectedCompetitor.longitude === comp.longitude

      const marker = L.circleMarker([comp.latitude, comp.longitude], {
        radius: isSelected ? 10 : 7,
        color: isSelected ? '#0f172a' : '#ffffff',
        weight: isSelected ? 2.5 : 2,
        fillColor: isMatched ? '#0d9488' : '#2563eb',
        fillOpacity: 0.92,
      }).addTo(group)

      const ratingText = comp.rating != null ? `${comp.rating} / 5` : 'Not available'
      const foodText = comp.foodType || 'Not available'
      const priceText = comp.averagePrice || 'Not available'
      const addressText = comp.address || 'Not available'
      const recordBadge = isMatched ? 'Matched Business Record' : 'Coordinate-Only Record'

      marker.bindPopup(
        `<div class="map-popup">
          <div class="map-popup-title">${escapeHtml(comp.name)}</div>
          <div style="font-size:11px;color:#475569;margin-bottom:6px;">${recordBadge}</div>
          <div class="map-popup-row"><span class="map-popup-label">Distance:</span><span>${comp.distanceMeters} m</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Rating:</span><span>${escapeHtml(ratingText)}</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Food Type:</span><span>${escapeHtml(foodText)}</span></div>
          <div class="map-popup-row"><span class="map-popup-label">Avg Price:</span><span>${escapeHtml(priceText)}</span></div>
          <div style="margin-top:4px;font-size:11.5px;color:#64748b;">${escapeHtml(addressText)}</div>
        </div>`
      )

      markersByKeyRef.current.set(key, marker)
      bounds.extend([comp.latitude, comp.longitude])
    })

    if (competitors.length > 0) {
      map.fitBounds(bounds, { padding: [36, 36], maxZoom: 16 })
    } else {
      map.setView(queryLatLng, 14)
    }
  }, [centerLat, centerLon, radiusMeters, competitors, selectedCompetitor])

  useEffect(() => {
    if (!selectedCompetitor || !mapRef.current) return
    const map = mapRef.current
    map.panTo([selectedCompetitor.latitude, selectedCompetitor.longitude], {
      animate: true,
    })
    for (const marker of markersByKeyRef.current.values()) {
      const latLng = marker.getLatLng()
      if (
        Math.abs(latLng.lat - selectedCompetitor.latitude) < 1e-7 &&
        Math.abs(latLng.lng - selectedCompetitor.longitude) < 1e-7
      ) {
        marker.openPopup()
        break
      }
    }
  }, [selectedCompetitor])

  return (
    <div className="map-card-body">
      <div className="map-legend">
        <span className="legend-item">
          <span className="legend-dot legend-dot-query" />
          Selected Location
        </span>
        <span className="legend-item">
          <span className="legend-dot legend-dot-matched" />
          Matched Business Details
        </span>
        <span className="legend-item">
          <span className="legend-dot legend-dot-unmatched" />
          Coordinate-Only Record
        </span>
        <span style={{ marginLeft: 'auto', fontSize: 11.5, color: 'var(--text-muted)' }}>
          Click anywhere on the map to set coordinates
        </span>
      </div>
      <div ref={containerRef} className="leaflet-container-box" />
    </div>
  )
}

export default CompetitorMap
