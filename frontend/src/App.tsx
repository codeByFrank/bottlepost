import { useEffect, useState } from 'react'
import { getErrorMessage } from './api/client'
import { getMe, LOGIN_URL, logout, type Me } from './api/auth'
import NewBottleForm from './components/NewBottleForm'
import BottleList from './components/BottleList'
import BottleDetailView from './components/BottleDetailView'
import DemoBanner from './components/DemoBanner'
import { joinBottle } from './api/bottles'
import { hasPendingInvite, rememberInviteFromUrl, takePendingInvite } from './invite'

type State =
    | { kind: 'loading' }
    | { kind: 'loggedOut'; invited: boolean }
    | { kind: 'loggedIn'; me: Me }
    | { kind: 'error'; message: string }

export default function App() {
    const [state, setState] = useState<State>({ kind: 'loading' })
    const [refreshKey, setRefreshKey] = useState(0)
    const [selectedBottleId, setSelectedBottleId] = useState<string | null>(null)
    const [joinError, setJoinError] = useState<string | null>(null)

    useEffect(() => {
        rememberInviteFromUrl()
        void getMe()
            .then(async (me) => {
                if (!me) {
                    setState({ kind: 'loggedOut', invited: hasPendingInvite() })
                    return
                }
                setState({ kind: 'loggedIn', me })
                const inviteCode = takePendingInvite()
                if (inviteCode) {
                    try {
                        const bottle = await joinBottle(inviteCode)
                        setSelectedBottleId(bottle.id)
                    } catch (error) {
                        setJoinError(getErrorMessage(error))
                    }
                }
            })
            .catch((error: unknown) => setState({ kind: 'error', message: getErrorMessage(error) }))
    }, [])

    async function handleLogout() {
        try {
            await logout()
            setSelectedBottleId(null)
            setState({ kind: 'loggedOut', invited: false })
        } catch (error) {
            setState({ kind: 'error', message: getErrorMessage(error) })
        }
    }

    return (
        <main>
            <h1>Bottlepost</h1>
            <p>Write now, read on the opening date.</p>
            {state.kind === 'loading' && <p>Loading …</p>}
            {state.kind === 'loggedOut' && (
                <>
                    {state.invited && <p>You have been invited to a bottle. Log in to join it.</p>}
                    <a href={LOGIN_URL}>Log in with GitHub</a>
                </>
            )}
            {state.kind === 'loggedIn' && (
                <>
                    <DemoBanner onTimeChanged={() => setRefreshKey((key) => key + 1)} />
                    <p>
                        <span>Logged in as {state.me.displayName}. </span>
                        <button type="button" onClick={() => void handleLogout()}>Log out</button>
                    </p>
                    {joinError && (
                        <p role="alert">
                            Could not join the bottle: {joinError}{' '}
                            <button type="button" onClick={() => setJoinError(null)}>OK</button>
                        </p>
                    )}
                    {selectedBottleId === null ? (
                        <>
                            <NewBottleForm onCreated={() => setRefreshKey((key) => key + 1)} />
                            <BottleList key={refreshKey} onSelect={setSelectedBottleId} />
                        </>
                    ) : (
                        <BottleDetailView
                            key={`${selectedBottleId}-${refreshKey}`}
                            bottleId={selectedBottleId}
                            onClose={() => setSelectedBottleId(null)}
                        />
                    )}
                </>
            )}
            {state.kind === 'error' && <p role="alert">{state.message}</p>}
        </main>
    )
}