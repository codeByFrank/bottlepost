import { useEffect, useId, useRef } from 'react'
import { EMPTY_LINK, LINK_LABEL_MAX_LENGTH, LINK_NOTE_MAX_LENGTH, type MemoryLinkDraft } from '../memoryLink'

type MemoryLinkEditorProps = {
    /** Null while the entry has no memory link. */
    link: MemoryLinkDraft | null
    onChange: (link: MemoryLinkDraft | null) => void
    fieldErrors: Record<string, string>
}

// One optional link per entry. Like the goals, it is only kept here and sent together with the entry.
export default function MemoryLinkEditor({ link, onChange, fieldErrors }: Readonly<MemoryLinkEditorProps>) {
    const id = useId()
    const urlRef = useRef<HTMLInputElement>(null)
    const addRef = useRef<HTMLButtonElement>(null)
    // Set by the two buttons: each of them disappears when pressed, so the focus has to move on.
    const moveFocus = useRef(false)
    const open = link !== null

    useEffect(() => {
        if (moveFocus.current) {
            moveFocus.current = false
            const next = open ? urlRef.current : addRef.current
            next?.focus()
        }
    }, [open])

    function toggle(next: MemoryLinkDraft | null) {
        moveFocus.current = true
        onChange(next)
    }

    const urlError = fieldErrors['link.url']
    const labelError = fieldErrors['link.label']
    const noteError = fieldErrors['link.note']

    return (
        <div className="link-edit" role="group" aria-labelledby={`${id}-legend`}>
            <p className="sheet-label" id={`${id}-legend`}>
                Memory link <span className="opt">optional</span>
            </p>
            {link === null ? (
                <>
                    <p className="help">A video, a song or a page that belongs to this moment.</p>
                    <button ref={addRef} type="button" className="link-add" onClick={() => toggle(EMPTY_LINK)}>
                        Add a link
                    </button>
                </>
            ) : (
                <div className="link-fields">
                    <div>
                        <label htmlFor={`${id}-url`}>Link</label>
                        {/* No maxLength: it would cut off a long link without a word. The server checks the length. */}
                        <input
                            id={`${id}-url`}
                            ref={urlRef}
                            type="url"
                            inputMode="url"
                            autoComplete="off"
                            value={link.url}
                            placeholder="https://…"
                            aria-invalid={urlError !== undefined}
                            aria-describedby={urlError ? `${id}-url-error ${id}-url-help` : `${id}-url-help`}
                            onChange={(event) => onChange({ ...link, url: event.target.value })}
                        />
                        {urlError && <p role="alert" id={`${id}-url-error`}>{urlError}</p>}
                        <p className="help" id={`${id}-url-help`}>
                            Your own video? Upload it to your own cloud and paste the share link here.
                        </p>
                    </div>
                    <div>
                        <label htmlFor={`${id}-label`}>Label</label>
                        <input
                            id={`${id}-label`}
                            autoComplete="off"
                            value={link.label}
                            maxLength={LINK_LABEL_MAX_LENGTH}
                            placeholder="e.g. Our first demo"
                            aria-invalid={labelError !== undefined}
                            aria-describedby={labelError ? `${id}-label-error` : undefined}
                            onChange={(event) => onChange({ ...link, label: event.target.value })}
                        />
                        {labelError && <p role="alert" id={`${id}-label-error`}>{labelError}</p>}
                    </div>
                    <div>
                        <label htmlFor={`${id}-note`}>Why should this go into the bottle?</label>
                        <textarea
                            id={`${id}-note`}
                            rows={3}
                            value={link.note}
                            maxLength={LINK_NOTE_MAX_LENGTH}
                            placeholder="e.g. At 0:42 we all notice that it works."
                            aria-invalid={noteError !== undefined}
                            aria-describedby={noteError ? `${id}-note-error` : undefined}
                            onChange={(event) => onChange({ ...link, note: event.target.value })}
                        />
                        {noteError && <p role="alert" id={`${id}-note-error`}>{noteError}</p>}
                    </div>
                    <button type="button" className="link-add" onClick={() => toggle(null)}>Remove link</button>
                </div>
            )}
        </div>
    )
}
