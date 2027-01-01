import type { MemoryLink } from './api/bottles'

/** The server accepts at most this many characters. */
export const LINK_LABEL_MAX_LENGTH = 80
export const LINK_NOTE_MAX_LENGTH = 240

/** What the user is typing; all three fields exist, empty ones are empty strings. */
export type MemoryLinkDraft = { url: string; label: string; note: string }

export const EMPTY_LINK: MemoryLinkDraft = { url: '', label: '', note: '' }

export function toDraft(link: MemoryLink | undefined): MemoryLinkDraft | null {
    return link ? { url: link.url, label: link.label ?? '', note: link.note ?? '' } : null
}

// Compared as whole names, so that "notyoutube.com" or "youtube.com.example.com" never count as YouTube.
const YOUTUBE_HOSTS = new Set([
    'youtube.com',
    'www.youtube.com',
    'm.youtube.com',
    'music.youtube.com',
    'youtu.be',
    'www.youtube-nocookie.com',
])

export type LinkTarget = { href: string; host: string; action: string }

/**
 * Where a memory link leads and what its button says. Null if it is not an https link: the server
 * only stores https links, but the page checks again before it puts a stored text into a link.
 */
export function linkTarget(url: string): LinkTarget | null {
    if (!URL.canParse(url)) {
        return null
    }
    const { protocol, host, hostname, href } = new URL(url)
    if (protocol !== 'https:') {
        return null
    }
    return { href, host, action: YOUTUBE_HOSTS.has(hostname) ? 'Watch on YouTube' : 'Open link' }
}
