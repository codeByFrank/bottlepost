import { useState, type SubmitEvent } from 'react'
import { updateEntry, type BottleDetail, type MemoryLink } from '../api/bottles'
import { getErrorMessage, getFieldErrors } from '../api/client'
import { formatDateTime } from '../format'
import { goalsError } from '../goals'
import { EMPTY_LINK, toDraft } from '../memoryLink'
import GoalsEditor from './GoalsEditor'
import MemoryLinkEditor from './MemoryLinkEditor'
import WritingPrompt from './WritingPrompt'

type EntryEditorProps = {
    bottleId: string
    initialText: string
    initialGoals: string[]
    initialLink?: MemoryLink
    sealsAt: string
    onSaved: (bottle: BottleDetail) => void
}

export default function EntryEditor({
    bottleId,
    initialText,
    initialGoals,
    initialLink,
    sealsAt,
    onSaved,
}: Readonly<EntryEditorProps>) {
    const [text, setText] = useState(initialText)
    const [goals, setGoals] = useState(initialGoals)
    const [link, setLink] = useState(() => toDraft(initialLink))
    const [saving, setSaving] = useState(false)
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
    const [error, setError] = useState<string | null>(null)
    const [saved, setSaved] = useState(false)

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault()
        setSaving(true)
        setFieldErrors({})
        setError(null)
        setSaved(false)
        try {
            const bottle = await updateEntry(bottleId, text, goals, link ?? EMPTY_LINK)
            setSaved(true)
            onSaved(bottle)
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
                onChange={(event) => {
                    setText(event.target.value)
                    setSaved(false)
                }}
            />
            {fieldErrors.text && <p role="alert">{fieldErrors.text}</p>}
            <GoalsEditor
                goals={goals}
                error={goalsError(fieldErrors)}
                onChange={(changed) => {
                    setGoals(changed)
                    setSaved(false)
                }}
            />
            <MemoryLinkEditor
                link={link}
                fieldErrors={fieldErrors}
                onChange={(changed) => {
                    setLink(changed)
                    setSaved(false)
                }}
            />
            <div className="sheet-actions">
                <button type="submit" disabled={saving}>
                    {saving ? 'Saving …' : initialText ? 'Save my note' : 'Put my note in the bottle'}
                </button>
                {saved && <span role="status">Saved.</span>}
            </div>
            {error && <p role="alert">{error}</p>}
            <p className="sheet-hint">You can change your entry until {formatDateTime(sealsAt)}.</p>
        </form>
    )
}
