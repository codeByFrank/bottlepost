import type { Entry } from '../api/bottles'

type EntryListProps = {
    entries: Entry[]
}

export default function EntryList({ entries }: Readonly<EntryListProps>) {
    if (entries.length === 0) {
        return <p>Nobody wrote anything into this bottle.</p>
    }

    return (
        <section aria-labelledby="entries">
            <h3 id="entries">What you wrote</h3>
            {entries.map((entry, index) => (
                <article key={`${index}-${entry.authorName}`}>
                    <h4>
                        {entry.authorName}
                        {entry.mine && ' (you)'}
                    </h4>
                    <blockquote style={{ whiteSpace: 'pre-wrap' }}>{entry.text}</blockquote>
                </article>
            ))}
        </section>
    )
}
