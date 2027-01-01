import { useState } from 'react'
import { calendarFile, calendarFileName, type CalendarBottle } from '../calendar'

type AddToCalendarProps = {
    bottle: CalendarBottle
}

// Bottlepost sends no reminders (R3), so the opening date goes into the user's own calendar.
// The file is made here in the browser; no server is asked for it.
export default function AddToCalendar({ bottle }: Readonly<AddToCalendarProps>) {
    const [done, setDone] = useState(false)

    function download() {
        const file = new Blob([calendarFile(bottle, window.location.origin)], { type: 'text/calendar;charset=utf-8' })
        const url = URL.createObjectURL(file)
        const link = document.createElement('a')
        link.href = url
        link.download = calendarFileName(bottle.opensAt)
        link.click()
        // Some browsers still read the file after the click, so it is not released at once.
        window.setTimeout(() => URL.revokeObjectURL(url), 10_000)
        setDone(true)
    }

    return (
        <div className="add-to-calendar">
            <button type="button" onClick={download}>Add to calendar</button>
            <p role="status">{done && 'Your browser saves a calendar file. Open it to add the date.'}</p>
        </div>
    )
}
