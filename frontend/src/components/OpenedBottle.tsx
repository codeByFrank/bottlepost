import { useEffect, useState, type CSSProperties, type ReactNode } from 'react'
import { markGoal, type BottleDetail } from '../api/bottles'
import { formatDate } from '../format'
import { firstPhase, MAX_FLYING_NOTES, openingSchedule, type OpeningPhase } from '../opening'
import { withRound } from '../rounds'
import { timeSpan } from '../timeSpan'
import Bottle from './Bottle'
import EarlierRounds from './EarlierRounds'
import EntryList from './EntryList'
import Keepsake from './Keepsake'
import MemberList from './MemberList'
import ThrowBackForm from './ThrowBackForm'

type OpenedBottleProps = {
    bottle: BottleDetail
    backButton: ReactNode
    onChange: (bottle: BottleDetail) => void
    onThrownBack: (bottle: BottleDetail) => void
}

// Where the little rolls fly: sideways (dx), how high (up) and how much they turn (rot).
const FLIGHTS = [
    { dx: '-120px', up: '-170px', rot: '-200deg' },
    { dx: '110px', up: '-200px', rot: '220deg' },
    { dx: '-60px', up: '-220px', rot: '-140deg' },
    { dx: '150px', up: '-130px', rot: '260deg' },
    { dx: '-150px', up: '-120px', rot: '-240deg' },
]

function prefersReducedMotion(): boolean {
    return window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false
}

// The opening moment. The entries are in the page from the start, so screen readers can read them
// at once; the animation only hides them visually until they unroll. Nothing is stored in the browser.
export default function OpenedBottle({ bottle, backButton, onChange, onThrownBack }: Readonly<OpenedBottleProps>) {
    const entries = bottle.entries ?? []
    const [reducedMotion] = useState(prefersReducedMotion)
    const [phase, setPhase] = useState<OpeningPhase>(() => firstPhase(reducedMotion))
    const [skipped, setSkipped] = useState(reducedMotion)

    useEffect(() => {
        if (skipped) {
            return
        }
        const timers = openingSchedule(entries.length)
            .filter((step) => step.at > 0)
            .map((step) => window.setTimeout(() => setPhase(step.phase), step.at))
        return () => timers.forEach((timer) => window.clearTimeout(timer))
    }, [entries.length, skipped])

    async function mark(position: number, reached: boolean) {
        onChange(await markGoal(bottle.id, position, reached))
    }

    function skip() {
        setSkipped(true)
        setPhase('read')
    }

    return (
        <section
            className="card bottle-page bottle-page-opened opening"
            data-phase={phase}
            data-instant={skipped ? '' : undefined}
            aria-labelledby="bottle-detail"
        >
            {backButton}
            <header className="page-head page-head-centered">
                <p className="eyebrow">{withRound(bottle.round, `Opened on ${formatDate(bottle.opensAt)}`)}</p>
                <h2 id="bottle-detail">{bottle.title}</h2>
                <p className="page-line">
                    Sealed for {timeSpan(bottle.writingEndsAt, bottle.opensAt)}, since {formatDate(bottle.writingEndsAt)}
                </p>
            </header>

            <div className="open-stage" aria-hidden="true">
                <div className="open-glow" />
                <div className="open-ground" />
                <div className="open-bottlewrap">
                    <div className="open-bottle">
                        <Bottle look="opening" />
                    </div>
                    <svg className="open-cork" viewBox="0 0 60 140" focusable="false">
                        <g className="b-cork">
                            <rect x="24.5" y="3" width="11" height="15" rx="2.5" />
                            <path className="b-grain" d="M27 8h6M27 12h6" />
                        </g>
                    </svg>
                    <svg className="open-burst" viewBox="0 0 60 140" focusable="false">
                        <path d="M30 -6v-9M19 -3l-5-8M41 -3l5-8M10 4l-8-5M50 4l8-5M5 14l-9-1M55 14l9-1" />
                    </svg>
                </div>
                {FLIGHTS.slice(0, Math.min(entries.length, MAX_FLYING_NOTES)).map((flight, index) => (
                    <span
                        key={flight.dx}
                        className="flying-note"
                        style={
                            { '--i': index, '--dx': flight.dx, '--up': flight.up, '--rot': flight.rot } as CSSProperties
                        }
                    />
                ))}
            </div>

            {phase !== 'read' && (
                <p className="open-skip">
                    <button type="button" onClick={skip}>Skip</button>
                </p>
            )}

            <EntryList entries={entries} onMark={mark} />
            <MemberList members={bottle.members} />
            {/* Shown once the opening moment is over, so nothing distracts from the entries. */}
            {phase === 'read' && (
                <>
                    <Keepsake hasEarlierRounds={bottle.earlierRounds.length > 0} />
                    <EarlierRounds rounds={bottle.earlierRounds} />
                    {bottle.createdByMe && (
                        <ThrowBackForm bottleId={bottle.id} round={bottle.round} onThrownBack={onThrownBack} />
                    )}
                </>
            )}
        </section>
    )
}
