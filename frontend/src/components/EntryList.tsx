import type { CSSProperties } from 'react'
import type { Entry } from '../api/bottles'

type EntryListProps = {
    entries: Entry[]
}

// Notes lie slightly crooked, like paper on sand. The tilt only depends on the position.
const TILTS = ['-0.6deg', '0.5deg', '-0.3deg', '0.7deg']

export default function EntryList({ entries }: Readonly<EntryListProps>) {
    return (
        <section className="entries" aria-labelledby="entries">
            <h3 id="entries">What you wrote</h3>
            {entries.length === 0 ? (
                <p>Nobody wrote anything into this bottle.</p>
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
                        </li>
                    ))}
                </ol>
            )}
        </section>
    )
}
