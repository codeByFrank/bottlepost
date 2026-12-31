type BackButtonProps = {
    onClick: () => void
}

/** Leads back to the list of bottles. */
export default function BackButton({ onClick }: Readonly<BackButtonProps>) {
    return (
        <button type="button" className="back" onClick={onClick}>
            <svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true" focusable="false">
                <path
                    d="M11.5 4.5 6 10l5.5 5.5"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2.2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                />
            </svg>
            My bottles
        </button>
    )
}
