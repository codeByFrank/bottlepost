import { useEffect, useState } from 'react'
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

    useEffect(() => {
        void getInviteCode(bottleId)
            .then((code) => setState({ kind: 'loaded', url: inviteUrl(code) }))
            .catch((error: unknown) => setState({ kind: 'error', message: getErrorMessage(error) }))
    }, [bottleId])

    async function copy(url: string) {
        try {
            await navigator.clipboard.writeText(url)
            setCopied(true)
        } catch {
            setCopied(false)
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
                            readOnly
                            value={state.url}
                            onFocus={(event) => event.target.select()}
                        />
                        <button type="button" onClick={() => void copy(state.url)}>
                            {copied ? 'Copied' : 'Copy'}
                        </button>
                    </div>
                    {copied && <p className="sr-only" role="status">Copied.</p>}
                </>
            )}
        </section>
    )
}
