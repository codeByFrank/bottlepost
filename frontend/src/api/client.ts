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

/**
 * True if the user has to log in again. 401: the session has expired. 403: the CSRF token is missing,
 * which happens after logging out in another tab; the server uses 403 for nothing else.
 */
export function isLoginNeeded(error: unknown): boolean {
    return axios.isAxiosError(error) && (error.response?.status === 401 || error.response?.status === 403)
}

/** True if the bottle is no longer in the state the request needs, e.g. the writing period has ended. */
export function isConflict(error: unknown): boolean {
    return axios.isAxiosError(error) && error.response?.status === 409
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