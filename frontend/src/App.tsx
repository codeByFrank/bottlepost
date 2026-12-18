import { useEffect, useState } from 'react'
import { getErrorMessage } from './api/client'
import { getMe, LOGIN_URL, logout, type Me } from './api/auth'
import NewBottleForm from './components/NewBottleForm'
import BottleList from './components/BottleList'
import BottleDetailView from './components/BottleDetailView'

type State =
    | { kind: 'loading' }
    | { kind: 'loggedOut' }
    | { kind: 'loggedIn'; me: Me }
    | { kind: 'error'; message: string }

export default function App() {
    const [state, setState] = useState<State>({ kind: 'loading' })
    const [refreshKey, setRefreshKey] = useState(0)
    const [selectedBottleId, setSelectedBottleId] = useState<string | null>(null)

    useEffect(() => {
        void getMe()
            .then((me) => setState(me ? { kind: 'loggedIn', me } : { kind: 'loggedOut' }))
            .catch((error: unknown) => setState({ kind: 'error', message: getErrorMessage(error) }))
    }, [])

    async function handleLogout() {
        try {
            await logout()
            setSelectedBottleId(null)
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
                    {selectedBottleId === null ? (
                        <>
                            <NewBottleForm onCreated={() => setRefreshKey((key) => key + 1)} />
                            <BottleList key={refreshKey} onSelect={setSelectedBottleId} />
                        </>
                    ) : (
                        <BottleDetailView bottleId={selectedBottleId} onClose={() => setSelectedBottleId(null)} />
                    )}
                </>
            )}
            {state.kind === 'error' && <p role="alert">{state.message}</p>}
        </main>
    )
}