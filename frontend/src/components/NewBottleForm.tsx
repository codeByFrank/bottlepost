import { useEffect, useRef, useState, type SubmitEvent } from 'react'
import { createBottle, type Bottle, type WritingPeriod } from '../api/bottles'
import { getErrorMessage, getFieldErrors } from '../api/client'
import { goalsError } from '../goals'
import type { MemoryLinkDraft } from '../memoryLink'
import { sealingDay, startOfDayInBrowserTimeZone } from '../rounds'
import BackButton from './BackButton'
import GoalsEditor from './GoalsEditor'
import MemoryLinkEditor from './MemoryLinkEditor'
import PeriodFields from './PeriodFields'
import WritingPrompt from './WritingPrompt'

type NewBottleFormProps = {
    onCreated: (bottle: Bottle) => void
    /** Leaves the form without creating a bottle. */
    onClose: () => void
}

export default function NewBottleForm({ onCreated, onClose }: Readonly<NewBottleFormProps>) {
    const [title, setTitle] = useState('')
    const [text, setText] = useState('')
    const [goals, setGoals] = useState<string[]>([])
    const [link, setLink] = useState<MemoryLinkDraft | null>(null)
    const [writingPeriod, setWritingPeriod] = useState<WritingPeriod>('ONE_WEEK')
    const [openingDate, setOpeningDate] = useState('')
    const [saving, setSaving] = useState(false)
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
    const [error, setError] = useState<string | null>(null)
    const titleRef = useRef<HTMLInputElement>(null)

    // The form replaces the list, so the keyboard focus moves into it.
    useEffect(() => {
        titleRef.current?.focus()
    }, [])

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault()
        setSaving(true)
        setFieldErrors({})
        setError(null)
        try {
            const bottle = await createBottle({
                title,
                text,
                writingPeriod,
                opensAt: openingDate ? startOfDayInBrowserTimeZone(openingDate) : '',
                goals,
                link: link ?? undefined,
            })
            onCreated(bottle)
        } catch (caught) {
            const errors = getFieldErrors(caught)
            setFieldErrors(errors)
            if (Object.keys(errors).length === 0) {
                setError(getErrorMessage(caught))
            }
            setSaving(false)
        }
    }

    return (
        <form className="card new-bottle" onSubmit={(event) => void handleSubmit(event)} noValidate>
            <BackButton onClick={onClose} />
            <header className="page-head">
                <p className="eyebrow">New bottle</p>
                <h2>Write now, read later</h2>
            </header>

            <div className="fields">
                <div className="field">
                    <label htmlFor="title">Title</label>
                    <input
                        id="title"
                        ref={titleRef}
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
                <MemoryLinkEditor link={link} onChange={setLink} fieldErrors={fieldErrors} />
            </div>

            <button type="submit" className="wide" disabled={saving}>
                {saving ? 'Putting it in …' : 'Put my note in the bottle'}
            </button>

            {error && <p role="alert">{error}</p>}
        </form>
    )
}
