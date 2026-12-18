export function formatDate(isoDate: string): string {
    return new Date(isoDate).toLocaleDateString()
}

export function formatDateTime(isoDate: string): string {
    return new Date(isoDate).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' })
}
