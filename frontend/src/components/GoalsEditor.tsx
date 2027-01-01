import { useId } from 'react'
import { addGoal, GOAL_MAX_LENGTH, MAX_GOALS, removeGoal } from '../goals'

type GoalsEditorProps = {
    goals: string[]
    onChange: (goals: string[]) => void
    /** A goal that is typed but not added yet; the forms save it too, so that it is never lost. */
    newGoal: string
    onNewGoalChange: (newGoal: string) => void
    error?: string
}

// Goals for the opening day. The list is only kept here; it is sent together with the entry.
export default function GoalsEditor({
    goals,
    onChange,
    newGoal,
    onNewGoalChange,
    error,
}: Readonly<GoalsEditorProps>) {
    const id = useId()
    const full = goals.length >= MAX_GOALS

    function add() {
        onChange(addGoal(goals, newGoal))
        onNewGoalChange('')
    }

    return (
        <div className="goals-edit">
            <p className="sheet-label" id={`${id}-legend`}>
                Goals for the opening day <span className="opt">optional</span>
            </p>
            {goals.length > 0 && (
                <ul className="goal-list" aria-labelledby={`${id}-legend`}>
                    {goals.map((goal, index) => (
                        <li key={`${index}-${goal}`}>
                            <span>{goal}</span>
                            <button
                                type="button"
                                className="goal-remove"
                                aria-label={`Remove goal: ${goal}`}
                                onClick={() => onChange(removeGoal(goals, index))}
                            >
                                <svg viewBox="0 0 16 16" width="14" height="14" aria-hidden="true" focusable="false">
                                    <path d="M4 4l8 8M12 4l-8 8" />
                                </svg>
                            </button>
                        </li>
                    ))}
                </ul>
            )}
            <div className="goal-add">
                <label className="sr-only" htmlFor={`${id}-goal`}>New goal</label>
                <input
                    id={`${id}-goal`}
                    value={newGoal}
                    maxLength={GOAL_MAX_LENGTH}
                    autoComplete="off"
                    placeholder="e.g. finish my project"
                    disabled={full}
                    onChange={(event) => onNewGoalChange(event.target.value)}
                    onKeyDown={(event) => {
                        // Enter adds the goal instead of sending the whole form.
                        if (event.key === 'Enter') {
                            event.preventDefault()
                            add()
                        }
                    }}
                />
                <button type="button" disabled={full || !newGoal.trim()} onClick={add}>Add</button>
            </div>
            {error && <p role="alert">{error}</p>}
            <p className="help">
                {full
                    ? `${MAX_GOALS} goals is plenty for one bottle. Remove one to add another.`
                    : 'On the opening day you mark what you reached.'}
            </p>
        </div>
    )
}
