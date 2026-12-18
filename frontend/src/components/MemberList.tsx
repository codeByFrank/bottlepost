import type { Member } from '../api/bottles'

type MemberListProps = {
    members: Member[]
}

export default function MemberList({ members }: Readonly<MemberListProps>) {
    const written = members.filter((member) => member.hasWritten).length

    return (
        <section className="members" aria-labelledby="members">
            <h3 id="members">
                Members · {written} of {members.length} have written
            </h3>
            <ul className="member-list">
                {members.map((member, index) => (
                    <li
                        key={`${index}-${member.displayName}`}
                        className={member.hasWritten ? 'member member-written' : 'member'}
                    >
                        <span className="member-name">
                            {member.displayName}
                            {member.me && <span className="you">You</span>}
                        </span>
                        <span className="member-state">{member.hasWritten ? 'has written' : 'not yet'}</span>
                    </li>
                ))}
            </ul>
        </section>
    )
}
