export function formatDate(isoDate: string): string {
    return new Date(isoDate).toLocaleDateString()
}

/** A day as yyyy-mm-dd in the browser's time zone. */
export function localDay(date: Date): string {
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    return `${date.getFullYear()}-${month}-${day}`
}

export function formatDateTime(isoDate: string): string {
    return new Date(isoDate).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' })
}
