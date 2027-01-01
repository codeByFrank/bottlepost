import type { CSSProperties, ReactNode } from 'react'
import type { BottleDetail } from '../api/bottles'
import { formatRemaining, shoreProgress, useServerNow } from '../countdown'
import { formatDate } from '../format'
import { withRound } from '../rounds'
import AddToCalendar from './AddToCalendar'
import Bottle from './Bottle'
import EarlierRounds from './EarlierRounds'
import MemberList from './MemberList'

type SealedBottleProps = {
    bottle: BottleDetail
    backButton: ReactNode
    onOpened: () => void
}

// A sealed bottle drifts on the sea. The closer the opening date, the closer it is to the shore.
export default function SealedBottle({ bottle, backButton, onOpened }: Readonly<SealedBottleProps>) {
    const now = useServerNow(bottle.serverTime, bottle.opensAt, onOpened)
    const progress = shoreProgress(bottle.writingEndsAt, bottle.opensAt, now)

    return (
        <section className="card bottle-page bottle-page-sealed" aria-labelledby="bottle-detail">
            <div className="sealed-sky">
                {backButton}
                <p className="eyebrow">{withRound(bottle.round, 'Sealed')}</p>
                <h2 id="bottle-detail">{bottle.title}</h2>
                <p className="sealed-label">Opens in</p>
                <p className="countdown">{formatRemaining(Date.parse(bottle.opensAt) - now)}</p>
                <p className="sealed-on">on {formatDate(bottle.opensAt)}</p>
                <AddToCalendar bottle={bottle} />
            </div>
            <div className="sealed-water">
                <svg className="sealed-wave" viewBox="0 0 390 30" preserveAspectRatio="none" aria-hidden="true" focusable="false">
                    <path d="M0 14q24-10 48 0t48 0 48 0 48 0 48 0 48 0 48 0 48 0 48 0V30H0Z" />
                </svg>
                <div className="sealed-bottle">
                    <Bottle look="sealed" moving />
                </div>
                <p className="secret">Until then nobody can read the entries. Not even you.</p>
                <div className="journey" style={{ '--progress': `${progress}%` } as CSSProperties}>
                    <p className="journey-text">{progress}% of the way to shore</p>
                    <div className="journey-track" aria-hidden="true">
                        <span className="journey-line" />
                        <span className="journey-done" />
                        <span className="journey-shore" />
                        <span className="journey-bottle">
                            <Bottle look="sealed" />
                        </span>
                    </div>
                    <div className="journey-ends">
                        <span>Sealed {formatDate(bottle.writingEndsAt)}</span>
                        <span>Opens {formatDate(bottle.opensAt)}</span>
                    </div>
                </div>
                <MemberList members={bottle.members} />
                <EarlierRounds rounds={bottle.earlierRounds} />
            </div>
        </section>
    )
}
