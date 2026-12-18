import { useEffect, useState } from 'react'
import { getMyBottles, type Bottle } from '../api/bottles'
import { getErrorMessage } from '../api/client'

type State =
    | { kind: 'loading' }
    | { kind: 'loaded'; bottles: Bottle[] }
    | { kind: 'error'; message: string }

type BottleListProps = {
    onSelect: (bottleId: string) => void
}

function formatDate(isoDate: string): string {
    return new Date(isoDate).toLocaleDateString()
}

export default function BottleList({ onSelect }: Readonly<BottleListProps>) {
    const [state, setState] = useState<State>({ kind: 'loading' })

    useEffect(() => {
        void getMyBottles()
            .then((bottles) => setState({ kind: 'loaded', bottles }))
            .catch((error: unknown) => setState({ kind: 'error', message: getErrorMessage(error) }))
    }, [])

    return (
        <section aria-labelledby="my-bottles">
            <h2 id="my-bottles">My bottles</h2>
            {state.kind === 'loading' && <p>Loading your bottles …</p>}
            {state.kind === 'error' && <p role="alert">{state.message}</p>}
            {state.kind === 'loaded' && state.bottles.length === 0 && (
                <p>No bottles yet. Write your first one above.</p>
            )}
            {state.kind === 'loaded' && state.bottles.length > 0 && (
                <ul>
                    {state.bottles.map((bottle) => (
                        <li key={bottle.id}>
                            <button type="button" onClick={() => onSelect(bottle.id)}>
                                <strong>{bottle.title}</strong>
                            </button>
                            <span>
                {bottle.state === 'SEALED'
                    ? ` · sealed, opens on ${formatDate(bottle.opensAt)}`
                    : ` · opened on ${formatDate(bottle.opensAt)}`}
              </span>
                        </li>
                    ))}
                </ul>
            )}
        </section>
    )
}