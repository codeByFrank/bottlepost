import { plural } from './countdown'

// The clock on the wall as if it were UTC, so that a day is always 24 hours long, also when the clocks change.
function wallClock(isoDate: string): Date {
    const date = new Date(isoDate)
    return new Date(
        Date.UTC(
            date.getFullYear(),
            date.getMonth(),
            date.getDate(),
            date.getHours(),
            date.getMinutes(),
            date.getSeconds(),
        ),
    )
}

/** The same day some months later, or the last day of that month if it is shorter: 31 January → 28 February. */
function addMonths(from: Date, months: number): Date {
    const date = new Date(from)
    date.setUTCDate(1)
    date.setUTCMonth(date.getUTCMonth() + months)
    const lastDay = new Date(Date.UTC(date.getUTCFullYear(), date.getUTCMonth() + 1, 0)).getUTCDate()
    date.setUTCDate(Math.min(from.getUTCDate(), lastDay))
    return date
}

/** The time between two moments in whole years, months and days, e.g. "3 years and 2 days". */
export function timeSpan(fromIso: string, toIso: string): string {
    const from = wallClock(fromIso)
    const to = wallClock(toIso)
    let months = (to.getUTCFullYear() - from.getUTCFullYear()) * 12 + to.getUTCMonth() - from.getUTCMonth()
    if (addMonths(from, months) > to) {
        months -= 1
    }
    const days = Math.floor((to.getTime() - addMonths(from, months).getTime()) / 86_400_000)

    const parts = [
        { count: Math.floor(months / 12), unit: 'year' },
        { count: months % 12, unit: 'month' },
        { count: days, unit: 'day' },
    ]
        .filter((part) => part.count > 0)
        .map((part) => plural(part.count, part.unit))

    const last = parts.pop()
    if (last === undefined) {
        return 'less than a day'
    }
    return parts.length === 0 ? last : `${parts.join(', ')} and ${last}`
}
