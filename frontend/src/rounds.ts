import { WRITING_PERIODS, type Round, type WritingPeriod } from './api/bottles'
import { formatDate } from './format'

/** "Round 2" from the second round on; the first round has no label. */
export function roundLabel(round: number): string | null {
    return round >= 2 ? `Round ${round}` : null
}

/** Puts the round label in front of a text, e.g. "Round 2 · Sealed". */
export function withRound(round: number, text: string): string {
    const label = roundLabel(round)
    return label ? `${label} · ${text}` : text
}

/** Earlier rounds for reading: the most recent one first. */
export function newestFirst(rounds: readonly Round[]): Round[] {
    return [...rounds].sort((a, b) => b.number - a.number)
}

function periodDays(writingPeriod: WritingPeriod): number {
    return WRITING_PERIODS.find((period) => period.value === writingPeriod)?.days ?? 1
}

function addDays(from: Date, days: number): Date {
    const date = new Date(from)
    date.setDate(date.getDate() + days)
    return date
}

/** The first day (yyyy-mm-dd, browser time zone) a bottle with this writing period can open. */
export function firstOpeningDay(writingPeriod: WritingPeriod, today: Date = new Date()): string {
    const date = addDays(today, periodDays(writingPeriod) + 1)
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    return `${date.getFullYear()}-${month}-${day}`
}

/** The moment the writing period ends if the bottle is created right now. */
export function sealingMoment(writingPeriod: WritingPeriod, now: Date = new Date()): Date {
    return addDays(now, periodDays(writingPeriod))
}

/** The browser's time zone, e.g. "Europe/Berlin", so that the user knows which clock the dates mean. */
export function browserTimeZone(): string {
    return Intl.DateTimeFormat().resolvedOptions().timeZone
}

/** The day the writing period ends, as shown to the user. */
export function sealingDay(writingPeriod: WritingPeriod, today: Date = new Date()): string {
    return formatDate(addDays(today, periodDays(writingPeriod)).toISOString())
}

/** A day from a date input as the instant that day starts in the browser's time zone. */
export function startOfDayInBrowserTimeZone(date: string): string {
    return new Date(`${date}T00:00:00`).toISOString()
}
