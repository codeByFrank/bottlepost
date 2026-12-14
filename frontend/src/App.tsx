import { useEffect, useState } from 'react'
import { getErrorMessage } from './api/client'
import { getHealth } from './api/health'

type State =
    | { kind: 'loading' }
    | { kind: 'ok'; status: string }
    | { kind: 'error'; message: string }

export default function App() {
  const [state, setState] = useState<State>({ kind: 'loading' })

  useEffect(() => {
    void getHealth()
        .then((health) => setState({ kind: 'ok', status: health.status }))
        .catch((error: unknown) => setState({ kind: 'error', message: getErrorMessage(error) }))
  }, [])

  return (
      <main>
        <h1>Bottlepost</h1>
        <p>Write now, read on the opening date.</p>
        {state.kind === 'loading' && <p>Checking the server …</p>}
        {state.kind === 'ok' && <p>Server status: {state.status}</p>}
        {state.kind === 'error' && <p role="alert">{state.message}</p>}
      </main>
  )
}