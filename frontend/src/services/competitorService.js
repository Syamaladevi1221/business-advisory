import { apiRequest } from './api'

/**
 * Fetch competitor analysis around a geographic coordinate.
 * Endpoint: GET /api/competitors?latitude={lat}&longitude={lon}&radiusMeters={radius}
 */
export async function analyzeCompetitors({ latitude, longitude, radiusMeters, signal }) {
  const response = await apiRequest('/api/competitors', {
    params: {
      latitude,
      longitude,
      radiusMeters,
    },
    signal,
  })
  return response
}
