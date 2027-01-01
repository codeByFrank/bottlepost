import { describe, expect, it } from 'vitest'
import { linkTarget, toDraft } from './memoryLink'

describe('toDraft', () => {
    it('is null for an entry without a link', () => {
        expect(toDraft(undefined)).toBeNull()
    })

    it('fills missing fields with empty text', () => {
        expect(toDraft({ url: 'https://example.com' })).toEqual({ url: 'https://example.com', label: '', note: '' })
    })

    it('keeps all fields', () => {
        const link = { url: 'https://example.com', label: 'Our blog', note: 'The first post.' }
        expect(toDraft(link)).toEqual(link)
    })
})

describe('linkTarget', () => {
    it.each([
        'https://youtu.be/abc123?t=42',
        'https://www.youtube.com/watch?v=abc123&t=42s',
        'https://m.youtube.com/watch?v=abc123',
        'https://YOUTUBE.com/watch?v=abc123',
    ])('recognises %s as YouTube', (url) => {
        expect(linkTarget(url)?.action).toBe('Watch on YouTube')
    })

    it.each([
        'https://example.com/youtube.com',
        'https://notyoutube.com/watch?v=abc123',
        'https://youtube.com.example.com/watch?v=abc123',
    ])('does not take %s for YouTube', (url) => {
        expect(linkTarget(url)?.action).toBe('Open link')
    })

    it('keeps the time mark and shows the host', () => {
        expect(linkTarget('https://youtu.be/abc123?t=42')).toEqual({
            href: 'https://youtu.be/abc123?t=42',
            host: 'youtu.be',
            action: 'Watch on YouTube',
        })
    })

    it('shows a port as part of the host', () => {
        expect(linkTarget('https://cloud.example.com:8443/s/video')?.host).toBe('cloud.example.com:8443')
    })

    it.each(['http://example.com', 'javascript:alert(1)', 'example.com', ''])('has no target for "%s"', (url) => {
        expect(linkTarget(url)).toBeNull()
    })
})
