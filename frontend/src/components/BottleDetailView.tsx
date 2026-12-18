import { useCallback, useEffect, useState } from 'react'
import { getBottle, type BottleDetail } from '../api/bottles'
import { getErrorMessage } from '../api/client'
import { formatDate, formatDateTime } from '../format'
import Bottle from './Bottle'
import EntryEditor from './EntryEditor'
import EntryList from './EntryList'
import InviteLink from './InviteLink'
import MemberList from './MemberList'
import SealedBottle from './SealedBottle'
import WritingCountdown from './WritingCountdown'

type BottleDetailViewProps = {
    bottleId: string
    onClose: () => void
}

type State =
    | { kind: 'loading' }
    | { kind: 'loaded'; bottle: BottleDetail }
    | { kind: 'error'; message: string }

function BackButton({ onClick }: Readonly<{ onClick: () => void }>) {
    return (
        <button type="button" className="back" onClick={onClick}>
            <svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true" focusable="false">
                <path
                    d="M11.5 4.5 6 10l5.5 5.5"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2.2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                />
            </svg>
            My bottles
        </button>
    )
}

export default function BottleDetailView({ bottleId, onClose }: Readonly<BottleDetailViewProps>) {
    const [state, setState] = useState<State>({ kind: 'loading' })

    // Loads the bottle; also called when a countdown runs out, because only the server decides the new state.
    const load = useCallback(() => {
        void getBottle(bottleId)
            .then((bottle) => setState({ kind: 'loaded', bottle }))
            .catch((error: unknown) => setState({ kind: 'error', message: getErrorMessage(error) }))
    }, [bottleId])

    useEffect(load, [load])

    if (state.kind !== 'loaded') {
        return (
            <section className="card bottle-page" aria-label="Bottle">
                <BackButton onClick={onClose} />
                {state.kind === 'loading' && <p role="status">Loading the bottle …</p>}
                {state.kind === 'error' && <p role="alert">{state.message}</p>}
            </section>
        )
    }

    const bottle = state.bottle

    if (bottle.state === 'SEALED') {
        return (
            <SealedBottle
                key={bottle.serverTime}
                bottle={bottle}
                backButton={<BackButton onClick={onClose} />}
                onOpened={load}
            />
        )
    }

    if (bottle.state === 'OPENED') {
        return (
            <section className="card bottle-page bottle-page-opened" aria-labelledby="bottle-detail">
                <BackButton onClick={onClose} />
                <header className="page-head page-head-centered">
                    <Bottle look="glowing" className="opened-bottle" />
                    <p className="eyebrow">Opened on {formatDate(bottle.opensAt)}</p>
                    <h2 id="bottle-detail">{bottle.title}</h2>
                </header>
                <EntryList entries={bottle.entries ?? []} />
                <MemberList members={bottle.members} />
            </section>
        )
    }

    return (
        <section className="card bottle-page" aria-labelledby="bottle-detail">
            <BackButton onClick={onClose} />
            <header className="page-head">
                <p className="eyebrow">Open for writing</p>
                <h2 id="bottle-detail">{bottle.title}</h2>
                <WritingCountdown
                    key={bottle.serverTime}
                    serverTime={bottle.serverTime}
                    writingEndsAt={bottle.writingEndsAt}
                    onReached={load}
                />
                <p className="page-line">
                    Open for writing until {formatDateTime(bottle.writingEndsAt)}. Then it is sealed until{' '}
                    {formatDate(bottle.opensAt)}, and nobody can read it, not even you.
                </p>
            </header>
            <EntryEditor
                bottleId={bottle.id}
                initialText={bottle.text ?? ''}
                sealsAt={bottle.writingEndsAt}
                onSaved={(saved) => setState({ kind: 'loaded', bottle: saved })}
            />
            <MemberList members={bottle.members} />
            {bottle.createdByMe && <InviteLink bottleId={bottle.id} />}
        </section>
    )
}
