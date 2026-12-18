import type { CSSProperties } from 'react'
import type { Bottle as BottleData } from '../api/bottles'
import { bottleStatus } from '../bottleStatus'
import { seaLayout, seaSummary } from '../sea'
import Bottle from './Bottle'

type BottleSeaProps = {
    bottles: BottleData[]
    onSelect: (bottleId: string) => void
}

type ZoneProps = {
    id: string
    title: string
    bottles: BottleData[]
    onSelect: (bottleId: string) => void
}

function Zone({ id, title, bottles, onSelect }: Readonly<ZoneProps>) {
    if (bottles.length === 0) {
        return null
    }
    return (
        <div className={`sea-zone sea-zone-${id}`}>
            <h3 className="sea-zone-title" id={`sea-${id}`}>{title}</h3>
            <ul className="sea-row" aria-labelledby={`sea-${id}`}>
                {bottles.map((bottle, index) => {
                    const status = bottleStatus(bottle)
                    return (
                        <li key={bottle.id} style={{ '--i': index } as CSSProperties}>
                            <button type="button" className="sea-bottle" onClick={() => onSelect(bottle.id)}>
                                <Bottle look={status.look} moving={bottle.state === 'SEALED'} />
                                <span className="sea-bottle-title">{bottle.title}</span>
                                <span className="sea-bottle-line">
                                    <span className="sr-only">. {status.tag}, </span>
                                    {status.line}
                                </span>
                            </button>
                        </li>
                    )
                })}
            </ul>
        </div>
    )
}

// All bottles on one coast: sealed ones float at sea, the later they open the farther out;
// opened ones glow on the shore; bottles still open for writing stand on the beach.
export default function BottleSea({ bottles, onSelect }: Readonly<BottleSeaProps>) {
    const layout = seaLayout(bottles)

    return (
        <div className="sea-scene">
            <p className="sr-only">{seaSummary(layout)}</p>
            <div className="sea-sky" aria-hidden="true">
                <span className="sea-sun" />
            </div>
            <div className="sea-water">
                <svg className="sea-wave" viewBox="0 0 390 30" preserveAspectRatio="none" aria-hidden="true" focusable="false">
                    <path d="M0 14q24-10 48 0t48 0 48 0 48 0 48 0 48 0 48 0 48 0 48 0V30H0Z" />
                </svg>
                {layout.atSea.length > 0 ? (
                    <Zone id="at-sea" title="At sea · the nearest opens first" bottles={layout.atSea} onSelect={onSelect} />
                ) : (
                    <p className="sea-empty">No bottle at sea right now.</p>
                )}
            </div>
            <div className="sea-sand">
                <svg className="sea-surf" viewBox="0 0 390 24" preserveAspectRatio="none" aria-hidden="true" focusable="false">
                    <path className="sea-surf-water" d="M0 0H390V10C330 22 262 20 196 12S62 2 0 12Z" />
                    <path className="sea-surf-foam" d="M0 12C62 2 130 4 196 12S330 22 390 10" />
                </svg>
                <Zone id="landed" title="On the shore · opened" bottles={layout.landed} onSelect={onSelect} />
                <Zone id="beach" title="On the beach · open for writing" bottles={layout.onBeach} onSelect={onSelect} />
            </div>
        </div>
    )
}
