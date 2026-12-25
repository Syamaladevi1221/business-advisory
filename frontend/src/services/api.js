const DEFAULT_BASE_URL = 'http://localhost:8080'

export const API_BASE_URL = (
  import.meta.env.VITE_API_BASE_URL || DEFAULT_BASE_URL
).replace(/\/+$/, '')

export class ApiError extends Error {
  constructor(message, { status = 0, code = 'API_ERROR', details = null } = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.details = details
  }
}

export async function apiRequest(
  path,
  { method = 'GET', params = {}, body, signal, timeoutMs = 15000 } = {}
) {
  const url = new URL(`${API_BASE_URL}${path.startsWith('/') ? path : `/${path}`}`)

  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      url.searchParams.set(key, String(value))
    }
  })

  const timeoutController = new AbortController()
  const timeoutId = setTimeout(() => timeoutController.abort(), timeoutMs)

  const combinedSignal = signal
    ? AbortSignal.any([signal, timeoutController.signal])
    : timeoutController.signal

  const headers = {
    Accept: 'application/json',
  }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }

  try {
    const response = await fetch(url.toString(), {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
      signal: combinedSignal,
    })

    let payload = null
    const contentType = response.headers.get('content-type') || ''
    if (contentType.includes('application/json')) {
      payload = await response.json()
    }

    if (!response.ok) {
      const serverMessage =
        payload?.message ||
        `Request failed with status ${response.status}`
      throw new ApiError(serverMessage, {
        status: response.status,
        code: response.status >= 500 ? 'SERVER_ERROR' : 'VALIDATION_ERROR',
        details: payload?.meta || null,
      })
    }

    if (payload && payload.success === false) {
      throw new ApiError(payload.message || 'Backend reported an error.', {
        status: response.status,
        code: 'API_FAILURE',
        details: payload.meta || null,
      })
    }

    return payload
  } catch (error) {
    if (error instanceof ApiError) {
      throw error
    }
    if (error.name === 'AbortError') {
      if (signal?.aborted) {
        throw new ApiError('Request was cancelled.', { code: 'ABORTED' })
      }
      throw new ApiError('Request timed out. Please verify the Spring Boot backend is responding.', {
        code: 'TIMEOUT',
      })
    }
    throw new ApiError(
      `Unable to reach the backend server at ${API_BASE_URL}. Ensure Spring Boot is running on port 8080.`,
      { code: 'NETWORK_ERROR' }
    )
  } finally {
    clearTimeout(timeoutId)
  }
}
