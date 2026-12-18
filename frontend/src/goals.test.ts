import { describe, expect, it } from 'vitest'
import { addGoal, goalsError, MAX_GOALS, removeGoal, stampLabel, tallyText } from './goals'

describe('addGoal', () => {
    it('adds the trimmed goal at the end', () => {
        expect(addGoal(['Run'], '  Learn Spanish ')).toEqual(['Run', 'Learn Spanish'])
    })

    it('ignores a blank goal', () => {
        expect(addGoal(['Run'], '   ')).toEqual(['Run'])
    })

    it('stops at the limit', () => {
        const full = Array.from({ length: MAX_GOALS }, (_, index) => `Goal ${index}`)
        expect(addGoal(full, 'One more')).toEqual(full)
    })
})

describe('removeGoal', () => {
    it('removes only the goal at the index', () => {
        expect(removeGoal(['A', 'B', 'C'], 1)).toEqual(['A', 'C'])
    })
})

describe('tallyText', () => {
    it('counts only goals marked as reached', () => {
        expect(
            tallyText([
                { position: 1, text: 'A', reached: true },
                { position: 2, text: 'B', reached: false },
                { position: 3, text: 'C' },
            ]),
        ).toBe('1 of 3 reached')
    })
})

describe('stampLabel', () => {
    it('keeps an unmarked goal apart from one that was not reached', () => {
        expect(stampLabel(true)).toBe('Reached')
        expect(stampLabel(false)).toBe('Not yet')
        expect(stampLabel(undefined)).toBe('Not marked')
    })
})

describe('goalsError', () => {
    it('finds the error of the list or of a single goal', () => {
        expect(goalsError({ goals: 'Too many' })).toBe('Too many')
        expect(goalsError({ 'goals[2]': 'A goal cannot be empty.' })).toBe('A goal cannot be empty.')
        expect(goalsError({ text: 'Please write a message.' })).toBeUndefined()
    })
})
