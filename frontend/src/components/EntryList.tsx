import { useState, type CSSProperties } from 'react'
import type { Entry, Goal } from '../api/bottles'
import { getErrorMessage } from '../api/client'
import { stampLabel, tallyText } from '../goals'
import MemoryLinkCard from './MemoryLinkCard'

type EntryListProps = {
    entries: Entry[]
    /**
     * Marks one of the user's own goals. Only the author can mark their goals.
     * Without it the list is read-only, as for an earlier round.
     */
    onMark?: (position: number, reached: boolean) => Promise<void>
    /** The heading and its id; the id must be unique on the page. */
    heading?: string
    headingId?: string
    /** A short line under the heading, e.g. the dates of an earlier round. */
    line?: string
    emptyText?: string
}

// Notes lie slightly crooked, like paper on sand. The tilt only depends on the position.
const TILTS = ['-0.6deg', '0.5deg', '-0.3deg', '0.7deg']

function stampClass(reached: boolean | undefined): string {
    return reached === true ? 'stamp is-done' : 'stamp is-not'
}

export default function EntryList({
    entries,
    onMark,
    heading = 'What you wrote',
    headingId = 'entries',
    line,
    emptyText = 'Nobody wrote anything into this bottle.',
}: Readonly<EntryListProps>) {
    return (
        <section className="entries" aria-labelledby={headingId}>
            <h3 id={headingId}>{heading}</h3>
            {line && <p className="entries-line">{line}</p>}
            {entries.length === 0 ? (
                <p>{emptyText}</p>
            ) : (
                <ol className="notes">
                    {entries.map((entry, index) => (
                        <li
                            key={`${index}-${entry.authorName}`}
                            className="note"
                            style={{ '--tilt': TILTS[index % TILTS.length], '--i': index } as CSSProperties}
                        >
                            <h4>
                                {entry.authorName}
                                {entry.mine && <span className="you">You</span>}
                            </h4>
                            <p className="note-text">{entry.text}</p>
                            {entry.link && <MemoryLinkCard link={entry.link} />}
                            <Goals entry={entry} onMark={onMark} />
                        </li>
                    ))}
                </ol>
            )}
        </section>
    )
}

type GoalsProps = {
    entry: Entry
    onMark?: (position: number, reached: boolean) => Promise<void>
}

function Goals({ entry, onMark }: Readonly<GoalsProps>) {
    const [pending, setPending] = useState<number | null>(null)
    const [lastMarked, setLastMarked] = useState<number | null>(null)
    const [error, setError] = useState<string | null>(null)
    const goals = entry.goals ?? []
    const canMark = entry.mine && onMark !== undefined

    if (goals.length === 0) {
        return (
            <p className="no-goals">
                {entry.mine ? 'You set no goals for this bottle.' : `${entry.authorName} set no goals for this bottle.`}
            </p>
        )
    }

    async function toggle(goal: Goal) {
        // The button stays focusable while saving (aria-disabled, not disabled), so a keyboard
        // user keeps their place; a second press in the meantime is ignored.
        if (pending !== null || onMark === undefined) {
            return
        }
        setPending(goal.position)
        setError(null)
        try {
            await onMark(goal.position, goal.reached !== true)
            setLastMarked(goal.position)
        } catch (caught) {
            setError(getErrorMessage(caught))
        } finally {
            setPending(null)
        }
    }

    return (
        <div className="goals">
            <h5>{entry.mine ? 'Your goals' : `${entry.authorName}’s goals`}</h5>
            <ul className="goal-rows">
                {goals.map((goal) => (
                    <li key={goal.position}>
                        <span>{goal.text}</span>
                        {canMark ? (
                            <button
                                type="button"
                                className={stampClass(goal.reached)}
                                data-thud={lastMarked === goal.position ? '' : undefined}
                                aria-label={`Reached: ${goal.text}`}
                                aria-pressed={goal.reached === true}
                                aria-disabled={pending !== null}
                                onClick={() => void toggle(goal)}
                            >
                                {pending === goal.position ? 'Saving …' : stampLabel(goal.reached)}
                            </button>
                        ) : (
                            <span className={stampClass(goal.reached)}>{stampLabel(goal.reached)}</span>
                        )}
                    </li>
                ))}
            </ul>
            <p className="tally" role={canMark ? 'status' : undefined}>
                <span>{tallyText(goals)}</span>
                <span className="pips" aria-hidden="true">
                    {goals.map((goal) => (
                        <i key={goal.position} className={goal.reached === true ? 'on' : undefined} />
                    ))}
                </span>
            </p>
            {error && <p role="alert">{error}</p>}
            {canMark && <p className="hint">Tap a stamp to change it. Only you can mark your own goals.</p>}
        </div>
    )
}
