import type { Bottle } from './api/bottles'
import type { BottleLook } from './components/Bottle'
import { formatDate, formatDateTime } from './format'

export type BottleStatus = { look: BottleLook; tag: string; line: string }

/** The short text about a bottle's state that the list and the sea view both show. */
export function bottleStatus(bottle: Bottle): BottleStatus {
    switch (bottle.state) {
        case 'WRITING':
            return { look: 'notes', tag: 'Open for writing', line: `until ${formatDateTime(bottle.writingEndsAt)}` }
        case 'SEALED':
            return { look: 'sealed', tag: 'Sealed', line: `opens on ${formatDate(bottle.opensAt)}` }
        case 'OPENED':
            return { look: 'glowing', tag: 'Opened', line: `opened on ${formatDate(bottle.opensAt)}` }
    }
}
