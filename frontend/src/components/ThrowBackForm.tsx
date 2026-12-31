import { useEffect, useRef, useState, type SubmitEvent } from 'react'
import { throwBack, type BottleDetail, type WritingPeriod } from '../api/bottles'
import { getErrorMessage, getFieldErrors } from '../api/client'
import { sealingDay, startOfDayInBrowserTimeZone } from '../rounds'
import PeriodFields from './PeriodFields'

type ThrowBackFormProps = {
    bottleId: string
    round: number
    onThrownBack: (bottle: BottleDetail) => void
}

// Lets the creator start a new round of an opened bottle. The server checks who may do this;
// the form is only shown to the creator so nobody else is offered a button that would fail.
export default function ThrowBackForm({ bottleId, round, onThrownBack }: Readonly<ThrowBackFormProps>) {
    const [open, setOpen] = useState(false)
    const [writingPeriod, setWritingPeriod] = useState<WritingPeriod>('ONE_WEEK')
    const [openingDate, setOpeningDate] = useState('')
    const [saving, setSaving] = useState(false)
    const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
    const [error, setError] = useState<string | null>(null)
    const formRef = useRef<HTMLFormElement>(null)

    // When the form opens, the keyboard focus moves into it, to the chosen writing period.
    useEffect(() => {
        if (open) {
            formRef.current?.querySelector<HTMLInputElement>('input:checked')?.focus()
        }
    }, [open])

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault()
        setSaving(true)
        setFieldErrors({})
        setError(null)
        try {
            const bottle = await throwBack(bottleId, {
                writingPeriod,
                opensAt: openingDate ? startOfDayInBrowserTimeZone(openingDate) : '',
            })
            onThrownBack(bottle)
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
        <section className="throw-back" aria-labelledby="throw-back">
            <h3 id="throw-back">Throw it back</h3>
            <p>
                Start round {round + 1}: everyone writes again, and the bottle is sealed until a new opening date.
                What you read today stays under “Earlier rounds”.
            </p>
            {open ? (
                <form ref={formRef} onSubmit={(event) => void handleSubmit(event)} noValidate>
                    <div className="fields">
                        <PeriodFields
                            idPrefix="throwBack-"
                            writingPeriod={writingPeriod}
                            onWritingPeriodChange={setWritingPeriod}
                            openingDate={openingDate}
                            onOpeningDateChange={setOpeningDate}
                            help={`Sealed on ${sealingDay(writingPeriod)}. Until then every member can write a new entry.`}
                            fieldErrors={fieldErrors}
                        />
                    </div>
                    <div className="throw-back-actions">
                        <button type="submit" disabled={saving}>
                            {saving ? 'Throwing it back …' : 'Throw the bottle back'}
                        </button>
                        <button type="button" disabled={saving} onClick={() => setOpen(false)}>
                            Cancel
                        </button>
                    </div>
                    {error && <p role="alert">{error}</p>}
                </form>
            ) : (
                <button type="button" onClick={() => setOpen(true)}>
                    Throw it back
                </button>
            )}
        </section>
    )
}
