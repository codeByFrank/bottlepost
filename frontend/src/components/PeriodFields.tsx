import type { ReactNode } from 'react'
import { WRITING_PERIODS, type WritingPeriod } from '../api/bottles'
import { formatDateTime } from '../format'
import { browserTimeZone, firstOpeningDay, sealingMoment, startOfDayInBrowserTimeZone } from '../rounds'

type PeriodFieldsProps = {
    /** Makes the ids and the radio group name unique when two forms are on one page. */
    idPrefix: string
    writingPeriod: WritingPeriod
    onWritingPeriodChange: (writingPeriod: WritingPeriod) => void
    openingDate: string
    onOpeningDateChange: (openingDate: string) => void
    help: ReactNode
    fieldErrors: Record<string, string>
}

// The two dates of a round: how long it is open for writing and when it opens.
export default function PeriodFields({
    idPrefix,
    writingPeriod,
    onWritingPeriodChange,
    openingDate,
    onOpeningDateChange,
    help,
    fieldErrors,
}: Readonly<PeriodFieldsProps>) {
    const openingDateId = `${idPrefix}openingDate`

    return (
        <>
            <fieldset className="field">
                <legend>Open for writing</legend>
                <div className="chips">
                    {WRITING_PERIODS.map((period) => (
                        <label key={period.value} className="chip">
                            <input
                                type="radio"
                                name={`${idPrefix}writingPeriod`}
                                value={period.value}
                                checked={writingPeriod === period.value}
                                onChange={() => onWritingPeriodChange(period.value)}
                            />
                            <span>{period.label}</span>
                        </label>
                    ))}
                </div>
                <p className="help">{help}</p>
                {fieldErrors.writingPeriod && <p role="alert">{fieldErrors.writingPeriod}</p>}
            </fieldset>

            <div className="field">
                <label htmlFor={openingDateId}>Opening date</label>
                <input
                    id={openingDateId}
                    type="date"
                    min={firstOpeningDay(writingPeriod)}
                    value={openingDate}
                    onChange={(event) => onOpeningDateChange(event.target.value)}
                />
                {fieldErrors.opensAt && <p role="alert">{fieldErrors.opensAt}</p>}
            </div>

            <div className="timeline">
                <dl>
                    <div>
                        <dt>Sealed</dt>
                        <dd>{formatDateTime(sealingMoment(writingPeriod).toISOString())}</dd>
                    </div>
                    <div>
                        <dt>Opens</dt>
                        <dd>
                            {openingDate
                                ? formatDateTime(startOfDayInBrowserTimeZone(openingDate))
                                : 'Choose an opening date'}
                        </dd>
                    </div>
                </dl>
                <p className="timeline-zone">Your local time ({browserTimeZone()})</p>
            </div>
        </>
    )
}
