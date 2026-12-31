import type { Round } from '../api/bottles'
import { formatDate } from '../format'
import { newestFirst } from '../rounds'
import EntryList from './EntryList'

type EarlierRoundsProps = {
    rounds: Round[]
}

// The rounds before the current one, for reading only. A native <details> element keeps it closed
// by default and makes it work with the keyboard without any extra code.
export default function EarlierRounds({ rounds }: Readonly<EarlierRoundsProps>) {
    if (rounds.length === 0) {
        return null
    }

    return (
        <details className="earlier">
            <summary>
                Earlier rounds <span className="earlier-count">({rounds.length})</span>
            </summary>
            {newestFirst(rounds).map((round) => (
                <EntryList
                    key={round.number}
                    entries={round.entries}
                    heading={`Round ${round.number}`}
                    headingId={`round-${round.number}`}
                    line={`Sealed on ${formatDate(round.writingEndsAt)} · opened on ${formatDate(round.opensAt)}`}
                    emptyText="Nobody wrote anything in this round."
                />
            ))}
        </details>
    )
}
