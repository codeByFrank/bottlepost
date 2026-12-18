import type { Goal } from './api/bottles'

/** The server accepts at most this many goals per entry, each at most GOAL_MAX_LENGTH characters. */
export const MAX_GOALS = 5
export const GOAL_MAX_LENGTH = 100

/** Adds a goal to the end of the list. Blank goals and goals beyond the limit are ignored. */
export function addGoal(goals: readonly string[], draft: string): string[] {
    const goal = draft.trim()
    if (!goal || goals.length >= MAX_GOALS) {
        return [...goals]
    }
    return [...goals, goal]
}

export function removeGoal(goals: readonly string[], index: number): string[] {
    return goals.filter((_, current) => current !== index)
}

/** "2 of 3 reached". A goal that was not marked yet does not count as reached. */
export function tallyText(goals: readonly Goal[]): string {
    const reached = goals.filter((goal) => goal.reached === true).length
    return `${reached} of ${goals.length} reached`
}

export function stampLabel(reached: boolean | undefined): string {
    if (reached === true) {
        return 'Reached'
    }
    return reached === false ? 'Not yet' : 'Not marked'
}

/** The server reports errors for the list as "goals" and for one goal as "goals[0]". */
export function goalsError(errors: Record<string, string>): string | undefined {
    if (errors.goals) {
        return errors.goals
    }
    const key = Object.keys(errors).find((name) => name.startsWith('goals['))
    return key ? errors[key] : undefined
}
