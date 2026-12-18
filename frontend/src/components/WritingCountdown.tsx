import { formatRemaining, useServerNow } from '../countdown'

type WritingCountdownProps = {
    serverTime: string
    writingEndsAt: string
    onReached: () => void
}

export default function WritingCountdown({ serverTime, writingEndsAt, onReached }: Readonly<WritingCountdownProps>) {
    const now = useServerNow(serverTime, writingEndsAt, onReached)

    return (
        <p className="countdown-line">
            <strong>{formatRemaining(Date.parse(writingEndsAt) - now)}</strong> left to write
        </p>
    )
}
