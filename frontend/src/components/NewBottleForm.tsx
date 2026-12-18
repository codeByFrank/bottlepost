import { useState, type SubmitEvent } from 'react'
import { createBottle, WRITING_PERIODS, type Bottle, type WritingPeriod } from '../api/bottles'
import { getErrorMessage, getFieldErrors } from '../api/client'
import { formatDate, formatDateTime } from '../format'
import { goalsError } from '../goals'
import GoalsEditor from './GoalsEditor'
import WritingPrompt from './WritingPrompt'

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

function sealingDay(writingPeriod: WritingPeriod): string {
    const days = WRITING_PERIODS.find((period) => period.value === writingPeriod)?.days ?? 1
    const date = new Date()
    date.setDate(date.getDate() + days)
    return formatDate(date.toISOString())
}

function startOfDayInBrowserTimeZone(date: string): string {
    return new Date(`${date}T00:00:00`).toISOString()
}

export default function NewBottleForm({ onCreated }: Readonly<NewBottleFormProps>) {
    const [title, setTitle] = useState('')
    const [text, setText] = useState('')
    const [goals, setGoals] = useState<string[]>([])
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
                goals,
            })
            setCreated(bottle)
            setTitle('')
            setText('')
            setGoals([])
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
        <form className="card new-bottle" onSubmit={(event) => void handleSubmit(event)} noValidate>
            <header className="page-head">
                <p className="eyebrow">New bottle</p>
                <h2>Write now, read later</h2>
            </header>

            <div className="fields">
                <div className="field">
                    <label htmlFor="title">Title</label>
                    <input
                        id="title"
                        value={title}
                        maxLength={100}
                        placeholder="e.g. Us four in four years"
                        onChange={(event) => setTitle(event.target.value)}
                    />
                    {fieldErrors.title && <p role="alert">{fieldErrors.title}</p>}
                </div>

                <fieldset className="field">
                    <legend>Open for writing</legend>
                    <div className="chips">
                        {WRITING_PERIODS.map((period) => (
                            <label key={period.value} className="chip">
                                <input
                                    type="radio"
                                    name="writingPeriod"
                                    value={period.value}
                                    checked={writingPeriod === period.value}
                                    onChange={() => setWritingPeriod(period.value)}
                                />
                                <span>{period.label}</span>
                            </label>
                        ))}
                    </div>
                    <p className="help">
                        Sealed on {sealingDay(writingPeriod)}. Until then everyone you invite can join and write.
                    </p>
                    {fieldErrors.writingPeriod && <p role="alert">{fieldErrors.writingPeriod}</p>}
                </fieldset>

                <div className="field">
                    <label htmlFor="openingDate">Opening date</label>
                    <input
                        id="openingDate"
                        type="date"
                        min={firstOpeningDay(writingPeriod)}
                        value={openingDate}
                        onChange={(event) => setOpeningDate(event.target.value)}
                    />
                    {fieldErrors.opensAt && <p role="alert">{fieldErrors.opensAt}</p>}
                </div>
            </div>

            <div className="sheet">
                <WritingPrompt />
                <label htmlFor="text" className="sheet-label">Your entry</label>
                <textarea
                    id="text"
                    className="entry"
                    value={text}
                    maxLength={5000}
                    rows={7}
                    placeholder="Dear future us, …"
                    onChange={(event) => setText(event.target.value)}
                />
                {fieldErrors.text && <p role="alert">{fieldErrors.text}</p>}
                <GoalsEditor goals={goals} onChange={setGoals} error={goalsError(fieldErrors)} />
            </div>

            <button type="submit" className="wide" disabled={saving}>
                {saving ? 'Putting it in …' : 'Put my note in the bottle'}
            </button>

            {error && <p role="alert">{error}</p>}
            {created && (
                <p role="status" className="created">
                    “{created.title}” is open for writing until {formatDateTime(created.writingEndsAt)}.
                </p>
            )}
        </form>
    )
}
