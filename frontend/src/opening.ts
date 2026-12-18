// The opening moment in four phases, as in the design prototype:
// wait (the bottle shakes) → pop (the cork jumps out) → fly (the notes fly out) → read (the notes unroll one by one).
export type OpeningPhase = 'wait' | 'pop' | 'fly' | 'read'

export const SHAKE_MS = 900
export const POP_MS = 1000
export const FLY_MS = 1300
export const FLY_STAGGER_MS = 150
// At most this many little rolls fly out, so a big group does not turn into a cloud of paper.
export const MAX_FLYING_NOTES = 5

export type OpeningStep = { phase: OpeningPhase; at: number }

// When each phase starts, in milliseconds after the bottle is shown.
export function openingSchedule(noteCount: number): OpeningStep[] {
    const flying = Math.min(noteCount, MAX_FLYING_NOTES)
    const popAt = SHAKE_MS
    const flyAt = popAt + POP_MS
    const readAt = flying === 0 ? flyAt : flyAt + FLY_MS + (flying - 1) * FLY_STAGGER_MS
    return [
        { phase: 'wait', at: 0 },
        { phase: 'pop', at: popAt },
        { phase: 'fly', at: flyAt },
        { phase: 'read', at: readAt },
    ]
}

// Whoever asked their device for less motion gets the entries at once.
export function firstPhase(reducedMotion: boolean): OpeningPhase {
    return reducedMotion ? 'read' : 'wait'
}
