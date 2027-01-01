import { addressOf } from './address'
import { localDay } from './format'

export type CalendarBottle = { id: string; title: string; round: number; opensAt: string }

/** A line of a calendar file may have at most this many bytes; longer ones continue on the next line. */
const MAX_LINE_BYTES = 75

/**
 * Backslash, semicolon, comma and line breaks have a meaning in a calendar file. Without this, the title
 * of a bottle, which another member has written, could add its own lines to the file.
 */
function escapeText(text: string): string {
    return text.replace(/[\\;,]/g, (character) => `\\${character}`).replace(/\r\n|\r|\n/g, '\\n')
}

/** Breaks a long line; every further line starts with a space. Counts bytes, because "ü" and emojis have several. */
function fold(line: string): string {
    const encoder = new TextEncoder()
    let folded = ''
    let bytes = 0
    for (const character of line) {
        const size = encoder.encode(character).length
        if (bytes + size > MAX_LINE_BYTES) {
            folded += '\r\n '
            bytes = 1
        }
        folded += character
        bytes += size
    }
    return folded
}

/**
 * The opening date of a bottle as a calendar file (iCalendar, RFC 5545): an entry for the whole day in the
 * browser's time zone. It has the title, the date and the address of the bottle, and nothing from the entries.
 */
export function calendarFile(bottle: CalendarBottle, origin: string, now: Date = new Date()): string {
    const address = `${origin}${addressOf(bottle.id)}`
    const stamp = `${now.toISOString().slice(0, 19).replace(/[-:]/g, '')}Z`
    const lines = [
        'BEGIN:VCALENDAR',
        'VERSION:2.0',
        'PRODID:-//Bottlepost//Opening date//EN',
        'BEGIN:VEVENT',
        // The same for every download of this round, so that a calendar can update the entry instead of adding a second one.
        `UID:${bottle.id}-${bottle.round}@bottlepost`,
        `DTSTAMP:${stamp}`,
        `DTSTART;VALUE=DATE:${localDay(new Date(bottle.opensAt)).replaceAll('-', '')}`,
        `SUMMARY:${escapeText(`Bottlepost: “${bottle.title}” opens`)}`,
        `DESCRIPTION:${escapeText(`The bottle washes ashore today. Read it together: ${address}`)}`,
        `URL:${address}`,
        // The day is marked, but does not count as busy.
        'TRANSP:TRANSPARENT',
        'END:VEVENT',
        'END:VCALENDAR',
    ]
    return lines.map((line) => `${fold(line)}\r\n`).join('')
}

/** Without the title, so that no character in it can be a problem for a file name. */
export function calendarFileName(opensAt: string): string {
    return `bottlepost-${localDay(new Date(opensAt))}.ics`
}
