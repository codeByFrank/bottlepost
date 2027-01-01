type KeepsakeProps = {
    hasEarlierRounds: boolean
}

// The browser turns the page into paper or a PDF; what it leaves out is decided in index.css ("print").
export default function Keepsake({ hasEarlierRounds }: Readonly<KeepsakeProps>) {
    return (
        <section className="keepsake" aria-labelledby="keepsake">
            <h3 id="keepsake">Keep it</h3>
            <p>
                Print this bottle, or choose “Save as PDF” in the print dialog.
                {hasEarlierRounds && ' Earlier rounds are included if you unfold them first.'}
            </p>
            <button type="button" onClick={() => window.print()}>Print or save as PDF</button>
        </section>
    )
}
