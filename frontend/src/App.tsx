import { useEffect, useState } from 'react'
import { getErrorMessage } from './api/client'
import { getMe, LOGIN_URL, logout, type Me } from './api/auth'
import NewBottleForm from './components/NewBottleForm'

type State =
    | { kind: 'loading' }
    | { kind: 'loggedOut' }
    | { kind: 'loggedIn'; me: Me }
    | { kind: 'error'; message: string }

export default function App() {
    const [state, setState] = useState<State>({ kind: 'loading' })

    useEffect(() => {
        void getMe()
            .then((me) => setState(me ? { kind: 'loggedIn', me } : { kind: 'loggedOut' }))
            .catch((error: unknown) => setState({ kind: 'error', message: getErrorMessage(error) }))
    }, [])

    async function handleLogout() {
        try {
            await logout()
            setState({ kind: 'loggedOut' })
        } catch (error) {
            setState({ kind: 'error', message: getErrorMessage(error) })
        }
    }

    return (
        <main>
            <h1>Bottlepost</h1>
            <p>Write now, read on the opening date.</p>
            {state.kind === 'loading' && <p>Loading …</p>}
            {state.kind === 'loggedOut' && <a href={LOGIN_URL}>Log in with GitHub</a>}
            {state.kind === 'loggedIn' && (
                <>
                    <p>
                        <span>Logged in as {state.me.displayName}. </span>
                        <button type="button" onClick={() => void handleLogout()}>Log out</button>
                    </p>
                    <NewBottleForm />
                </>
            )}
            {state.kind === 'error' && <p role="alert">{state.message}</p>}
        </main>
    )
}