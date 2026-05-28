const TOUR_VERSION = '20260318-layered-tour-v1'
const TOUR_STORAGE_PREFIX = 'projectpilot:onboarding:tours'
const TOUR_AUTO_START_KEY = 'projectpilot:onboarding:auto-start'
const TOUR_FLOW_CONTEXT_KEY = 'projectpilot:onboarding:main-tour:flow-context'
const DEFAULT_TOUR_ID = 'main-flow'

const getStorageKey = (userId, tourId = DEFAULT_TOUR_ID) =>
  `${TOUR_STORAGE_PREFIX}:${TOUR_VERSION}:user:${userId}:tour:${tourId}`

export const readOnboardingStatus = (userId, tourId = DEFAULT_TOUR_ID) => {
  if (!userId) return null

  try {
    const raw = localStorage.getItem(getStorageKey(userId, tourId))
    return raw ? JSON.parse(raw) : null
  } catch (_error) {
    return null
  }
}

export const writeOnboardingStatus = (userId, status, tourId = DEFAULT_TOUR_ID) => {
  if (!userId || !status || !tourId) return

  localStorage.setItem(
    getStorageKey(userId, tourId),
    JSON.stringify({
      status,
      tourId,
      version: TOUR_VERSION,
      updatedAt: new Date().toISOString(),
    })
  )
}

export const isOnboardingCompleted = (userId, tourId = DEFAULT_TOUR_ID) =>
  readOnboardingStatus(userId, tourId)?.status === 'completed'

export const armOnboardingAutoStart = () => {
  sessionStorage.setItem(TOUR_AUTO_START_KEY, '1')
}

export const clearOnboardingAutoStartFlag = () => {
  sessionStorage.removeItem(TOUR_AUTO_START_KEY)
}

export const readOnboardingFlowContext = () => {
  try {
    const raw = sessionStorage.getItem(TOUR_FLOW_CONTEXT_KEY)
    return raw ? JSON.parse(raw) : {}
  } catch (_error) {
    return {}
  }
}

export const writeOnboardingFlowContext = nextContext => {
  if (!nextContext || typeof nextContext !== 'object') return

  const currentContext = readOnboardingFlowContext()
  sessionStorage.setItem(
    TOUR_FLOW_CONTEXT_KEY,
    JSON.stringify({
      ...currentContext,
      ...nextContext,
    })
  )
}

export const clearOnboardingFlowContext = () => {
  sessionStorage.removeItem(TOUR_FLOW_CONTEXT_KEY)
}

export const shouldAutoStartOnboarding = userId => {
  if (!userId) return false
  if (sessionStorage.getItem(TOUR_AUTO_START_KEY) !== '1') return false
  return !readOnboardingStatus(userId, DEFAULT_TOUR_ID)
}
