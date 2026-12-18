import { useEffect, useState } from 'react'
import { getMyBottles, type Bottle as BottleData } from '../api/bottles'
import { getErrorMessage } from '../api/client'
import { formatDate, formatDateTime } from '../format'
import Bottle, { type BottleLook } from './Bottle'

type State =
    | { kind: 'loading' }
    | { kind: 'loaded'; bottles: BottleData[] }
    | { kind: 'error'; message: string }

type BottleListProps = {
    onSelect: (bottleId: string) => void
}

type Row = { look: BottleLook; tag: string; line: string }

function describe(bottle: BottleData): Row {
    switch (bottle.state) {
        case 'WRITING':
            return { look: 'notes', tag: 'Open for writing', line: `until ${formatDateTime(bottle.writingEndsAt)}` }
        case 'SEALED':
            return { look: 'sealed', tag: 'Sealed', line: `opens on ${formatDate(bottle.opensAt)}` }
        case 'OPENED':
            return { look: 'glowing', tag: 'Opened', line: `opened on ${formatDate(bottle.opensAt)}` }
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
        <section className="card" aria-labelledby="my-bottles">
            <h2 id="my-bottles">My bottles</h2>
            {state.kind === 'loading' && <p>Loading your bottles …</p>}
            {state.kind === 'error' && <p role="alert">{state.message}</p>}
            {state.kind === 'loaded' && state.bottles.length === 0 && (
                <p>No bottles yet. Write your first one above.</p>
            )}
            {state.kind === 'loaded' && state.bottles.length > 0 && (
                <ul className="bottle-list">
                    {state.bottles.map((bottle) => {
                        const row = describe(bottle)
                        return (
                            <li key={bottle.id}>
                                <button type="button" className="bottle-row" onClick={() => onSelect(bottle.id)}>
                                    <Bottle look={row.look} />
                                    <span className="bottle-row-tag">{row.tag}</span>
                                    <span className="bottle-row-title">{bottle.title}</span>
                                    <span className="bottle-row-line">{row.line}</span>
                                    <svg
                                        className="bottle-row-chevron"
                                        viewBox="0 0 20 20"
                                        width="18"
                                        height="18"
                                        aria-hidden="true"
                                        focusable="false"
                                    >
                                        <path
                                            d="M8 4.5 13.5 10 8 15.5"
                                            fill="none"
                                            stroke="currentColor"
                                            strokeWidth="2"
                                            strokeLinecap="round"
                                            strokeLinejoin="round"
                                        />
                                    </svg>
                                </button>
                            </li>
                        )
                    })}
                </ul>
            )}
        </section>
    )
}