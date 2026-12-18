import { useEffect, useState } from 'react'
import { getBottle, type BottleDetail } from '../api/bottles'
import { getErrorMessage } from '../api/client'

type BottleDetailViewProps = {
    bottleId: string
    onClose: () => void
}

type State =
    | { kind: 'loading' }
    | { kind: 'loaded'; bottle: BottleDetail }
    | { kind: 'error'; message: string }

function formatDate(isoDate: string): string {
    return new Date(isoDate).toLocaleDateString()
}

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
                    {state.bottle.state === 'SEALED' ? (
                        <p>
                            Sealed. Opens on {formatDate(state.bottle.opensAt)}. Until then nobody can read it, not
                            even you.
                        </p>
                    ) : (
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
