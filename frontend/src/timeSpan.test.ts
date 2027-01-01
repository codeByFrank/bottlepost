import { describe, expect, it } from 'vitest'
import { timeSpan } from './timeSpan'

describe('timeSpan', () => {
    // Local times without a time zone, so that the tests mean the same on every computer.
    it.each([
        ['leaves out months', '2027-01-07T12:00', '2030-01-09T12:00', '3 years and 2 days'],
        ['leaves out months and days', '2027-01-07T12:00', '2028-01-07T12:00', '1 year'],
        ['names all three', '2027-01-07T12:00', '2029-04-08T12:00', '2 years, 3 months and 1 day'],
        ['counts only whole days', '2027-01-07T12:00', '2027-01-09T00:00', '1 day'],
        ['has words for less than a day', '2027-01-07T12:00', '2027-01-08T00:00', 'less than a day'],
        ['counts 29 February in a leap year', '2028-02-28T00:00', '2028-03-01T00:00', '2 days'],
        ['knows a year without 29 February', '2027-02-28T00:00', '2027-03-01T00:00', '1 day'],
        ['ends a year after 29 February on the 28th', '2028-02-29T00:00', '2029-02-28T00:00', '1 year'],
        ['goes from one leap day to the next', '2028-02-29T00:00', '2032-02-29T00:00', '4 years'],
        ['ends a month after 31 January on the 28th', '2027-01-31T00:00', '2027-02-28T00:00', '1 month'],
        ['continues from there', '2027-01-31T00:00', '2027-03-01T00:00', '1 month and 1 day'],
        ['goes over the end of a year', '2026-12-30T00:00', '2027-01-02T00:00', '3 days'],
        ['needs the full last day for a month', '2026-12-15T12:00', '2027-01-15T00:00', '30 days'],
        ['ignores that the clocks go forward', '2027-03-27T12:00', '2027-03-29T12:00', '2 days'],
        ['ignores that the clocks go back', '2027-10-30T12:00', '2027-11-01T12:00', '2 days'],
    ])('%s', (_, from, to, expected) => {
        expect(timeSpan(new Date(from).toISOString(), new Date(to).toISOString())).toBe(expected)
    })
})
