import { useState } from 'react'
import { firstPromptIndex, nextPromptIndex, PROMPTS } from '../prompts'

// A question above the entry that helps to start writing. "Shuffle" shows another one;
// screen readers hear the new prompt because it is in a polite live region.
export default function WritingPrompt() {
    const [index, setIndex] = useState(() => firstPromptIndex(Math.random()))

    return (
        <div className="prompt-row">
            <div>
                <p className="prompt-label">A place to start</p>
                <p className="prompt" aria-live="polite">{PROMPTS[index]}</p>
            </div>
            <button
                type="button"
                className="shuffle"
                onClick={() => setIndex((current) => nextPromptIndex(current, Math.random()))}
            >
                <svg viewBox="0 0 20 20" width="16" height="16" aria-hidden="true" focusable="false">
                    <path
                        d="M3 6h3c4 0 4 8 8 8h3M3 14h3c1.2 0 2-.7 2.7-1.7M17 6h-3c-1.2 0-2 .7-2.7 1.7M15 3.8 17.2 6 15 8.2M15 11.8l2.2 2.2-2.2 2.2"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="1.7"
                        strokeLinecap="round"
                        strokeLinejoin="round"
                    />
                </svg>
                Shuffle
            </button>
        </div>
    )
}
