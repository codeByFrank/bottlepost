import { api } from './client'

export type BottleState = 'SEALED' | 'OPENED'

export type Bottle = {
    id: string
    title: string
    opensAt: string
    state: BottleState
}

export type CreateBottleRequest = {
    title: string
    text: string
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