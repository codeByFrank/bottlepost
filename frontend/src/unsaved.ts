import { EMPTY_LINK, type MemoryLinkDraft } from './memoryLink'

/** What the user has typed for one entry. Kept only in the open page, never in the browser's storage. */
export type EntryDraft = { text: string; goals: string[]; newGoal: string; link: MemoryLinkDraft | null }

/** An entry with changes the server does not have; the text only if the text itself has changed. */
export type UnsavedEntry = { changedText: string | null }

/** True if the two would be stored as the same entry. Opening the empty link fields is not a change. */
export function sameEntry(a: EntryDraft, b: EntryDraft): boolean {
    const linkA = a.link ?? EMPTY_LINK
    const linkB = b.link ?? EMPTY_LINK
    return (
        a.text === b.text &&
        a.newGoal.trim() === b.newGoal.trim() &&
        a.goals.length === b.goals.length &&
        a.goals.every((goal, index) => goal === b.goals[index]) &&
        linkA.url === linkB.url &&
        linkA.label === linkB.label &&
        linkA.note === linkB.note
    )
}

/** True if nothing would be lost: no goals, and only spaces or nothing in every field. */
export function isEmptyEntry({ text, goals, newGoal, link }: EntryDraft): boolean {
    const typed = [text, newGoal, link?.url, link?.label, link?.note]
    return goals.length === 0 && typed.every((value) => !value?.trim())
}
