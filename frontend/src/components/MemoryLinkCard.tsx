import type { MemoryLink } from '../api/bottles'
import { linkTarget } from '../memoryLink'

type MemoryLinkCardProps = {
    link: MemoryLink
}

// The memory link under an opened entry. It is only text and a plain link: no preview, icon or player,
// so nothing is requested from the other site before the reader decides to go there.
export default function MemoryLinkCard({ link }: Readonly<MemoryLinkCardProps>) {
    const target = linkTarget(link.url)

    return (
        <div className="link-card">
            <h5>{link.label ?? 'Memory link'}</h5>
            {link.note && <p className="link-note">{link.note}</p>}
            {target ? (
                <>
                    <p className="link-go">
                        <a className="button" href={target.href} target="_blank" rel="noopener noreferrer">
                            {target.action} <span aria-hidden="true">↗</span>
                            <span className="sr-only">
                                {link.label && `: ${link.label}`} (opens {target.host} in a new tab)
                            </span>
                        </a>
                        <span className="link-host">{target.host}</span>
                    </p>
                    {/* Only on paper and in the PDF, where nobody can press the button. */}
                    <a className="link-address" href={target.href}>{target.href}</a>
                    <p className="hint">This link may no longer work one day.{link.note && ' The note stays.'}</p>
                </>
            ) : (
                <p className="hint">This link cannot be opened.</p>
            )}
        </div>
    )
}
