// Questions that help to start writing. They stay in the browser: nothing is sent to the server,
// and the prompt is not saved with the entry.
export const PROMPTS: readonly string[] = [
    'What are you proud of right now?',
    'What do you want to have done by then?',
    'What should future-you stop worrying about?',
    'Who do you hope is still close to you?',
    'What does an ordinary day look like at the moment?',
    'What are you afraid to say out loud?',
    'What would make you smile on the opening day?',
    'What did you learn this year that you never want to forget?',
    'What do you wish for the others in this bottle?',
    'Which song, book or place means a lot to you right now?',
    'What would you do differently if you started again today?',
    'What question do you want future-you to answer?',
]

// A random prompt to begin with; random is a number from 0 (inclusive) to 1 (exclusive), like Math.random().
export function firstPromptIndex(random: number, count = PROMPTS.length): number {
    return Math.min(Math.floor(random * count), count - 1)
}

// The next prompt for "Shuffle": random, but never the one that is shown right now.
export function nextPromptIndex(current: number, random: number, count = PROMPTS.length): number {
    if (count < 2) {
        return 0
    }
    const step = 1 + Math.min(Math.floor(random * (count - 1)), count - 2)
    return (current + step) % count
}
