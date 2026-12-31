import { describe, expect, it } from 'vitest'
import type { Round } from './api/bottles'
import {
    firstOpeningDay,
    newestFirst,
    roundLabel,
    sealingMoment,
    startOfDayInBrowserTimeZone,
    withRound,
} from './rounds'

function round(number: number): Round {
    return { number, writingEndsAt: '2024-01-08T00:00:00Z', opensAt: '2025-01-01T00:00:00Z', entries: [] }
}

describe('roundLabel', () => {
    it('has no label for the first round', () => {
        expect(roundLabel(1)).toBeNull()
    })

    it('names the round from the second round on', () => {
        expect(roundLabel(2)).toBe('Round 2')
        expect(roundLabel(11)).toBe('Round 11')
    })
})

describe('withRound', () => {
    it('leaves the text alone in the first round', () => {
        expect(withRound(1, 'Sealed')).toBe('Sealed')
    })

    it('puts the round in front from the second round on', () => {
        expect(withRound(3, 'Sealed')).toBe('Round 3 · Sealed')
    })
})

describe('newestFirst', () => {
    it('sorts the most recent round first and leaves the input alone', () => {
        const rounds = [round(1), round(3), round(2)]

        expect(newestFirst(rounds).map((r) => r.number)).toEqual([3, 2, 1])
        expect(rounds.map((r) => r.number)).toEqual([1, 3, 2])
    })
})

describe('firstOpeningDay', () => {
    it('is the day after the writing period ends', () => {
        expect(firstOpeningDay('ONE_WEEK', new Date(2026, 0, 1, 12))).toBe('2026-01-09')
    })

    it('crosses the end of a month and a year', () => {
        expect(firstOpeningDay('FOUR_WEEKS', new Date(2026, 11, 20, 12))).toBe('2027-01-18')
    })
})

describe('startOfDayInBrowserTimeZone', () => {
    it('is midnight of that day in the local time zone', () => {
        expect(startOfDayInBrowserTimeZone('2030-05-04')).toBe(new Date(2030, 4, 4).toISOString())
    })
})

describe('sealingMoment', () => {
    it('is the same time of day after the writing period', () => {
        expect(sealingMoment('TWO_WEEKS', new Date(2026, 11, 25, 15, 30))).toEqual(new Date(2027, 0, 8, 15, 30))
    })

    it('leaves the given date alone', () => {
        const now = new Date(2026, 0, 1, 9)
        sealingMoment('ONE_DAY', now)
        expect(now).toEqual(new Date(2026, 0, 1, 9))
    })
})
