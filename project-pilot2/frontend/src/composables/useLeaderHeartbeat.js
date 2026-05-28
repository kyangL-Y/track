/**
 * Leader-elected cross-tab heartbeat.
 *
 * Only one tab (the "leader") fires the callback periodically.
 * Leadership is negotiated via localStorage lease + BroadcastChannel.
 *
 * Usage:
 *   const hb = useLeaderHeartbeat(token, async () => { ... })
 *   hb.start()   // after login / token verification
 *   hb.stop()    // on logout
 */

const HEARTBEAT_INTERVAL_MS = 10 * 60 * 1000 // 10 min
const HEARTBEAT_ERROR_COOLDOWN_MS = 30 * 60 * 1000 // 30 min between error toasts
const HEARTBEAT_LEASE_TTL_MS = HEARTBEAT_INTERVAL_MS + 2 * 60 * 1000 // 12 min
const HEARTBEAT_LEADER_CHECK_MS = 60 * 1000 // 1 min
const HEARTBEAT_LEASE_KEY = 'project_pilot_heartbeat_leader'
const HEARTBEAT_MESSAGE_KEY = 'project_pilot_heartbeat_message'

function makeTabId() {
  if (typeof globalThis !== 'undefined' && globalThis.crypto?.randomUUID) {
    return globalThis.crypto.randomUUID()
  }
  return `tab_${Math.random().toString(36).slice(2)}_${Date.now()}`
}

export function useLeaderHeartbeat(tokenRef, onHeartbeat) {
  const tabId = makeTabId()

  let heartbeatTimer = null
  let leaderCheckTimer = null
  let heartbeatChannel = null
  let heartbeatActive = false
  let isLeader = false
  let heartbeatInFlight = false
  let lastHeartbeatErrorAt = 0

  // --- Lease management ---
  function readLease() {
    const raw = localStorage.getItem(HEARTBEAT_LEASE_KEY)
    if (!raw) return null
    try {
      const parsed = JSON.parse(raw)
      return parsed && typeof parsed === 'object' ? parsed : null
    } catch {
      return null
    }
  }

  function isLeaseOwner(lease) {
    return lease?.ownerId === tabId && lease.expiresAt > Date.now()
  }

  function writeLease(lease) {
    localStorage.setItem(HEARTBEAT_LEASE_KEY, JSON.stringify(lease))
  }

  function acquireLease() {
    const now = Date.now()
    const lease = readLease()
    if (!lease || lease.expiresAt <= now || lease.ownerId === tabId) {
      writeLease({ ownerId: tabId, expiresAt: now + HEARTBEAT_LEASE_TTL_MS })
      return readLease()?.ownerId === tabId
    }
    return false
  }

  function renewLease() {
    if (!isLeader) return
    writeLease({ ownerId: tabId, expiresAt: Date.now() + HEARTBEAT_LEASE_TTL_MS })
    broadcastLeader('leader-ping')
  }

  function releaseLease() {
    const lease = readLease()
    if (lease?.ownerId === tabId) localStorage.removeItem(HEARTBEAT_LEASE_KEY)
    broadcastLeader('leader-release')
  }

  // --- Cross-tab communication ---
  function broadcastLeader(type) {
    const payload = { type, ownerId: tabId, ts: Date.now() }
    if (heartbeatChannel) {
      heartbeatChannel.postMessage(payload)
      return
    }
    try {
      localStorage.setItem(
        HEARTBEAT_MESSAGE_KEY,
        JSON.stringify({
          ...payload,
          nonce: `${tabId}-${Date.now()}-${Math.random().toString(36).slice(2)}`,
        })
      )
    } catch {
      /* ignore */
    }
  }

  function handleChannelMessage(event) {
    const data = event?.data
    if (!data || data.ownerId === tabId) return
    if (data.type === 'leader-announce' || data.type === 'leader-ping') {
      const lease = readLease()
      if (!isLeader && lease?.ownerId === tabId) {
        becomeLeader()
        return
      }
      if (isLeader) {
        if (!isLeaseOwner(lease)) {
          stepDownLeader()
          return
        }
        broadcastLeader('leader-announce')
      }
      return
    }
    if (data.type === 'leader-release' && !isLeader) {
      tryAcquireLeadership()
    }
  }

  function handleStorageEvent(event) {
    if (event.key === HEARTBEAT_MESSAGE_KEY) {
      if (!event.newValue) return
      try {
        handleChannelMessage({ data: JSON.parse(event.newValue) })
      } catch {
        /* ignore */
      }
      return
    }
    if (event.key !== HEARTBEAT_LEASE_KEY) return
    const lease = readLease()
    if (!lease) {
      if (!isLeader) tryAcquireLeadership()
      return
    }
    if (lease.ownerId !== tabId && isLeader) stepDownLeader()
  }

  function initChannel() {
    if (heartbeatChannel || typeof BroadcastChannel === 'undefined') return
    try {
      heartbeatChannel = new BroadcastChannel('project-pilot-heartbeat')
      heartbeatChannel.onmessage = handleChannelMessage
    } catch {
      heartbeatChannel = null
    }
  }

  function closeChannel() {
    if (heartbeatChannel) {
      heartbeatChannel.close()
      heartbeatChannel = null
    }
  }

  // --- Leadership ---
  function becomeLeader() {
    if (isLeader) return
    isLeader = true
    renewLease()
    broadcastLeader('leader-announce')
  }

  function stepDownLeader() {
    if (!isLeader) return
    isLeader = false
  }

  function tryAcquireLeadership() {
    if (isLeader || !tokenRef.value) return
    if (acquireLease()) becomeLeader()
  }

  function startLeaderCheck() {
    if (leaderCheckTimer) return
    leaderCheckTimer = setInterval(() => {
      if (!tokenRef.value) {
        stop()
        return
      }
      const lease = readLease()
      if (isLeader) {
        if (!isLeaseOwner(lease)) {
          stepDownLeader()
          return
        }
        renewLease()
      } else if (!lease || lease.expiresAt <= Date.now()) {
        tryAcquireLeadership()
      }
    }, HEARTBEAT_LEADER_CHECK_MS)
    if (typeof leaderCheckTimer?.unref === 'function') leaderCheckTimer.unref()
  }

  // --- Heartbeat core ---
  function notifyHeartbeatError() {
    const now = Date.now()
    if (now - lastHeartbeatErrorAt < HEARTBEAT_ERROR_COOLDOWN_MS) return
    lastHeartbeatErrorAt = now
    if (typeof window !== 'undefined') {
      window.$toast?.warning?.('提示', '连接异常，正在尝试保持会话')
    }
  }

  async function doHeartbeat() {
    if (!tokenRef.value) {
      stop()
      return false
    }
    if (heartbeatInFlight) return false
    heartbeatInFlight = true
    try {
      if (!isLeader) return false
      const lease = readLease()
      if (!isLeaseOwner(lease)) {
        stepDownLeader()
        return false
      }
      await onHeartbeat()
      return true
    } catch {
      notifyHeartbeatError()
      return false
    } finally {
      heartbeatInFlight = false
    }
  }

  // --- Public API ---
  function start() {
    if (!tokenRef.value || heartbeatActive) return
    heartbeatActive = true
    initChannel()
    window?.addEventListener?.('storage', handleStorageEvent)
    window?.addEventListener?.('beforeunload', releaseLease)
    tryAcquireLeadership()
    startLeaderCheck()
    heartbeatTimer = setInterval(() => {
      void doHeartbeat()
    }, HEARTBEAT_INTERVAL_MS)
    if (typeof heartbeatTimer?.unref === 'function') heartbeatTimer.unref()
  }

  function stop() {
    heartbeatActive = false
    if (heartbeatTimer) {
      clearInterval(heartbeatTimer)
      heartbeatTimer = null
    }
    if (leaderCheckTimer) {
      clearInterval(leaderCheckTimer)
      leaderCheckTimer = null
    }
    if (isLeader) releaseLease()
    stepDownLeader()
    window?.removeEventListener?.('storage', handleStorageEvent)
    window?.removeEventListener?.('beforeunload', releaseLease)
    closeChannel()
    heartbeatInFlight = false
    lastHeartbeatErrorAt = 0
  }

  return { start, stop }
}
