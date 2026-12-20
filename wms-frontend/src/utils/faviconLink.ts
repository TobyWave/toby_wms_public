import { acquireLease, isProtectedUploadPath, peekAuthedObjectUrl } from '@/utils/authedMedia'
import { setBrowserConfig } from '@/utils/browserConfig'

export type FaviconLinkState = {
  isLogin: boolean
  path: string
  title: string
}

type HeldLease = {
  path: string
  release: () => void
}

let heldLease: HeldLease | null = null

export function resetFaviconLinkForTests() {
  heldLease?.release()
  heldLease = null
}

export async function applyFaviconLink(
  ticket: number,
  currentTicket: () => number,
  read: () => FaviconLinkState
): Promise<void> {
  const first = read()
  const path = first.path || ''
  const stale = () => ticket !== currentTicket()

  if (!first.isLogin || !path || !isProtectedUploadPath(path)) {
    if (stale()) return
    heldLease?.release()
    heldLease = null
    const latest = read()
    const publicIcon = latest.path.startsWith('/api/sys/resource/favicon/')
    const plain = (latest.isLogin || publicIcon) && latest.path && !isProtectedUploadPath(latest.path) ? latest.path : undefined
    setBrowserConfig(plain, latest.title)
    return
  }

  if (heldLease?.path === path) {
    const ready = peekAuthedObjectUrl(path)
    if (ready && !stale()) {
      setBrowserConfig(ready, read().title)
      return
    }
  }

  const lease = acquireLease(path)
  try {
    const url = await lease.promise
    if (stale() || !read().isLogin || read().path !== path || !url) {
      lease.release()
      return
    }
    const latest = read()
    setBrowserConfig(url, latest.title)
    const previous = heldLease
    heldLease = { path, release: lease.release }
    if (previous && previous !== heldLease) previous.release()
  } catch {
    lease.release()
    if (stale()) return
    heldLease?.release()
    heldLease = null
    setBrowserConfig(undefined, read().title)
  }
}
