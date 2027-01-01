// A bottle's page has the address /?bottle=ID, the shore is /. The id is only a pointer, not an
// invitation: the server checks on every load whether the user is a member.
// A query parameter instead of a path, so the server needs no extra route for reloading the page.
const PARAMETER = 'bottle'

/** The id in the address, or null on the shore. It is not checked here; see isBottleId. */
export function bottleIdFromSearch(search: string): string | null {
    return new URLSearchParams(search).get(PARAMETER)
}

export function addressOf(bottleId: string | null): string {
    return bottleId === null ? '/' : `/?${new URLSearchParams({ [PARAMETER]: bottleId }).toString()}`
}
