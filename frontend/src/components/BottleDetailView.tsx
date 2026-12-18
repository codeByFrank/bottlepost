import { useEffect, useState } from 'react'
import { getBottle, type BottleDetail } from '../api/bottles'
import { getErrorMessage } from '../api/client'
import { formatDate, formatDateTime } from '../format'
import EntryEditor from './EntryEditor'
import InviteLink from './InviteLink'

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
        <section aria-labelledby="bottle-detail">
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
                            {state.bottle.createdByMe ? (
                                <>
                                    <EntryEditor
                                        bottleId={state.bottle.id}
                                        initialText={state.bottle.text ?? ''}
                                        onSaved={(bottle) => setState({ kind: 'loaded', bottle })}
                                    />
                                    <InviteLink bottleId={state.bottle.id} />
                                </>
                            ) : (
                                <p>You are a member of this bottle.</p>
                            )}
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
                            <blockquote style={{ whiteSpace: 'pre-wrap' }}>{state.bottle.text}</blockquote>
                        </>
                    )}
                </>
            )}
            <button type="button" onClick={onClose}>Back to my bottles</button>
        </section>
    )
}
