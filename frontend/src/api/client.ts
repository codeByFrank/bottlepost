import axios from 'axios'

export const api = axios.create({ baseURL: '/api' })

type ProblemDetail = { title?: string; detail?: string; errors?: Record<string, string> }

export function getErrorMessage(error: unknown): string {
    if (axios.isAxiosError<ProblemDetail>(error)) {
        if (!error.response) {
            return 'The server is not reachable. Please try again in a moment.'
        }
        return (
            error.response.data?.detail ??
            error.response.data?.title ??
            `Request failed (${error.response.status}).`
        )
    }
    return 'Something went wrong.'
}

export function isNotFound(error: unknown): boolean {
    return axios.isAxiosError(error) && error.response?.status === 404
}

export function getFieldErrors(error: unknown): Record<string, string> {
    if (axios.isAxiosError<ProblemDetail>(error)) {
        return error.response?.data?.errors ?? {}
    }
    return {}
}