import { apiRequest } from './api'

export const SUPPORTED_AREAS = ['Kommadi', 'Madhurawada']

/**
 * Fetch ranked location recommendations for an area.
 * Endpoint: GET /api/locations/recommend?area={area}&limit={limit}
 */
export async function recommendLocations({ area, limit = 10, signal }) {
  return apiRequest('/api/locations/recommend', {
    params: { area, limit },
    signal,
  })
}

/**
 * Fetch all candidate locations and area boundaries for map rendering.
 * Endpoint: GET /api/locations/map?area={area}
 */
export async function getLocationMapData({ area, signal } = {}) {
  return apiRequest('/api/locations/map', {
    params: { area },
    signal,
  })
}

/**
 * Lightweight backend connectivity check against a read-only endpoint.
 */
export async function checkBackendConnection({ signal } = {}) {
  return apiRequest('/api/locations/recommend', {
    params: { area: 'Kommadi', limit: 1 },
    signal,
    timeoutMs: 6000,
  })
}
