import type { Member } from '../api/bottles'

type MemberListProps = {
    members: Member[]
}

export default function MemberList({ members }: Readonly<MemberListProps>) {
    const written = members.filter((member) => member.hasWritten).length

    return (
        <section aria-labelledby="members">
            <h3 id="members">
                Members ({written} of {members.length} have written)
            </h3>
            <ul>
                {members.map((member, index) => (
                    <li key={`${index}-${member.displayName}`}>
                        {member.displayName}
                        {member.me && ' (you)'}
                        {member.hasWritten ? ' · has written' : ' · not yet'}
                    </li>
                ))}
            </ul>
        </section>
    )
}
