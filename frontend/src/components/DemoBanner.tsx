import { useEffect, useState } from 'react'
import { getDemoOffset, moveClockForward, resetClock, type DemoStep } from '../api/demo'
import { getErrorMessage } from '../api/client'

type DemoBannerProps = {
    onTimeChanged: () => void
}

function describeOffset(offsetSeconds: number): string {
    const days = Math.round(offsetSeconds / 86_400)
    if (days === 0) {
        return 'Time is not moved.'
    }
    return `Time moved forward by ${days} ${days === 1 ? 'day' : 'days'}.`
}

export default function DemoBanner({ onTimeChanged }: Readonly<DemoBannerProps>) {
    const [offset, setOffset] = useState<number | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [busy, setBusy] = useState(false)

    useEffect(() => {
        void getDemoOffset()
            .then(setOffset)
            .catch((caught: unknown) => setError(getErrorMessage(caught)))
    }, [])

    async function change(action: () => Promise<number>) {
        setBusy(true)
        setError(null)
        try {
            setOffset(await action())
            onTimeChanged()
        } catch (caught) {
            setError(getErrorMessage(caught))
        } finally {
            setBusy(false)
        }
    }

    if (offset === null && error === null) {
        return null
    }

    return (
        <aside className="card demo-banner" role="status" aria-label="Demo mode">
            <strong>Demo mode: </strong>
            {offset !== null && describeOffset(offset)}{' '}
            {(['ONE_DAY', 'ONE_WEEK'] as DemoStep[]).map((step) => (
                <button key={step} type="button" disabled={busy} onClick={() => void change(() => moveClockForward(step))}>
                    {step === 'ONE_DAY' ? '+1 day' : '+1 week'}
                </button>
            ))}{' '}
            <button type="button" disabled={busy} onClick={() => void change(resetClock)}>Reset</button>
            {error && <span role="alert"> {error}</span>}
        </aside>
    )
}
