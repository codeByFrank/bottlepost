import { useState, type SubmitEvent } from 'react'
import { createBottle, type Bottle } from '../api/bottles'
import { getErrorMessage, getFieldErrors } from '../api/client'

type NewBottleFormProps = {
    onCreated?: (bottle: Bottle) => void
}

function tomorrow(): string {
    const date = new Date()
    date.setDate(date.getDate() + 1)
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
        <form onSubmit={(event) => void handleSubmit(event)} noValidate>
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
                <label htmlFor="openingDate">Opening date</label>
                <input
                    id="openingDate"
                    type="date"
                    min={tomorrow()}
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
                    “{created.title}” is sealed until {new Date(created.opensAt).toLocaleDateString()}.
                </p>
            )}
        </form>
    )
}