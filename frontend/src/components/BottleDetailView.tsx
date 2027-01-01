import { useCallback, useEffect, useRef, useState } from 'react'
import { getBottle, isBottleId, type BottleDetail } from '../api/bottles'
import { getErrorMessage, isNotFound } from '../api/client'
import { formatDate, formatDateTime } from '../format'
import { withRound } from '../rounds'
import type { UnsavedEntry } from '../unsaved'
import AddToCalendar from './AddToCalendar'
import BackButton from './BackButton'
import EarlierRounds from './EarlierRounds'
import EntryEditor from './EntryEditor'
import InviteLink from './InviteLink'
import MemberList from './MemberList'
import OpenedBottle from './OpenedBottle'
import SealedBottle from './SealedBottle'
import TooLate from './TooLate'
import WritingCountdown from './WritingCountdown'

type BottleDetailViewProps = {
    bottleId: string
    onClose: () => void
    /** True right after the user created this bottle: the page then starts with the invite link. */
    justCreated?: boolean
    /** Changes when the demo clock was moved; the bottle is then loaded again. */
    refreshKey: number
    /** True while the entry has changes that are not saved. */
    onUnsavedChange: (unsaved: boolean) => void
}

type State =
    | { kind: 'loading' }
    | { kind: 'loaded'; bottle: BottleDetail }
    | { kind: 'error'; message: string }

// The server answers the same for a bottle that does not exist and for one the user is not a member of,
// so the page cannot tell them apart either.
const NOT_FOUND = 'There is no bottle here, or you are not a member of it. To join a bottle, you need its invite link.'

export default function BottleDetailView({
    bottleId,
    onClose,
    justCreated = false,
    refreshKey,
    onUnsavedChange,
}: Readonly<BottleDetailViewProps>) {
    const [state, setState] = useState<State>({ kind: 'loading' })
    const [thrownBack, setThrownBack] = useState(false)
    const noticeRef = useRef<HTMLParagraphElement>(null)
    const [unsavedEntry, setUnsavedEntry] = useState<UnsavedEntry | null>(null)
    // The same as above, for the answer of a request that started earlier.
    const hasUnsaved = useRef(false)

    const keepUnsaved = useCallback((unsaved: UnsavedEntry | null) => {
        hasUnsaved.current = unsaved !== null
        setUnsavedEntry(unsaved)
    }, [])

    const loaded = state.kind === 'loaded'

    // After creating or throwing back, the page is new to the user; the focus moves to the message that says so.
    useEffect(() => {
        if (loaded && (thrownBack || justCreated)) {
            noticeRef.current?.focus()
        }
    }, [loaded, thrownBack, justCreated])

    // Loads the bottle; also called when a countdown runs out, because only the server decides the new state.
    const load = useCallback(() => {
        void getBottle(bottleId)
            .then((bottle) => setState({ kind: 'loaded', bottle }))
            .catch((error: unknown) => {
                if (hasUnsaved.current) {
                    // An error page would throw the text away. The form stays, and saving explains the problem.
                    return
                }
                const notFound = !isBottleId(bottleId) || isNotFound(error)
                setState({ kind: 'error', message: notFound ? NOT_FOUND : getErrorMessage(error) })
            })
    }, [bottleId])

    useEffect(load, [load, refreshKey])

    const unsaved = unsavedEntry !== null && state.kind === 'loaded' && state.bottle.state === 'WRITING'

    useEffect(() => {
        onUnsavedChange(unsaved)
        return () => onUnsavedChange(false)
    }, [unsaved, onUnsavedChange])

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

    if (bottle.state !== 'WRITING' && unsavedEntry) {
        return (
            <TooLate
                unsaved={unsavedEntry}
                hasWritten={bottle.members.some((member) => member.me && member.hasWritten)}
                onContinue={() => keepUnsaved(null)}
            />
        )
    }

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

    let notice: string | null = null
    if (thrownBack) {
        notice = `The bottle is back on the beach. Round ${bottle.round} is open for writing.`
    } else if (justCreated) {
        notice = 'Your bottle is ready. Invite your group with the link below.'
    }
    // Right after creating, inviting comes first; later the link sits at the end of the page.
    const inviteFirst = justCreated && bottle.createdByMe

    return (
        <section className="card bottle-page" aria-labelledby="bottle-detail">
            <BackButton onClick={onClose} />
            <header className="page-head">
                <p className="eyebrow">{withRound(bottle.round, 'Open for writing')}</p>
                <h2 id="bottle-detail">{bottle.title}</h2>
                {notice && (
                    <p ref={noticeRef} tabIndex={-1} role="status" className="page-notice">
                        {notice}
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
                <AddToCalendar bottle={bottle} />
            </header>
            {inviteFirst && <InviteLink bottleId={bottle.id} />}
            <EntryEditor
                bottleId={bottle.id}
                initialText={bottle.text ?? ''}
                initialGoals={(bottle.goals ?? []).map((goal) => goal.text)}
                initialLink={bottle.link}
                sealsAt={bottle.writingEndsAt}
                onSaved={(saved) => setState({ kind: 'loaded', bottle: saved })}
                onUnsavedChange={keepUnsaved}
                onTooLate={load}
            />
            <MemberList members={bottle.members} />
            {bottle.createdByMe && !inviteFirst && <InviteLink bottleId={bottle.id} />}
            <EarlierRounds rounds={bottle.earlierRounds} />
        </section>
    )
}
