import { useCallback, useEffect, useRef, useState } from 'react'
import { getBottle, type BottleDetail } from '../api/bottles'
import { getErrorMessage } from '../api/client'
import { formatDate, formatDateTime } from '../format'
import { withRound } from '../rounds'
import EarlierRounds from './EarlierRounds'
import EntryEditor from './EntryEditor'
import InviteLink from './InviteLink'
import MemberList from './MemberList'
import OpenedBottle from './OpenedBottle'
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
    const [thrownBack, setThrownBack] = useState(false)
    const noticeRef = useRef<HTMLParagraphElement>(null)

    // After throwing back, the page changes completely; the focus moves to the message that says so.
    useEffect(() => {
        if (thrownBack) {
            noticeRef.current?.focus()
        }
    }, [thrownBack])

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
        // Keyed by the bottle, not by the server time: marking a goal returns a new server time,
        // and that must not play the opening again.
        return (
            <OpenedBottle
                key={bottle.id}
                bottle={bottle}
                backButton={<BackButton onClick={onClose} />}
                onChange={(changed) => setState({ kind: 'loaded', bottle: changed })}
                onThrownBack={(next) => {
                    setState({ kind: 'loaded', bottle: next })
                    setThrownBack(true)
                }}
            />
        )
    }

    return (
        <section className="card bottle-page" aria-labelledby="bottle-detail">
            <BackButton onClick={onClose} />
            <header className="page-head">
                <p className="eyebrow">{withRound(bottle.round, 'Open for writing')}</p>
                <h2 id="bottle-detail">{bottle.title}</h2>
                {thrownBack && (
                    <p ref={noticeRef} tabIndex={-1} role="status" className="thrown-back">
                        The bottle is back on the beach. Round {bottle.round} is open for writing.
                    </p>
                )}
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
                initialGoals={(bottle.goals ?? []).map((goal) => goal.text)}
                sealsAt={bottle.writingEndsAt}
                onSaved={(saved) => setState({ kind: 'loaded', bottle: saved })}
            />
            <MemberList members={bottle.members} />
            {bottle.createdByMe && <InviteLink bottleId={bottle.id} />}
            <EarlierRounds rounds={bottle.earlierRounds} />
        </section>
    )
}
