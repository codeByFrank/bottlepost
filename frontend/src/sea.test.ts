import { describe, expect, it } from 'vitest'
import type { Bottle, BottleState } from './api/bottles'
import { seaLayout, seaSummary } from './sea'

function bottle(title: string, state: BottleState, opensAt: string, writingEndsAt = '2026-01-01T00:00:00Z'): Bottle {
    return { id: title, title, round: 1, state, opensAt, writingEndsAt }
}

describe('seaLayout', () => {
    it('puts every bottle in the zone of its state', () => {
        const layout = seaLayout([
            bottle('Writing', 'WRITING', '2030-01-01T00:00:00Z'),
            bottle('Sealed', 'SEALED', '2030-01-01T00:00:00Z'),
            bottle('Opened', 'OPENED', '2025-01-01T00:00:00Z'),
        ])

        expect(layout.onBeach.map((b) => b.title)).toEqual(['Writing'])
        expect(layout.atSea.map((b) => b.title)).toEqual(['Sealed'])
        expect(layout.landed.map((b) => b.title)).toEqual(['Opened'])
    })

    it('lets the bottle that opens last float farthest out', () => {
        const layout = seaLayout([
            bottle('Soon', 'SEALED', '2027-01-01T00:00:00Z'),
            bottle('Far', 'SEALED', '2035-01-01T00:00:00Z'),
            bottle('Middle', 'SEALED', '2030-01-01T00:00:00Z'),
        ])

        expect(layout.atSea.map((b) => b.title)).toEqual(['Far', 'Middle', 'Soon'])
    })

    it('orders the beach by the end of the writing period and the shore by the newest opening', () => {
        const layout = seaLayout([
            bottle('Later', 'WRITING', '2030-01-01T00:00:00Z', '2027-02-01T00:00:00Z'),
            bottle('Earlier', 'WRITING', '2030-01-01T00:00:00Z', '2027-01-01T00:00:00Z'),
            bottle('Old', 'OPENED', '2024-01-01T00:00:00Z'),
            bottle('New', 'OPENED', '2026-01-01T00:00:00Z'),
        ])

        expect(layout.onBeach.map((b) => b.title)).toEqual(['Earlier', 'Later'])
        expect(layout.landed.map((b) => b.title)).toEqual(['New', 'Old'])
    })

    it('keeps the order stable for bottles with the same date', () => {
        const layout = seaLayout([
            bottle('B', 'SEALED', '2030-01-01T00:00:00Z'),
            bottle('A', 'SEALED', '2030-01-01T00:00:00Z'),
        ])

        expect(layout.atSea.map((b) => b.title)).toEqual(['A', 'B'])
    })
})

describe('seaSummary', () => {
    it('names only the zones that have bottles', () => {
        const layout = seaLayout([
            bottle('One', 'SEALED', '2030-01-01T00:00:00Z'),
            bottle('Two', 'SEALED', '2031-01-01T00:00:00Z'),
            bottle('Three', 'OPENED', '2025-01-01T00:00:00Z'),
        ])

        expect(seaSummary(layout)).toBe(
            '2 bottles sealed at sea, the closer to the shore the sooner it opens; 1 bottle opened on the shore.',
        )
    })
})
