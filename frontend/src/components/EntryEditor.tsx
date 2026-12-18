import { useState, type SubmitEvent } from 'react'
import { updateEntry, type BottleDetail } from '../api/bottles'
import { getErrorMessage, getFieldErrors } from '../api/client'
import { formatDateTime } from '../format'
import WritingPrompt from './WritingPrompt'

type EntryEditorProps = {
    bottleId: string
    initialText: string
    sealsAt: string
    onSaved: (bottle: BottleDetail) => void
}

export default function EntryEditor({ bottleId, initialText, sealsAt, onSaved }: Readonly<EntryEditorProps>) {
    const [text, setText] = useState(initialText)
    const [saving, setSaving] = useState(false)
    const [fieldError, setFieldError] = useState<string | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [saved, setSaved] = useState(false)

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault()
        setSaving(true)
        setFieldError(null)
        setError(null)
        setSaved(false)
        try {
            const bottle = await updateEntry(bottleId, text)
            setSaved(true)
            onSaved(bottle)
        } catch (caught) {
            const errors = getFieldErrors(caught)
            if (errors.text) {
                setFieldError(errors.text)
            } else {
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
            {fieldError && <p role="alert">{fieldError}</p>}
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
