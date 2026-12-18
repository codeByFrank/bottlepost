// 'opening' is the sealed bottle without its cork: in the opening moment the cork is drawn on its own.
export type BottleLook = 'empty' | 'notes' | 'sealed' | 'glowing' | 'opening'

type BottleProps = {
    look: BottleLook
    // A sealed bottle bobs as if on the water. Off by default, so lists stay calm.
    moving?: boolean
    className?: string
}

// The bottle drawing of the design prototype (viewBox 60 × 140). It is decoration only:
// every state it shows is also written out as text next to it.
export default function Bottle({ look, moving = false, className }: Readonly<BottleProps>) {
    const hasNote = look === 'notes' || look === 'sealed' || look === 'opening'
    const hasCork = look === 'sealed' || look === 'glowing'
    const classes = ['bottle-icon', `bottle-${look}`, moving ? 'bottle-moving' : '', className ?? '']
        .filter(Boolean)
        .join(' ')

    return (
        <svg className={classes} viewBox="0 0 60 140" aria-hidden="true" focusable="false">
            {hasNote && (
                <g className="b-note" transform="rotate(-8 30 98)">
                    <rect x="22" y="76" width="16" height="44" rx="5" />
                    <path className="b-note-edge" d="M24.5 80q6 3.4 11.6-1.4" />
                    <rect className="b-ribbon" x="21.5" y="95" width="17" height="4.5" />
                </g>
            )}
            {hasCork && (
                <g className="b-cork">
                    <rect x="24.5" y="3" width="11" height="15" rx="2.5" />
                    <path className="b-grain" d="M27 8h6M27 12h6" />
                </g>
            )}
            <path
                className="b-glass"
                d="M24 21V40C24 51 9 55 9 70V121a11 11 0 0 0 11 11H40a11 11 0 0 0 11-11V70C51 55 36 51 36 40V21Z"
            />
            <path className="b-shine" d="M16 74V110" />
            <rect className="b-lip" x="21" y="15" width="18" height="7" rx="3.5" />
            {(look === 'sealed' || look === 'opening') && (
                <path
                    className="b-seal"
                    d="M20.5 14.5h19v5.5q0 2.5-3 2.5q-.8 5-2.6 0h-6.4q-1.4 6.5-3.2 0q-3.8.2-3.8-2.5Z"
                />
            )}
        </svg>
    )
}
