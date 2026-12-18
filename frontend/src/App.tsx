import { useEffect, useState } from 'react'
import { getErrorMessage } from './api/client'
import { getMe, LOGIN_URL, logout, type Me } from './api/auth'
import NewBottleForm from './components/NewBottleForm'
import BottleList from './components/BottleList'
import BottleDetailView from './components/BottleDetailView'
import DemoBanner from './components/DemoBanner'
import Bottle from './components/Bottle'
import { joinBottle } from './api/bottles'
import { hasPendingInvite, rememberInviteFromUrl, takePendingInvite } from './invite'
import type { SeaView } from './sea'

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
    // Kept only while the page is open; nothing is stored in the browser.
    const [view, setView] = useState<SeaView>('sea')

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
        <div className="app">
            <header className="topbar">
                <div className="topbar-inner">
                    <div>
                        <h1 className="wordmark">Bottlepost</h1>
                        <p className="tagline">Write now. Read on the opening date.</p>
                    </div>
                    {state.kind === 'loggedIn' && (
                        <p className="who">
                            <span>Logged in as {state.me.displayName}</span>
                            <button type="button" onClick={() => void handleLogout()}>Log out</button>
                        </p>
                    )}
                </div>
            </header>
            <main className="content">
                {state.kind === 'loading' && <p role="status">Loading …</p>}
                {state.kind === 'loggedOut' && (
                    <section className="card welcome" aria-labelledby="welcome">
                        <Bottle look="sealed" moving />
                        <h2 id="welcome" className="welcome-title">A message in a bottle for your group</h2>
                        <p className="welcome-lede">
                            Until the opening date nobody can read the entries. Not even you.
                        </p>
                        {state.invited && <p role="status">You have been invited to a bottle. Log in to join it.</p>}
                        <a className="button button-primary" href={LOGIN_URL}>Log in with GitHub</a>
                    </section>
                )}
                {state.kind === 'loggedIn' && (
                    <>
                        <DemoBanner onTimeChanged={() => setRefreshKey((key) => key + 1)} />
                        {joinError && (
                            <p className="card" role="alert">
                                Could not join the bottle: {joinError}{' '}
                                <button type="button" onClick={() => setJoinError(null)}>OK</button>
                            </p>
                        )}
                        {selectedBottleId === null ? (
                            <>
                                <NewBottleForm onCreated={() => setRefreshKey((key) => key + 1)} />
                                <BottleList
                                    key={refreshKey}
                                    view={view}
                                    onViewChange={setView}
                                    onSelect={setSelectedBottleId}
                                />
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
                {state.kind === 'error' && <p className="card" role="alert">{state.message}</p>}
            </main>
            <footer className="footer">
                <p>Developed by Frank David Lee.</p>
            </footer>
        </div>
    )
}
