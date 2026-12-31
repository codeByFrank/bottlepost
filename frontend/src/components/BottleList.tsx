import { useEffect, useRef, useState } from 'react'
import { getMyBottles, type Bottle as BottleData } from '../api/bottles'
import { getErrorMessage } from '../api/client'
import { bottleStatus } from '../bottleStatus'
import type { SeaView } from '../sea'
import Bottle from './Bottle'
import BottleSea from './BottleSea'

type State =
    | { kind: 'loading' }
    | { kind: 'loaded'; bottles: BottleData[] }
    | { kind: 'error'; message: string }

type BottleListProps = {
    view: SeaView
    onViewChange: (view: SeaView) => void
    onSelect: (bottleId: string) => void
    /** Opens the form for a new bottle. */
    onNew: () => void
    /** Puts the keyboard focus on the "new bottle" button, after the form was closed. */
    focusNew?: boolean
}

const VIEWS: ReadonlyArray<{ value: SeaView; label: string }> = [
    { value: 'sea', label: 'Sea' },
    { value: 'list', label: 'List' },
]

export default function BottleList({ view, onViewChange, onSelect, onNew, focusNew = false }: Readonly<BottleListProps>) {
    const [state, setState] = useState<State>({ kind: 'loading' })
    const newButtonRef = useRef<HTMLButtonElement>(null)
    const empty = state.kind === 'loaded' && state.bottles.length === 0

    useEffect(() => {
        void getMyBottles()
            .then((bottles) => setState({ kind: 'loaded', bottles }))
            .catch((error: unknown) => setState({ kind: 'error', message: getErrorMessage(error) }))
    }, [])

    // With no bottles the button is a different one in the empty state, so this runs again once loaded.
    useEffect(() => {
        if (focusNew) {
            newButtonRef.current?.focus()
        }
    }, [focusNew, empty])

    return (
        <section className="card bottles" aria-labelledby="my-bottles">
            <div className="bottles-head">
                <h2 id="my-bottles">My bottles</h2>
                {!empty && (
                    <button ref={newButtonRef} type="button" className="button-primary new-bottle-button" onClick={onNew}>
                        New bottle
                    </button>
                )}
                {!empty && (
                    <div className="seg" role="group" aria-label="Show bottles as">
                        {VIEWS.map((option) => (
                            <button
                                key={option.value}
                                type="button"
                                aria-pressed={view === option.value}
                                onClick={() => onViewChange(option.value)}
                            >
                                {option.label}
                            </button>
                        ))}
                    </div>
                )}
            </div>
            {state.kind === 'loading' && <p>Loading your bottles …</p>}
            {state.kind === 'error' && <p role="alert">{state.message}</p>}
            {empty && (
                <div className="bottles-empty">
                    <Bottle look="notes" />
                    <p>No bottles yet. Write now, read on the opening date.</p>
                    <button ref={newButtonRef} type="button" className="button-primary" onClick={onNew}>
                        Write your first bottle
                    </button>
                </div>
            )}
            {state.kind === 'loaded' && state.bottles.length > 0 && view === 'sea' && (
                <BottleSea bottles={state.bottles} onSelect={onSelect} />
            )}
            {state.kind === 'loaded' && state.bottles.length > 0 && view === 'list' && (
                <ul className="bottle-list">
                    {state.bottles.map((bottle) => {
                        const row = bottleStatus(bottle)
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