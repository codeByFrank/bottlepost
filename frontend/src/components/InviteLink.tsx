import { useEffect, useRef, useState } from 'react'
import { getInviteCode } from '../api/bottles'
import { getErrorMessage } from '../api/client'
import { inviteUrl } from '../invite'

type InviteLinkProps = {
    bottleId: string
}

type State =
    | { kind: 'loading' }
    | { kind: 'loaded'; url: string }
    | { kind: 'error'; message: string }

export default function InviteLink({ bottleId }: Readonly<InviteLinkProps>) {
    const [state, setState] = useState<State>({ kind: 'loading' })
    const [copied, setCopied] = useState(false)
    const [copyFailed, setCopyFailed] = useState(false)
    const inputRef = useRef<HTMLInputElement>(null)

    useEffect(() => {
        void getInviteCode(bottleId)
            .then((code) => setState({ kind: 'loaded', url: inviteUrl(code) }))
            .catch((error: unknown) => setState({ kind: 'error', message: getErrorMessage(error) }))
    }, [bottleId])

    async function copy(url: string) {
        try {
            await navigator.clipboard.writeText(url)
            setCopied(true)
            setCopyFailed(false)
        } catch {
            // The browser can refuse access to the clipboard. Then the link is selected instead,
            // so that it can be copied by hand.
            setCopied(false)
            setCopyFailed(true)
            inputRef.current?.focus()
            inputRef.current?.select()
        }
    }

    return (
        <section className="invite" aria-labelledby="invite">
            <h3 id="invite">Invite others</h3>
            {state.kind === 'loading' && <p>Loading the invite link …</p>}
            {state.kind === 'error' && <p role="alert">{state.message}</p>}
            {state.kind === 'loaded' && (
                <>
                    <p>Everyone who opens this link before the writing period ends can join and write.</p>
                    <label htmlFor="inviteUrl">Invite link</label>
                    <div className="invite-row">
                        <input
                            id="inviteUrl"
                            ref={inputRef}
                            readOnly
                            value={state.url}
                            onFocus={(event) => event.target.select()}
                        />
                        <button type="button" onClick={() => void copy(state.url)}>
                            {copied ? 'Copied' : 'Copy'}
                        </button>
                    </div>
                    {copied && <p className="sr-only" role="status">Copied.</p>}
                    {copyFailed && (
                        <p className="help" role="status">
                            Copying did not work. The link is selected: press Ctrl+C (⌘C on a Mac), or press and
                            hold it on a phone and choose “Copy”.
                        </p>
                    )}
                </>
            )}
        </section>
    )
}
