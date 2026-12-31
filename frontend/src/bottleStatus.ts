import type { Bottle } from './api/bottles'
import type { BottleLook } from './components/Bottle'
import { formatDate, formatDateTime } from './format'
import { withRound } from './rounds'

export type BottleStatus = { look: BottleLook; tag: string; line: string }

/** The short text about a bottle's state that the list and the sea view both show. */
export function bottleStatus(bottle: Bottle): BottleStatus {
    switch (bottle.state) {
        case 'WRITING':
            return { look: 'notes', tag: withRound(bottle.round, 'Open for writing'), line: `until ${formatDateTime(bottle.writingEndsAt)}` }
        case 'SEALED':
            return { look: 'sealed', tag: withRound(bottle.round, 'Sealed'), line: `opens on ${formatDate(bottle.opensAt)}` }
        case 'OPENED':
            return { look: 'glowing', tag: withRound(bottle.round, 'Opened'), line: `opened on ${formatDate(bottle.opensAt)}` }
    }
}
