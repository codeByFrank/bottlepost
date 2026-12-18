import type { Bottle } from './api/bottles'

export type SeaView = 'sea' | 'list'

/** Where each bottle lies in the sea view, from the horizon down to the beach. */
export type SeaLayout = {
    /** Sealed bottles, the farthest first: the later a bottle opens, the farther out it floats. */
    atSea: Bottle[]
    /** Opened bottles, landed on the shore; the most recently opened first. */
    landed: Bottle[]
    /** Bottles in their writing period, on the beach; the one that is sealed first comes first. */
    onBeach: Bottle[]
}

function byTime(key: 'opensAt' | 'writingEndsAt', direction: 1 | -1) {
    return (a: Bottle, b: Bottle) =>
        direction * (Date.parse(a[key]) - Date.parse(b[key])) || a.title.localeCompare(b.title)
}

// Only the order is used, not the time left: the bottles sit in rows, and every row further
// down is closer to the shore. That way 20 bottles never cover each other, on any screen width.
export function seaLayout(bottles: readonly Bottle[]): SeaLayout {
    return {
        atSea: bottles.filter((bottle) => bottle.state === 'SEALED').sort(byTime('opensAt', -1)),
        landed: bottles.filter((bottle) => bottle.state === 'OPENED').sort(byTime('opensAt', -1)),
        onBeach: bottles.filter((bottle) => bottle.state === 'WRITING').sort(byTime('writingEndsAt', 1)),
    }
}

function count(n: number): string {
    return n === 1 ? '1 bottle' : `${n} bottles`
}

/** One sentence that tells screen reader users what the picture shows. */
export function seaSummary(layout: SeaLayout): string {
    const parts = [
        layout.onBeach.length > 0 && `${count(layout.onBeach.length)} on the beach, open for writing`,
        layout.atSea.length > 0 &&
            `${count(layout.atSea.length)} sealed at sea, the closer to the shore the sooner it opens`,
        layout.landed.length > 0 && `${count(layout.landed.length)} opened on the shore`,
    ].filter(Boolean)
    return `${parts.join('; ')}.`
}
