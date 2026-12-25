import { apiRequest } from './api'

/**
 * Submit entrepreneur business requirements for integrated analysis.
 * Endpoint: POST /api/business/analyze
 */
export async function analyzeBusinessRequirements(payload, { signal } = {}) {
  return apiRequest('/api/business/analyze', {
    method: 'POST',
    body: payload,
    signal,
    timeoutMs: 25000,
  })
}
