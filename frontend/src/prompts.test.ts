import { describe, expect, it } from 'vitest'
import { firstPromptIndex, nextPromptIndex, PROMPTS } from './prompts'

describe('PROMPTS', () => {
    it('has at least ten different prompts', () => {
        expect(PROMPTS.length).toBeGreaterThanOrEqual(10)
        expect(new Set(PROMPTS).size).toBe(PROMPTS.length)
    })
})

describe('firstPromptIndex', () => {
    it('covers the whole list', () => {
        expect(firstPromptIndex(0, 12)).toBe(0)
        expect(firstPromptIndex(0.5, 12)).toBe(6)
        expect(firstPromptIndex(0.999999, 12)).toBe(11)
    })
})

describe('nextPromptIndex', () => {
    it('never picks the prompt that is shown right now', () => {
        for (let current = 0; current < 12; current++) {
            for (const random of [0, 0.1, 0.5, 0.9, 0.999999]) {
                const next = nextPromptIndex(current, random, 12)
                expect(next).not.toBe(current)
                expect(next).toBeGreaterThanOrEqual(0)
                expect(next).toBeLessThan(12)
            }
        }
    })

    it('can reach every other prompt', () => {
        const reached = new Set<number>()
        for (let i = 0; i < 11; i++) {
            reached.add(nextPromptIndex(3, i / 11, 12))
        }
        expect(reached.size).toBe(11)
        expect(reached.has(3)).toBe(false)
    })

    it('stays on the only prompt when there is just one', () => {
        expect(nextPromptIndex(0, 0.7, 1)).toBe(0)
    })
})
