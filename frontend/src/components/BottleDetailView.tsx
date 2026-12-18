import { useEffect, useState } from 'react'
import { getBottle, type BottleDetail } from '../api/bottles'
import { getErrorMessage } from '../api/client'
import { formatDate, formatDateTime } from '../format'
import EntryEditor from './EntryEditor'
import EntryList from './EntryList'
import InviteLink from './InviteLink'
import MemberList from './MemberList'

type BottleDetailViewProps = {
    bottleId: string
    onClose: () => void
}

type State =
    | { kind: 'loading' }
    | { kind: 'loaded'; bottle: BottleDetail }
    | { kind: 'error'; message: string }

export default function BottleDetailView({ bottleId, onClose }: Readonly<BottleDetailViewProps>) {
    const [state, setState] = useState<State>({ kind: 'loading' })

    useEffect(() => {
        void getBottle(bottleId)
            .then((bottle) => setState({ kind: 'loaded', bottle }))
            .catch((error: unknown) => setState({ kind: 'error', message: getErrorMessage(error) }))
    }, [bottleId])

    return (
        <section className="card" aria-labelledby="bottle-detail">
            {state.kind === 'loading' && <p>Loading the bottle …</p>}
            {state.kind === 'error' && <p role="alert">{state.message}</p>}
            {state.kind === 'loaded' && (
                <>
                    <h2 id="bottle-detail">{state.bottle.title}</h2>
                    {state.bottle.state === 'WRITING' && (
                        <>
                            <p>
                                Open for writing until {formatDateTime(state.bottle.writingEndsAt)}. After that it is
                                sealed until {formatDate(state.bottle.opensAt)}, and nobody can read it, not even you.
                            </p>
                            <EntryEditor
                                bottleId={state.bottle.id}
                                initialText={state.bottle.text ?? ''}
                                onSaved={(bottle) => setState({ kind: 'loaded', bottle })}
                            />
                            {state.bottle.createdByMe && <InviteLink bottleId={state.bottle.id} />}
                        </>
                    )}
                    {state.bottle.state === 'SEALED' && (
                        <p>
                            Sealed. Opens on {formatDate(state.bottle.opensAt)}. Until then nobody can read it, not
                            even you.
                        </p>
                    )}
                    {state.bottle.state === 'OPENED' && (
                        <>
                            <p>Opened on {formatDate(state.bottle.opensAt)}.</p>
                            <EntryList entries={state.bottle.entries ?? []} />
                        </>
                    )}
                    <MemberList members={state.bottle.members} />
                </>
            )}
            <button type="button" onClick={onClose}>Back to my bottles</button>
        </section>
    )
}
