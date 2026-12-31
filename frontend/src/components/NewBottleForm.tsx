import { useState, type SubmitEvent } from 'react'
import { createBottle, type Bottle, type WritingPeriod } from '../api/bottles'
import { getErrorMessage, getFieldErrors } from '../api/client'
import { formatDateTime } from '../format'
import { goalsError } from '../goals'
import { sealingDay, startOfDayInBrowserTimeZone } from '../rounds'
import GoalsEditor from './GoalsEditor'
import PeriodFields from './PeriodFields'
import WritingPrompt from './WritingPrompt'

type NewBottleFormProps = {
    onCreated?: (bottle: Bottle) => void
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

                <PeriodFields
                    idPrefix=""
                    writingPeriod={writingPeriod}
                    onWritingPeriodChange={setWritingPeriod}
                    openingDate={openingDate}
                    onOpeningDateChange={setOpeningDate}
                    help={`Sealed on ${sealingDay(writingPeriod)}. Until then everyone you invite can join and write.`}
                    fieldErrors={fieldErrors}
                />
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
