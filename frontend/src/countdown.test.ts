import { describe, expect, it } from 'vitest'
import { formatRemaining, shoreProgress } from './countdown'

const MINUTE = 60_000
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR

describe('formatRemaining', () => {
    it('says "now" when the time is up', () => {
        expect(formatRemaining(0)).toBe('now')
        expect(formatRemaining(-5 * MINUTE)).toBe('now')
    })

    it('says "less than a minute" for the last seconds', () => {
        expect(formatRemaining(59_999)).toBe('less than a minute')
    })

    it('shows minutes below one hour, singular and plural', () => {
        expect(formatRemaining(MINUTE)).toBe('1 minute')
        expect(formatRemaining(42 * MINUTE + 30_000)).toBe('42 minutes')
    })

    it('shows hours and minutes below one day', () => {
        expect(formatRemaining(2 * HOUR + 5 * MINUTE)).toBe('2 hours, 5 minutes')
        expect(formatRemaining(HOUR)).toBe('1 hour')
    })

    it('shows days and hours below one week', () => {
        expect(formatRemaining(3 * DAY + 4 * HOUR + 59 * MINUTE)).toBe('3 days, 4 hours')
        expect(formatRemaining(DAY + 30 * MINUTE)).toBe('1 day')
    })

    it('shows only days from one week on', () => {
        expect(formatRemaining(7 * DAY + 23 * HOUR)).toBe('7 days')
        expect(formatRemaining(164 * DAY + 3 * HOUR)).toBe('164 days')
    })
})

describe('shoreProgress', () => {
    const sealedAt = '2027-01-01T00:00:00Z'
    const opensAt = '2027-01-11T00:00:00Z'

    it('is 0 at the moment of sealing and before', () => {
        expect(shoreProgress(sealedAt, opensAt, Date.parse(sealedAt))).toBe(0)
        expect(shoreProgress(sealedAt, opensAt, Date.parse(sealedAt) - DAY)).toBe(0)
    })

    it('grows with the time that has passed, rounded down', () => {
        expect(shoreProgress(sealedAt, opensAt, Date.parse('2027-01-04T19:12:00Z'))).toBe(38)
        expect(shoreProgress(sealedAt, opensAt, Date.parse('2027-01-06T00:00:00Z'))).toBe(50)
    })

    it('is 100 on the opening date and after', () => {
        expect(shoreProgress(sealedAt, opensAt, Date.parse(opensAt))).toBe(100)
        expect(shoreProgress(sealedAt, opensAt, Date.parse(opensAt) + DAY)).toBe(100)
    })

    it('is 100 when the opening date is not after the sealing', () => {
        expect(shoreProgress(opensAt, sealedAt, Date.parse(sealedAt))).toBe(100)
    })
})
