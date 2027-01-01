import { describe, expect, it } from 'vitest'
import { EMPTY_LINK } from './memoryLink'
import { isEmptyEntry, sameEntry, type EntryDraft } from './unsaved'

const saved: EntryDraft = { text: 'Dear us', goals: ['Run', 'Read'], newGoal: '', link: null }

describe('sameEntry', () => {
    it('is true for the same content', () => {
        expect(sameEntry(saved, { ...saved, goals: [...saved.goals] })).toBe(true)
    })

    it('notices a changed text, even if only a space was added', () => {
        expect(sameEntry(saved, { ...saved, text: 'Dear us ' })).toBe(false)
    })

    it('notices an added, a removed and a replaced goal', () => {
        expect(sameEntry(saved, { ...saved, goals: ['Run', 'Read', 'Rest'] })).toBe(false)
        expect(sameEntry(saved, { ...saved, goals: ['Run'] })).toBe(false)
        expect(sameEntry(saved, { ...saved, goals: ['Run', 'Rest'] })).toBe(false)
    })

    it('notices a goal that is typed but not added yet', () => {
        expect(sameEntry(saved, { ...saved, newGoal: 'Rest' })).toBe(false)
        expect(sameEntry(saved, { ...saved, newGoal: '  ' })).toBe(true)
    })

    it('does not count opening the empty link fields as a change', () => {
        expect(sameEntry(saved, { ...saved, link: EMPTY_LINK })).toBe(true)
    })

    it.each(['url', 'label', 'note'] as const)('notices a changed link %s', (field) => {
        expect(sameEntry(saved, { ...saved, link: { ...EMPTY_LINK, [field]: 'x' } })).toBe(false)
    })
})

describe('isEmptyEntry', () => {
    const empty: EntryDraft = { text: '', goals: [], newGoal: '', link: null }

    it('is true if nothing or only spaces were typed', () => {
        expect(isEmptyEntry(empty)).toBe(true)
        expect(isEmptyEntry({ ...empty, text: ' \n ', newGoal: ' ', link: EMPTY_LINK })).toBe(true)
    })

    it('is false as soon as something would be lost', () => {
        expect(isEmptyEntry({ ...empty, text: 'D' })).toBe(false)
        expect(isEmptyEntry({ ...empty, goals: ['Run'] })).toBe(false)
        expect(isEmptyEntry({ ...empty, newGoal: 'R' })).toBe(false)
        expect(isEmptyEntry({ ...empty, link: { ...EMPTY_LINK, note: 'n' } })).toBe(false)
    })
})
