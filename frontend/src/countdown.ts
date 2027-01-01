import { useEffect, useRef, useState } from 'react'

const MINUTE = 60_000
const HOUR = 60 * MINUTE
const DAY = 24 * HOUR

export function plural(count: number, unit: string): string {
    return `${count} ${unit}${count === 1 ? '' : 's'}`
}

// Remaining time as words, rounded down: "12 days", "3 days, 4 hours", "2 hours, 5 minutes".
export function formatRemaining(milliseconds: number): string {
    if (milliseconds <= 0) {
        return 'now'
    }
    if (milliseconds < MINUTE) {
        return 'less than a minute'
    }
    const days = Math.floor(milliseconds / DAY)
    const hours = Math.floor((milliseconds % DAY) / HOUR)
    const minutes = Math.floor((milliseconds % HOUR) / MINUTE)
    if (days >= 7 || (days >= 1 && hours === 0)) {
        return plural(days, 'day')
    }
    if (days >= 1) {
        return `${plural(days, 'day')}, ${plural(hours, 'hour')}`
    }
    if (hours >= 1) {
        return minutes === 0 ? plural(hours, 'hour') : `${plural(hours, 'hour')}, ${plural(minutes, 'minute')}`
    }
    return plural(minutes, 'minute')
}

// How far a sealed bottle has drifted from the end of the writing period to the opening date, 0 to 100.
export function shoreProgress(sealedAt: string, opensAt: string, now: number): number {
    const start = Date.parse(sealedAt)
    const end = Date.parse(opensAt)
    if (end <= start || now >= end) {
        return 100
    }
    if (now <= start) {
        return 0
    }
    return Math.floor(((now - start) / (end - start)) * 100)
}

// The server's current time, counted on in the browser once a minute. The server sends its time with
// the bottle, so the countdown also matches in demo mode, where the server clock is moved forward.
// When the target is reached, onReached is called once, so the caller can ask the server for the new state.
export function useServerNow(serverTime: string, target: string, onReached: () => void): number {
    const [offset] = useState(() => Date.parse(serverTime) - Date.now())
    const [now, setNow] = useState(() => Date.parse(serverTime))
    const reached = useRef(onReached)

    useEffect(() => {
        reached.current = onReached
    }, [onReached])

    useEffect(() => {
        let done = false
        const tick = window.setInterval(() => {
            const serverNow = Date.now() + offset
            setNow(serverNow)
            if (!done && serverNow >= Date.parse(target)) {
                done = true
                reached.current()
            }
        }, MINUTE)
        return () => window.clearInterval(tick)
    }, [offset, target])

    return now
}
