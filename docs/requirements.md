# Requirements

Bottlepost is a time capsule for messages: write now, read on the opening date.

## Users
- First version: one person who writes something for later.
- Goal: a small group, for example a team, that fills one bottle together.

## Terms
- **Bottle**: a container for messages with a title.
- **Round**: one writing period and one opening date of a bottle. The first version has exactly one round per bottle.
- **Entry**: the text one member writes into a bottle in one round.
- **Writing period**: the time in which members can join and edit their entries.
- **Sealed**: the writing period is over; nobody can read or change the entries.
- **Opened**: the opening date has passed; members can read all entries, but not change them.

## First version (must)
- M1: A user can log in with GitHub and log out.
- M2: A user can create a bottle with a title, a text and an opening date in the future. (Changed by S4: the bottle is first open for writing and sealed at the end of the writing period.)
- M3: A user sees a list of their own bottles with title, opening date and state.
- M4: Once a bottle is sealed, the server does not send its text to anyone before the opening date, not even to its author. During the writing period, authors see only their own entry.
- M5: From the opening date on, the user can read the text.

## Stages after the first version (in this order, as many as fit before the deadline)
- S1: Groups: the creator invites others with a link; each member writes exactly one entry into the bottle. Members see who has already written, but nobody can read another member's entry before the opening date.
- S2: Opening: on the opening date, every member can read all entries. Entries can no longer be changed. (Entries can already not be changed once the writing period is over.)
- S3: Demo mode: the clock can be moved forward, so that sealing and opening can be shown live.
- S4: Writing period: when creating a bottle, the creator chooses how long members can join and edit their entries: 1 day or 1, 2, 3 or 4 weeks. After that the bottle is sealed automatically. The opening date must be after the end of the writing period. (Done before S1, because groups need time to join and write.)
- S5: Countdown: during the writing period the app shows how long entries can still be edited; while the bottle is sealed it shows how long until the opening date.
- S6: Opening moment: an animation when a bottle opens; the entries appear one by one.
- S7: Goals: an entry can contain goals, for example "lose 10 kg" or "finish my project"; after opening, the author marks each goal as reached or not.
- S8: Writing prompts: optional questions that help to start writing.
- S9: Sea view: the overview shows bottles floating on the sea; the closer to the shore, the closer the opening date. A list view shows the same bottles.
- S10: Throw back: after a bottle has been opened, the creator can throw it back into the sea for a new round with a new writing period and a new opening date. Every member writes a new entry; the entries of earlier rounds stay readable.
- S11: Encryption: the texts are stored encrypted in the database.
- S12: Opening early: while a bottle is sealed, it is opened early only if all members agree.
- S13: Keepsake: once a bottle is opened, members can print it or save it as a PDF with the browser's print dialog.
- S14: Emergency opening: if a member can no longer be reached, the members can ask the admin to open the bottle.

## Ideas (not decided)
- Login with email and password
- Installable app for Android and iOS

## Rules that always apply
- R1: The server decides what a user may see or do; the frontend only shows the result.
- R2: Time comes from a replaceable clock, so that tests and the demo can set the date.
- R3: No emails or other messages to the outside; notices appear only in the app.
- R4: Bottlepost is not a replacement for a will; the app says so.
- R5: Development and tests use invented data only.