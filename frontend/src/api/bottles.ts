import { api } from './client'

// Bottle ids are UUIDs. Only an id that consists of hex digits and hyphens and has the UUID shape
// is put into a request path, so a broken or manipulated id can never point at another endpoint.
const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/

export function isBottleId(id: string): boolean {
    return UUID_PATTERN.test(id.toLowerCase())
}

function bottlePath(id: string): string {
    const safeId = id.toLowerCase().replace(/[^0-9a-f-]/g, '')
    if (!UUID_PATTERN.test(safeId)) {
        throw new Error('Invalid bottle id.')
    }
    return `/bottles/${safeId}`
}

export type BottleState = 'WRITING' | 'SEALED' | 'OPENED'

export type WritingPeriod = 'ONE_DAY' | 'ONE_WEEK' | 'TWO_WEEKS' | 'THREE_WEEKS' | 'FOUR_WEEKS'

export const WRITING_PERIODS: ReadonlyArray<{ value: WritingPeriod; label: string; days: number }> = [
    { value: 'ONE_DAY', label: '1 day', days: 1 },
    { value: 'ONE_WEEK', label: '1 week', days: 7 },
    { value: 'TWO_WEEKS', label: '2 weeks', days: 14 },
    { value: 'THREE_WEEKS', label: '3 weeks', days: 21 },
    { value: 'FOUR_WEEKS', label: '4 weeks', days: 28 },
]

export type Bottle = {
    id: string
    title: string
    /** The number of the current round; 1 until the bottle is thrown back for the first time. */
    round: number
    writingEndsAt: string
    opensAt: string
    state: BottleState
}

export type Member = {
    displayName: string
    me: boolean
    hasWritten: boolean
}

/** A goal in an entry. {@code reached} is missing until the author has marked it after the opening. */
export type Goal = {
    position: number
    text: string
    reached?: boolean
}

/** The link an author put into the bottle with their entry. Label and note can be missing. */
export type MemoryLink = {
    url: string
    label?: string
    note?: string
}

export type Entry = {
    authorName: string
    mine: boolean
    text: string
    goals: Goal[]
    link?: MemoryLink
}

/** An opened round before the current one, with the entries the user may read. */
export type Round = {
    number: number
    writingEndsAt: string
    opensAt: string
    entries: Entry[]
}

export type BottleDetail = Bottle & {
    serverTime: string
    createdByMe: boolean
    members: Member[]
    text?: string
    goals?: Goal[]
    link?: MemoryLink
    entries?: Entry[]
    earlierRounds: Round[]
}

export type CreateBottleRequest = {
    title: string
    text: string
    writingPeriod: WritingPeriod
    opensAt: string
    goals: string[]
    link?: MemoryLink
}

export async function createBottle(request: CreateBottleRequest): Promise<Bottle> {
    const response = await api.post<Bottle>('/bottles', request)
    return response.data
}

export async function getMyBottles(): Promise<Bottle[]> {
    const response = await api.get<Bottle[]>('/bottles')
    return response.data
}

export async function getBottle(id: string): Promise<BottleDetail> {
    const response = await api.get<BottleDetail>(bottlePath(id))
    return response.data
}

/** A link with an empty url removes the memory link. */
export async function updateEntry(
    id: string,
    text: string,
    goals: string[],
    link: MemoryLink,
): Promise<BottleDetail> {
    const response = await api.put<BottleDetail>(`${bottlePath(id)}/entry`, { text, goals, link })
    return response.data
}

export async function markGoal(id: string, position: number, reached: boolean): Promise<BottleDetail> {
    // Only a whole number from 1 to 5 goes into the path, like the bottle id above.
    if (!Number.isInteger(position) || position < 1 || position > 5) {
        throw new Error('Invalid goal position.')
    }
    const response = await api.put<BottleDetail>(`${bottlePath(id)}/entry/goals/${position}`, { reached })
    return response.data
}

export type ThrowBackRequest = {
    writingPeriod: WritingPeriod
    opensAt: string
}

/** Starts a new round of an opened bottle. Only the creator may do this; the server checks it. */
export async function throwBack(id: string, request: ThrowBackRequest): Promise<BottleDetail> {
    const response = await api.post<BottleDetail>(`${bottlePath(id)}/rounds`, request)
    return response.data
}

export async function getInviteCode(id: string): Promise<string> {
    const response = await api.get<{ code: string }>(`${bottlePath(id)}/invite`)
    return response.data.code
}

export async function joinBottle(code: string): Promise<Bottle> {
    // The code goes in the body, never in the path, so it cannot change which endpoint is called.
    const response = await api.post<Bottle>('/invites', { code })
    return response.data
}
