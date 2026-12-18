import { useState, type SubmitEvent } from 'react'
import { updateEntry, type BottleDetail } from '../api/bottles'
import { getErrorMessage, getFieldErrors } from '../api/client'

type EntryEditorProps = {
    bottleId: string
    initialText: string
    onSaved: (bottle: BottleDetail) => void
}

export default function EntryEditor({ bottleId, initialText, onSaved }: Readonly<EntryEditorProps>) {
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
        <form onSubmit={(event) => void handleSubmit(event)} noValidate>
            <p>
                <label htmlFor="entryText">Your message</label>
                <textarea
                    id="entryText"
                    value={text}
                    maxLength={5000}
                    rows={6}
                    onChange={(event) => {
                        setText(event.target.value)
                        setSaved(false)
                    }}
                />
                {fieldError && <span role="alert">{fieldError}</span>}
            </p>
            <button type="submit" disabled={saving}>
                {saving ? 'Saving …' : 'Save my message'}
            </button>
            {error && <p role="alert">{error}</p>}
            {saved && <p role="status">Saved.</p>}
        </form>
    )
}
