import { LOGIN_URL } from '../api/auth'

/**
 * Shown in a form when the session has expired while the user was writing. The login opens in a new tab,
 * because this page is the only place that has the text.
 */
export default function LoginAgain() {
    return (
        <p role="alert" className="login-again">
            You are no longer logged in, so this was not saved. Your text is still here:{' '}
            <a href={LOGIN_URL} target="_blank" rel="noopener">log in again in a new tab</a>, then come back to this
            page and save.
        </p>
    )
}
