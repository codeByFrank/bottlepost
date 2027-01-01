import { useEffect, useRef, useState, type SubmitEvent } from 'react'
import { createBottle, type Bottle, type WritingPeriod } from '../api/bottles'
import { getErrorMessage, getFieldErrors, isLoginNeeded } from '../api/client'
import { addGoal, goalsError } from '../goals'
import type { MemoryLinkDraft } from '../memoryLink'
import { sealingDay, startOfDayInBrowserTimeZone } from '../rounds'
import { isEmptyEntry } from '../unsaved'
import BackButton from './BackButton'
import GoalsEditor from './GoalsEditor'
import LoginAgain from './LoginAgain'
import MemoryLinkEditor from './MemoryLinkEditor'
import PeriodFields from './PeriodFields'
import WritingPrompt from './WritingPrompt'

type NewBottleFormProps = {
    onCreated: (bottle: Bottle) => void
    /** Leaves the form without creating a bottle. */
    onClose: () => void
    /** True as soon as the user has filled in something that would be lost. */
    onUnsavedChange: (unsaved: boolean) => void
}

export default function NewBottleForm({ onCreated, onClose, onUnsavedChange }: Readonly<NewBottleFormProps>) {
    const [title, setTitle] = useState('')
    const [text, setText] = useState('')
    const [goals, setGoals] = useState<string[]>([])
    const [newGoal, setNewGoal] = useState('')
    const [link, setLink] = useState<MemoryLinkDraft | null>(null)
    const [writingPeriod, setWritingPeriod] = useState<WritingPeriod>('ONE_WEEK')
    const [openingDate, setOpeningDate] = useState('')
    const [saving, setSaving] = useState(false)
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
    const [error, setError] = useState<string | null>(null)
    const [loginNeeded, setLoginNeeded] = useState(false)
    const titleRef = useRef<HTMLInputElement>(null)

    // The form replaces the list, so the keyboard focus moves into it.
    useEffect(() => {
        titleRef.current?.focus()
    }, [])

    const started = title.trim() !== '' || openingDate !== '' || !isEmptyEntry({ text, goals, newGoal, link })

    useEffect(() => {
        onUnsavedChange(started)
        return () => onUnsavedChange(false)
    }, [started, onUnsavedChange])

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault()
        setSaving(true)
        setFieldErrors({})
        setError(null)
        setLoginNeeded(false)
        const allGoals = addGoal(goals, newGoal)
        setGoals(allGoals)
        setNewGoal('')
        try {
            const bottle = await createBottle({
                title,
                text,
                writingPeriod,
                opensAt: openingDate ? startOfDayInBrowserTimeZone(openingDate) : '',
                goals: allGoals,
                link: link ?? undefined,
            })
            onCreated(bottle)
        } catch (caught) {
            const errors = getFieldErrors(caught)
            setFieldErrors(errors)
            if (isLoginNeeded(caught)) {
                setLoginNeeded(true)
            } else if (Object.keys(errors).length === 0) {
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
                <GoalsEditor
                    goals={goals}
                    onChange={setGoals}
                    newGoal={newGoal}
                    onNewGoalChange={setNewGoal}
                    error={goalsError(fieldErrors)}
                />
                <MemoryLinkEditor link={link} onChange={setLink} fieldErrors={fieldErrors} />
            </div>

            <button type="submit" className="wide" disabled={saving}>
                {saving ? 'Putting it in …' : 'Put my note in the bottle'}
            </button>

            {loginNeeded && <LoginAgain />}
            {error && <p role="alert">{error}</p>}
        </form>
    )
}
