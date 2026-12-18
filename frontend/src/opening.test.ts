import { describe, expect, it } from 'vitest'
import { firstPhase, openingSchedule } from './opening'

describe('openingSchedule', () => {
    it('runs the four phases in order: shake, pop, fly, read', () => {
        const schedule = openingSchedule(2)

        expect(schedule.map((step) => step.phase)).toEqual(['wait', 'pop', 'fly', 'read'])
        expect(schedule.map((step) => step.at)).toEqual([0, 900, 1900, 3350])
    })

    it('lets at most five notes fly, however big the group is', () => {
        expect(openingSchedule(5).at(-1)?.at).toBe(3800)
        expect(openingSchedule(40).at(-1)?.at).toBe(3800)
    })

    it('goes straight from pop to read when nobody wrote anything', () => {
        expect(openingSchedule(0).at(-1)).toEqual({ phase: 'read', at: 1900 })
    })
})

describe('firstPhase', () => {
    it('starts with the shaking bottle', () => {
        expect(firstPhase(false)).toBe('wait')
    })

    it('shows the entries at once with reduced motion', () => {
        expect(firstPhase(true)).toBe('read')
    })
})
