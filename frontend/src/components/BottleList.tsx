import { useEffect, useState } from 'react'
import { getMyBottles, type Bottle } from '../api/bottles'
import { getErrorMessage } from '../api/client'
import { formatDate, formatDateTime } from '../format'

type State =
    | { kind: 'loading' }
    | { kind: 'loaded'; bottles: Bottle[] }
    | { kind: 'error'; message: string }

type BottleListProps = {
    onSelect: (bottleId: string) => void
}

function describe(bottle: Bottle): string {
    switch (bottle.state) {
        case 'WRITING':
            return ` · open for writing until ${formatDateTime(bottle.writingEndsAt)}`
        case 'SEALED':
            return ` · sealed, opens on ${formatDate(bottle.opensAt)}`
        case 'OPENED':
            return ` · opened on ${formatDate(bottle.opensAt)}`
    }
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
                            <span>{describe(bottle)}</span>
                        </li>
                    ))}
                </ul>
            )}
        </section>
    )
}