import { describe, expect, it } from 'vitest'
import { timeSpan } from './timeSpan'

// Local times without a time zone, so that the tests mean the same on every computer.
function span(from: string, to: string): string {
    return timeSpan(new Date(from).toISOString(), new Date(to).toISOString())
}

describe('timeSpan', () => {
    it('leaves out what is zero', () => {
        expect(span('2027-01-07T12:00:00', '2030-01-09T12:00:00')).toBe('3 years and 2 days')
        expect(span('2027-01-07T12:00:00', '2028-01-07T12:00:00')).toBe('1 year')
        expect(span('2027-01-07T12:00:00', '2027-01-08T12:00:00')).toBe('1 day')
    })

    it('names years, months and days', () => {
        expect(span('2027-01-07T12:00:00', '2029-04-08T12:00:00')).toBe('2 years, 3 months and 1 day')
    })

    it('counts only whole days', () => {
        expect(span('2027-01-07T12:00:00', '2027-01-09T00:00:00')).toBe('1 day')
        expect(span('2027-01-07T12:00:00', '2027-01-08T00:00:00')).toBe('less than a day')
    })

    it('counts 29 February only in a leap year', () => {
        expect(span('2028-02-28T00:00:00', '2028-03-01T00:00:00')).toBe('2 days')
        expect(span('2027-02-28T00:00:00', '2027-03-01T00:00:00')).toBe('1 day')
    })

    it('counts a year from 29 February to the end of February', () => {
        expect(span('2028-02-29T00:00:00', '2029-02-28T00:00:00')).toBe('1 year')
        expect(span('2028-02-29T00:00:00', '2032-02-29T00:00:00')).toBe('4 years')
    })

    it('counts a month from 31 January to the end of February', () => {
        expect(span('2027-01-31T00:00:00', '2027-02-28T00:00:00')).toBe('1 month')
        expect(span('2027-01-31T00:00:00', '2027-03-01T00:00:00')).toBe('1 month and 1 day')
    })

    it('goes over the end of a year', () => {
        expect(span('2026-12-30T00:00:00', '2027-01-02T00:00:00')).toBe('3 days')
        expect(span('2026-12-15T12:00:00', '2027-01-15T00:00:00')).toBe('30 days')
    })

    it('is not confused by the days on which the clocks change', () => {
        expect(span('2027-03-27T12:00:00', '2027-03-29T12:00:00')).toBe('2 days')
        expect(span('2027-10-30T12:00:00', '2027-11-01T12:00:00')).toBe('2 days')
    })
})
