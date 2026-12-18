// An invite link looks like https://…/?invite=CODE. The code is kept in sessionStorage, so that it
// survives the round trip to the GitHub login in the same tab.
const STORAGE_KEY = 'bottlepost.pendingInvite'

export function inviteUrl(code: string): string {
    return `${window.location.origin}/?invite=${encodeURIComponent(code)}`
}

export function rememberInviteFromUrl(): void {
    const code = new URLSearchParams(window.location.search).get('invite')
    if (!code) {
        return
    }
    try {
        sessionStorage.setItem(STORAGE_KEY, code)
    } catch {
        // Storage can be blocked; then the person simply opens the link again after logging in.
    }
    window.history.replaceState(null, '', window.location.pathname)
}

export function takePendingInvite(): string | null {
    try {
        const code = sessionStorage.getItem(STORAGE_KEY)
        sessionStorage.removeItem(STORAGE_KEY)
        return code
    } catch {
        return null
    }
}

export function hasPendingInvite(): boolean {
    try {
        return sessionStorage.getItem(STORAGE_KEY) !== null
    } catch {
        return false
    }
}
