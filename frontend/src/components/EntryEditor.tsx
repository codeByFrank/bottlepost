import { useEffect, useState, type SubmitEvent } from 'react'
import { updateEntry, type BottleDetail, type MemoryLink } from '../api/bottles'
import { getErrorMessage, getFieldErrors, isConflict, isLoginNeeded } from '../api/client'
import { formatDateTime } from '../format'
import { addGoal, goalsError } from '../goals'
import { EMPTY_LINK, toDraft } from '../memoryLink'
import { sameEntry, type EntryDraft, type UnsavedEntry } from '../unsaved'
import GoalsEditor from './GoalsEditor'
import LoginAgain from './LoginAgain'
import MemoryLinkEditor from './MemoryLinkEditor'
import WritingPrompt from './WritingPrompt'

type EntryEditorProps = {
    bottleId: string
    initialText: string
    initialGoals: string[]
    initialLink?: MemoryLink
    sealsAt: string
    onSaved: (bottle: BottleDetail) => void
    /** Tells the page what is typed but not saved, or null if everything is saved. */
    onUnsavedChange: (unsaved: UnsavedEntry | null) => void
    /** The server refused the change, because the writing period has ended. */
    onTooLate: () => void
}

export default function EntryEditor({
    bottleId,
    initialText,
    initialGoals,
    initialLink,
    sealsAt,
    onSaved,
    onUnsavedChange,
    onTooLate,
}: Readonly<EntryEditorProps>) {
    const [text, setText] = useState(initialText)
    const [goals, setGoals] = useState(initialGoals)
    const [newGoal, setNewGoal] = useState('')
    const [link, setLink] = useState(() => toDraft(initialLink))
    // What the server has: the entry as it was loaded, and after saving the one that was sent.
    const [stored, setStored] = useState<EntryDraft>({ text, goals, newGoal, link })
    const [saving, setSaving] = useState(false)
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
    const [error, setError] = useState<string | null>(null)
    const [loginNeeded, setLoginNeeded] = useState(false)
    const [saved, setSaved] = useState(false)

    const unsaved = !sameEntry({ text, goals, newGoal, link }, stored)
    const changedText = text === stored.text ? null : text

    useEffect(() => {
        onUnsavedChange(unsaved ? { changedText } : null)
    }, [unsaved, changedText, onUnsavedChange])

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault()
        setSaving(true)
        setFieldErrors({})
        setError(null)
        setLoginNeeded(false)
        setSaved(false)
        const sent: EntryDraft = { text, goals: addGoal(goals, newGoal), newGoal: '', link }
        setGoals(sent.goals)
        setNewGoal('')
        try {
            const bottle = await updateEntry(bottleId, sent.text, sent.goals, sent.link ?? EMPTY_LINK)
            setStored(sent)
            setSaved(true)
            onSaved(bottle)
        } catch (caught) {
            const errors = getFieldErrors(caught)
            setFieldErrors(errors)
            if (isLoginNeeded(caught)) {
                setLoginNeeded(true)
            } else if (Object.keys(errors).length === 0) {
                setError(getErrorMessage(caught))
            }
            if (isConflict(caught)) {
                onTooLate()
            }
        } finally {
            setSaving(false)
        }
    }

    let saveState = ''
    if (unsaved) {
        saveState = 'Unsaved changes'
    } else if (saved) {
        saveState = 'Saved'
    }

    return (
        <form className="sheet" onSubmit={(event) => void handleSubmit(event)} noValidate>
            <WritingPrompt />
            <label htmlFor="entryText" className="sheet-label">Your entry</label>
            <textarea
                id="entryText"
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
                error={goalsError(fieldErrors)}
                onChange={setGoals}
                newGoal={newGoal}
                onNewGoalChange={setNewGoal}
            />
            <MemoryLinkEditor
                link={link}
                fieldErrors={fieldErrors}
                onChange={setLink}
            />
            <div className="sheet-actions">
                <button type="submit" disabled={saving}>
                    {saving ? 'Saving …' : initialText ? 'Save my note' : 'Put my note in the bottle'}
                </button>
                <span role="status" className="save-state">{saveState}</span>
            </div>
            {loginNeeded && <LoginAgain />}
            {error && <p role="alert">{error}</p>}
            <p className="sheet-hint">You can change your entry until {formatDateTime(sealsAt)}.</p>
        </form>
    )
}
