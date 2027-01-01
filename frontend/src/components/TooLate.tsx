import { useEffect, useRef } from 'react'
import type { UnsavedEntry } from '../unsaved'

type TooLateProps = {
    unsaved: UnsavedEntry
    /** True if an earlier version of the entry was saved in time. */
    hasWritten: boolean
    onContinue: () => void
}

/**
 * The writing period ended while the user still had unsaved changes. The text shown here was never
 * sent to the server; the saved entry stays sealed, for its author too.
 */
export default function TooLate({ unsaved, hasWritten, onContinue }: Readonly<TooLateProps>) {
    const titleRef = useRef<HTMLHeadingElement>(null)

    // This page replaces the form while the user is typing, so the focus moves to the explanation.
    useEffect(() => {
        titleRef.current?.focus()
    }, [])

    return (
        <section className="card bottle-page too-late" aria-labelledby="too-late">
            <header className="page-head">
                <p className="eyebrow">The writing period has ended</p>
                <h2 id="too-late" ref={titleRef} tabIndex={-1}>Your last change was not saved</h2>
                <p className="page-line">
                    The bottle was sealed before you saved.{' '}
                    {hasWritten
                        ? 'It keeps your entry as you last saved it.'
                        : 'There is no entry from you in this round.'}
                </p>
            </header>
            {unsaved.changedText && (
                <div className="sheet">
                    <label htmlFor="unsavedText" className="sheet-label">Your unsaved text</label>
                    <textarea id="unsavedText" className="entry" value={unsaved.changedText} rows={7} readOnly />
                    <p className="sheet-hint">Copy it now if you want to keep it. It is gone when you leave this page.</p>
                </div>
            )}
            <button type="button" className="wide" onClick={onContinue}>Show the bottle</button>
        </section>
    )
}
