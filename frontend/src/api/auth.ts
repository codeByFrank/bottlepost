import axios from 'axios'
import { api } from './client'

export type Me = { displayName: string }

export const LOGIN_URL = '/oauth2/authorization/github'

export async function getMe(): Promise<Me | null> {
    try {
        const response = await api.get<Me>('/me')
        return response.data
    } catch (error) {
        if (axios.isAxiosError(error) && error.response?.status === 401) {
            return null
        }
        throw error
    }
}

export async function logout(): Promise<void> {
    await api.post('/logout', null, { baseURL: '/' })
}