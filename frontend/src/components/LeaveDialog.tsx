import { useEffect, useRef } from 'react'

type LeaveDialogProps = {
    onStay: () => void
    onLeave: () => void
}

/** Asks before something the user has written would be lost. Escape means "keep writing". */
export default function LeaveDialog({ onStay, onLeave }: Readonly<LeaveDialogProps>) {
    const ref = useRef<HTMLDialogElement>(null)

    // showModal keeps the focus inside, starts at the first button, and gives the focus back when it closes.
    useEffect(() => {
        if (!ref.current?.open) {
            ref.current?.showModal()
        }
    }, [])

    return (
        <dialog ref={ref} className="leave-dialog" aria-labelledby="leave" aria-describedby="leave-text" onClose={onStay}>
            <h2 id="leave">Leave without saving?</h2>
            <p id="leave-text">What you have written here is not in the bottle yet. If you leave now, it is gone.</p>
            <div className="leave-actions">
                <button type="button" onClick={() => ref.current?.close()}>Keep writing</button>
                <button type="button" onClick={onLeave}>Leave without saving</button>
            </div>
        </dialog>
    )
}
