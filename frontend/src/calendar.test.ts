import { describe, expect, it } from 'vitest'
import { calendarFile, calendarFileName, type CalendarBottle } from './calendar'

const ID = '11111111-1111-4111-8111-111111111111'
const ORIGIN = 'https://bottlepost.example.com'
const NOW = new Date('2027-01-01T12:34:56.789Z')

function bottle(changes: Partial<CalendarBottle> = {}): CalendarBottle {
    return { id: ID, title: 'Us four', round: 1, opensAt: new Date('2028-02-29T00:00:00').toISOString(), ...changes }
}

function rawLines(file: string): string[] {
    return file.split('\r\n')
}

/** The lines as a calendar reads them: a line that starts with a space continues the one before. */
function readLines(file: string): string[] {
    return file.replaceAll('\r\n ', '').split('\r\n')
}

describe('calendarFile', () => {
    it('is one entry for the whole opening day, also on 29 February', () => {
        const lines = readLines(calendarFile(bottle(), ORIGIN, NOW))
        expect(lines[0]).toBe('BEGIN:VCALENDAR')
        expect(lines.slice(-2)).toEqual(['END:VCALENDAR', ''])
        expect(lines.filter((line) => line === 'BEGIN:VEVENT')).toHaveLength(1)
        expect(lines).toContain('DTSTART;VALUE=DATE:20280229')
        expect(lines).toContain('DTSTAMP:20270101T123456Z')
        expect(lines).toContain('SUMMARY:Bottlepost: “Us four” opens')
        expect(lines).toContain(`URL:${ORIGIN}/?bottle=${ID}`)
    })

    it('keeps its id for the same round and gets a new one for the next', () => {
        const uid = (round: number) =>
            readLines(calendarFile(bottle({ round }), ORIGIN)).find((line) => line.startsWith('UID:'))
        expect(uid(1)).toBe(uid(1))
        expect(uid(2)).not.toBe(uid(1))
    })

    it('has nothing from the entries, even if it gets a whole bottle', () => {
        const whole = {
            ...bottle(),
            text: 'my secret',
            goals: [{ position: 1, text: 'secret goal' }],
            link: { url: 'https://example.com/secret' },
        }
        expect(calendarFile(whole, ORIGIN)).not.toContain('secret')
    })

    it('escapes special characters in the title', () => {
        const lines = readLines(calendarFile(bottle({ title: 'A, B; C\\D: "E"' }), ORIGIN))
        expect(lines).toContain('SUMMARY:Bottlepost: “A\\, B\\; C\\\\D: "E"” opens')
    })

    it.each(['\n', '\r\n', '\r'])('never lets a title add its own line (%j)', (lineBreak) => {
        const lines = readLines(calendarFile(bottle({ title: `A${lineBreak}URL:https://evil.example.com` }), ORIGIN))
        expect(lines.filter((line) => line.startsWith('URL:'))).toEqual([`URL:${ORIGIN}/?bottle=${ID}`])
        expect(lines.join('')).not.toMatch(/[\r\n]/)
    })

    it('breaks long lines at 75 bytes without losing or breaking a character', () => {
        const title = 'Überraschung für Jürgen 🍾🌊 '.repeat(4).trim()
        const file = calendarFile(bottle({ title }), ORIGIN)
        const encoder = new TextEncoder()
        for (const line of rawLines(file)) {
            expect(encoder.encode(line).length).toBeLessThanOrEqual(75)
        }
        expect(readLines(file)).toContain(`SUMMARY:Bottlepost: “${title}” opens`)
    })
})

describe('calendarFileName', () => {
    it('has the opening day', () => {
        expect(calendarFileName(bottle().opensAt)).toBe('bottlepost-2028-02-29.ics')
    })
})
