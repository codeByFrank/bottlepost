// An invite link looks like https://…/?invite=CODE. The code is kept in sessionStorage, so that it
// survives the round trip to the GitHub login in the same tab.
const STORAGE_KEY = 'bottlepost.pendingInvite'

// The server creates codes as 32 lowercase hex characters. Anything else in the URL or in storage
// is ignored, so that only a well-formed code is ever stored or sent to the server.
const CODE_PATTERN = /^[0-9a-f]{32}$/

export function isInviteCode(value: string | null): value is string {
    return value !== null && CODE_PATTERN.test(value)
}

export function inviteUrl(code: string): string {
    return `${window.location.origin}/?invite=${encodeURIComponent(code)}`
}

export function rememberInviteFromUrl(): void {
    const code = new URLSearchParams(window.location.search).get('invite')
    if (code === null) {
        return
    }
    try {
        if (isInviteCode(code)) {
            sessionStorage.setItem(STORAGE_KEY, code)
        }
    } catch {
        // Storage can be blocked; then the person simply opens the link again after logging in.
    }
    window.history.replaceState(null, '', window.location.pathname)
}

export function takePendingInvite(): string | null {
    try {
        const code = sessionStorage.getItem(STORAGE_KEY)
        sessionStorage.removeItem(STORAGE_KEY)
        return isInviteCode(code) ? code : null
    } catch {
        return null
    }
}

export function hasPendingInvite(): boolean {
    try {
        return isInviteCode(sessionStorage.getItem(STORAGE_KEY))
    } catch {
        return false
    }
}
