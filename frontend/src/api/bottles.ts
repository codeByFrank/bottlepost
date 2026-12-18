import { api } from './client'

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
    writingEndsAt: string
    opensAt: string
    state: BottleState
}

export type Member = {
    displayName: string
    me: boolean
    hasWritten: boolean
}

export type Entry = {
    authorName: string
    mine: boolean
    text: string
}

export type BottleDetail = Bottle & {
    createdByMe: boolean
    members: Member[]
    text?: string
    entries?: Entry[]
}

export type CreateBottleRequest = {
    title: string
    text: string
    writingPeriod: WritingPeriod
    opensAt: string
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
    const response = await api.get<BottleDetail>(`/bottles/${encodeURIComponent(id)}`)
    return response.data
}

export async function updateEntry(id: string, text: string): Promise<BottleDetail> {
    const response = await api.put<BottleDetail>(`/bottles/${encodeURIComponent(id)}/entry`, { text })
    return response.data
}

export async function getInviteCode(id: string): Promise<string> {
    const response = await api.get<{ code: string }>(`/bottles/${encodeURIComponent(id)}/invite`)
    return response.data.code
}

export async function joinBottle(code: string): Promise<Bottle> {
    // The code goes in the body, never in the path, so it cannot change which endpoint is called.
    const response = await api.post<Bottle>('/invites', { code })
    return response.data
}
