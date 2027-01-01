import { useEffect, useState } from 'react'
import { addressOf, bottleIdFromSearch } from './address'
import { getErrorMessage } from './api/client'
import { getMe, LOGIN_URL, logout, type Me } from './api/auth'
import NewBottleForm from './components/NewBottleForm'
import BottleList from './components/BottleList'
import BottleDetailView from './components/BottleDetailView'
import DemoBanner from './components/DemoBanner'
import Bottle, { type BottleLook } from './components/Bottle'
import { joinBottle } from './api/bottles'
import { hasPendingInvite, rememberInviteFromUrl, takePendingInvite } from './invite'
import type { SeaView } from './sea'

type State =
    | { kind: 'loading' }
    | { kind: 'loggedOut'; invited: boolean }
    | { kind: 'loggedIn'; me: Me }
    | { kind: 'error'; message: string }

// How a bottle works, in the order it happens. Shown before the login.
const PHASES: ReadonlyArray<{ look: BottleLook; title: string; text: string }> = [
    { look: 'notes', title: 'Write', text: 'While the bottle is open for writing, you can change your own entry.' },
    { look: 'sealed', title: 'Sealed', text: 'Then it is sealed. Nobody can read the entries, not even you.' },
    { look: 'glowing', title: 'Read together', text: 'On the opening date, the whole group reads all entries.' },
]

export default function App() {
    const [state, setState] = useState<State>({ kind: 'loading' })
    const [refreshKey, setRefreshKey] = useState(0)
    // Follows the address, so that reloading and the browser's back button lead to the expected bottle.
    const [selectedBottleId, setSelectedBottleId] = useState(() => bottleIdFromSearch(window.location.search))
    const [joinError, setJoinError] = useState<string | null>(null)
    // Kept only while the page is open; nothing is stored in the browser.
    const [view, setView] = useState<SeaView>('sea')
    const [writingNew, setWritingNew] = useState(false)
    // True once the form was closed, so the focus returns to the button that opened it.
    const [focusNew, setFocusNew] = useState(false)
    // The bottle the user has just created; its page then starts with the invite link.
    const [createdBottleId, setCreatedBottleId] = useState<string | null>(null)

    function closeNewBottle() {
        setWritingNew(false)
        setFocusNew(true)
    }

    /** Goes to a bottle's page, or to the shore with null, as a new step in the browser's history. */
    function goTo(bottleId: string | null) {
        window.history.pushState(null, '', addressOf(bottleId))
        setSelectedBottleId(bottleId)
    }

    // The browser's back and forward buttons change the address first; the page follows.
    useEffect(() => {
        function followAddress() {
            setSelectedBottleId(bottleIdFromSearch(window.location.search))
            setWritingNew(false)
            setFocusNew(false)
            setCreatedBottleId(null)
        }
        window.addEventListener('popstate', followAddress)
        return () => window.removeEventListener('popstate', followAddress)
    }, [])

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
                        window.history.pushState(null, '', addressOf(bottle.id))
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
            window.history.replaceState(null, '', addressOf(null))
            setSelectedBottleId(null)
            setWritingNew(false)
            setCreatedBottleId(null)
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
                        <p className="welcome-lede">Write now. Read together on the opening date.</p>
                        <ol className="phases">
                            {PHASES.map((phase) => (
                                <li key={phase.title}>
                                    <Bottle look={phase.look} />
                                    <div>
                                        <h3>{phase.title}</h3>
                                        <p>{phase.text}</p>
                                    </div>
                                </li>
                            ))}
                        </ol>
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
                        {selectedBottleId === null && writingNew && (
                            <NewBottleForm
                                onClose={closeNewBottle}
                                onCreated={(bottle) => {
                                    setRefreshKey((key) => key + 1)
                                    setWritingNew(false)
                                    setCreatedBottleId(bottle.id)
                                    goTo(bottle.id)
                                }}
                            />
                        )}
                        {selectedBottleId === null && !writingNew && (
                            <>
                                <BottleList
                                    key={refreshKey}
                                    view={view}
                                    onViewChange={setView}
                                    onSelect={goTo}
                                    onNew={() => setWritingNew(true)}
                                    focusNew={focusNew}
                                />
                            </>
                        )}
                        {selectedBottleId !== null && (
                            <BottleDetailView
                                key={`${selectedBottleId}-${refreshKey}`}
                                bottleId={selectedBottleId}
                                justCreated={selectedBottleId === createdBottleId}
                                onClose={() => {
                                    setFocusNew(false)
                                    setCreatedBottleId(null)
                                    goTo(null)
                                }}
                            />
                        )}
                    </>
                )}
                {state.kind === 'error' && <p className="card" role="alert">{state.message}</p>}
            </main>
            <footer className="footer">
                <p>Bottlepost is not a replacement for a will.</p>
                <p>Developed by Frank David Lee.</p>
            </footer>
        </div>
    )
}
