import { useState, type SubmitEvent } from 'react'
import { createBottle, WRITING_PERIODS, type Bottle, type WritingPeriod } from '../api/bottles'
import { getErrorMessage, getFieldErrors } from '../api/client'
import { formatDateTime } from '../format'

type NewBottleFormProps = {
    onCreated?: (bottle: Bottle) => void
}

function firstOpeningDay(writingPeriod: WritingPeriod): string {
    const days = WRITING_PERIODS.find((period) => period.value === writingPeriod)?.days ?? 1
    const date = new Date()
    date.setDate(date.getDate() + days + 1)
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    return `${date.getFullYear()}-${month}-${day}`
}

function startOfDayInBrowserTimeZone(date: string): string {
    return new Date(`${date}T00:00:00`).toISOString()
}

export default function NewBottleForm({ onCreated }: Readonly<NewBottleFormProps>) {
    const [title, setTitle] = useState('')
    const [text, setText] = useState('')
    const [writingPeriod, setWritingPeriod] = useState<WritingPeriod>('ONE_WEEK')
    const [openingDate, setOpeningDate] = useState('')
    const [saving, setSaving] = useState(false)
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
    const [error, setError] = useState<string | null>(null)
    const [created, setCreated] = useState<Bottle | null>(null)

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault()
        setSaving(true)
        setFieldErrors({})
        setError(null)
        setCreated(null)
        try {
            const bottle = await createBottle({
                title,
                text,
                writingPeriod,
                opensAt: openingDate ? startOfDayInBrowserTimeZone(openingDate) : '',
            })
            setCreated(bottle)
            setTitle('')
            setText('')
            setOpeningDate('')
            onCreated?.(bottle)
        } catch (caught) {
            const errors = getFieldErrors(caught)
            setFieldErrors(errors)
            if (Object.keys(errors).length === 0) {
                setError(getErrorMessage(caught))
            }
        } finally {
            setSaving(false)
        }
    }

    return (
        <form className="card" onSubmit={(event) => void handleSubmit(event)} noValidate>
            <h2>New bottle</h2>

            <p>
                <label htmlFor="title">Title</label>
                <input id="title" value={title} maxLength={100} onChange={(event) => setTitle(event.target.value)} />
                {fieldErrors.title && <span role="alert">{fieldErrors.title}</span>}
            </p>

            <p>
                <label htmlFor="text">Your message</label>
                <textarea id="text" value={text} maxLength={5000} rows={6} onChange={(event) => setText(event.target.value)} />
                {fieldErrors.text && <span role="alert">{fieldErrors.text}</span>}
            </p>

            <p>
                <label htmlFor="writingPeriod">Open for writing</label>
                <select
                    id="writingPeriod"
                    value={writingPeriod}
                    onChange={(event) => setWritingPeriod(event.target.value as WritingPeriod)}
                >
                    {WRITING_PERIODS.map((period) => (
                        <option key={period.value} value={period.value}>{period.label}</option>
                    ))}
                </select>
                {fieldErrors.writingPeriod && <span role="alert">{fieldErrors.writingPeriod}</span>}
            </p>

            <p>
                <label htmlFor="openingDate">Opening date</label>
                <input
                    id="openingDate"
                    type="date"
                    min={firstOpeningDay(writingPeriod)}
                    value={openingDate}
                    onChange={(event) => setOpeningDate(event.target.value)}
                />
                {fieldErrors.opensAt && <span role="alert">{fieldErrors.opensAt}</span>}
            </p>

            <button type="submit" disabled={saving}>
                {saving ? 'Sealing …' : 'Seal the bottle'}
            </button>

            {error && <p role="alert">{error}</p>}
            {created && (
                <p role="status">
                    “{created.title}” is open for writing until {formatDateTime(created.writingEndsAt)}.
                </p>
            )}
        </form>
    )
}