import axios from 'axios'
import { api } from './client'

export type DemoStep = 'ONE_DAY' | 'ONE_WEEK'

type DemoResponse = { offsetSeconds: number }

/** The offset in seconds, or null when demo mode is off (the server answers 404). */
export async function getDemoOffset(): Promise<number | null> {
    try {
        const response = await api.get<DemoResponse>('/demo')
        return response.data.offsetSeconds
    } catch (error) {
        if (axios.isAxiosError(error) && error.response?.status === 404) {
            return null
        }
        throw error
    }
}

export async function moveClockForward(step: DemoStep): Promise<number> {
    const response = await api.post<DemoResponse>('/demo/forward', { step })
    return response.data.offsetSeconds
}

export async function resetClock(): Promise<number> {
    const response = await api.post<DemoResponse>('/demo/reset')
    return response.data.offsetSeconds
}
