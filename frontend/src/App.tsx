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
import { formatDateTime } from './format'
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
    const [writingNew, setWritingNew] = useState(false)
    // True once the form was closed, so the focus returns to the button that opened it.
    const [focusNew, setFocusNew] = useState(false)
    const [createdNotice, setCreatedNotice] = useState<string | null>(null)

    function closeNewBottle() {
        setWritingNew(false)
        setFocusNew(true)
    }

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
            setWritingNew(false)
            setCreatedNotice(null)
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
                        {selectedBottleId === null && writingNew && (
                            <NewBottleForm
                                onClose={closeNewBottle}
                                onCreated={(bottle) => {
                                    setCreatedNotice(
                                        `“${bottle.title}” is open for writing until ${formatDateTime(bottle.writingEndsAt)}.`,
                                    )
                                    setRefreshKey((key) => key + 1)
                                    closeNewBottle()
                                }}
                            />
                        )}
                        {selectedBottleId === null && !writingNew && (
                            <>
                                {createdNotice && <p className="card created" role="status">{createdNotice}</p>}
                                <BottleList
                                    key={refreshKey}
                                    view={view}
                                    onViewChange={setView}
                                    onSelect={(bottleId) => {
                                        setCreatedNotice(null)
                                        setSelectedBottleId(bottleId)
                                    }}
                                    onNew={() => {
                                        setCreatedNotice(null)
                                        setWritingNew(true)
                                    }}
                                    focusNew={focusNew}
                                />
                            </>
                        )}
                        {selectedBottleId !== null && (
                            <BottleDetailView
                                key={`${selectedBottleId}-${refreshKey}`}
                                bottleId={selectedBottleId}
                                onClose={() => {
                                    setFocusNew(false)
                                    setSelectedBottleId(null)
                                }}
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
