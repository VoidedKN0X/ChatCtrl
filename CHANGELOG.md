# Changelog

To publish a new version: bump `versionCode` and `versionName` in `app/build.gradle.kts`, add a section here, and push to `main`. Pushes without a version bump only build; they don't make a release.

## v2.12.10 (2026-12-31)

Checked before this release was published, with a made-up Matrix server on a computer and a made-up account, without a crash of ChatCtrl. The test builds could reach nothing but that server.

On a Samsung Galaxy S9, with a build shrunk like the released one: the update from 2.12.9 with the app lock on, where the PIN, the sign-in and the messages were kept; the lock turned off and on again, with a new start after each; a message sent and forwarded; with the phone on its side and the keyboard open, a message, a reply and an edit typed, and the search fields; and, with large German text, the explanations in a chat's details and on the search page.

On an Android emulator: a server that renews the sign-in in the very moment the lock is turned off, in a copy that waits eight seconds there on purpose. With 2.12.9 the sign-in was lost after that, with this version it was kept, also when the phone refused to turn the lock off. A sign-in that 2.12.9 had lost: this version says so, a new sign-in works, and the old one can be deleted. A name offered after an @, tapped and sent, also with the phone on its side. The panels for a chat, a message, a device, stickers and the rooms of a space to their last line; a new room and a poll with every field, sent whole; a place sent with a description; every switch in the settings after a new start, and settings saved to a file and opened again; and the pages in German and French with text twice as large.

**Not tried:** a real Matrix server, a real fingerprint, a real microphone, calls and the panel for a call's sound, a tablet or an unfolded phone, a phone whose storage is full, and signing in another device to the end.

### Fixed
- **Turning the app lock off can no longer cost you your sign-in.** With notifications off, the sign-in is also locked with the app lock's key. If the server renewed it in the very moment the lock was turned off, it was locked again with a key that was about to be deleted, and then neither the sign-in nor the messages saved on the phone could be opened. That moment is very short. It was found by reading the code, and seen in a copy that waits on purpose at that moment.
- If this happened to you, ChatCtrl only showed a turning ring at every start. Now it says that this phone can't open the saved sign-in and lets you sign in again; the old one stays beside the new one.
- With the phone on its side, the panels for a message, a chat, a signed-in device, stickers, the rooms of a space and the sound of a call scroll to their last line.
- Under a map, the coordinates, the buttons and the explanations scroll, and the map stays in sight, also with the phone on its side or with large text.
- With the phone on its side and the keyboard open, a question with a field to type in shows the field, and its buttons can be scrolled to.
- **With the phone on its side, the message you type is in sight.** With the keyboard open, only a strip of it was left under the chat's title, and with large text nothing. The title now makes room while the keyboard is open, and so does the bar above the text when you reply or edit: an icon beside the text shows which of the two it is. The names offered after an @ then stand beside each other in one line.
- With the phone on its side and the keyboard open, the word you type to search is in sight in Explore, in a chat's list of people and in the panel to forward a message: it stood behind the keyboard. New chat has more room for its search field too.
- When you sign in another device with a code and the phone is on its side, the two digits you type stay above the keyboard.
- In the question before a place is sent, a swipe that starts on the small map scrolls the question. With the phone on its side the field for a description was hard to reach.
- With large text, explanations in a chat's details and on a person's page are no longer cut off after three lines, names and topics of rooms you can join get up to three lines, and the text on an empty page, such as the search with the keyboard open, can be scrolled to its end.
- With large text, the words about an unsent voice message stand above its buttons and scroll when they are too long for the screen, and buttons in a chat's details that don't fit beside each other go below each other.

## v2.12.9 (2026-12-30)

Checked before this release was published, with a made-up Matrix server on a computer and a made-up account, mostly in encrypted chats, without a crash of ChatCtrl. The test builds could reach nothing but that server.

On a Samsung Galaxy S9, with a build shrunk like the released one: the update from 2.12.8 with the app lock on, where the PIN, the sign-in, the messages and half a message were kept, five wrong PINs and the wait after them. Messages, a photo and files sent and read whole by the other side, with long names, accents, emoji and a path in the name, two at once, and without a connection until it came back. Sharing into ChatCtrl with a chat, its details, a picture or a sheet open, with half a message in the box, locked, and with ChatCtrl not running. An edit, a reply, a poll, a file with its caption, a new caption and the reason of a report: with the app lock coming up over them and with the phone turned; the edit and the reply also after Android had ended ChatCtrl. Votes, reactions, edits, deletions and the end of a poll that the server refused. "Tap to retry" under a photo, a file and a voice message. A voice message recorded from a made-up tone while the phone turned. The chat list, a chat, its details, pictures and questions with the phone turned many times. The privacy line and the settings at twice the text size.

On an Android emulator: the same update; a network whose internet Android can't confirm and flight mode; an edit of a message behind 130 newer ones, and one whose older messages came late, not at all, or while the phone turned; a location on a map; a typed recovery key; settings that can't be read; and signing out from the lock page with a poll half written, where nothing of it was left for the next sign-in.

**Not tried:** a real Matrix server, a real fingerprint, a real microphone, calls, a tablet or an unfolded phone, "Tap to retry" under a video or a location, and signing in another device with a code.

### Fixed
- **New messages come again on a network whose internet Android can't confirm**, such as at home with the internet down and your server beside you, or where Android's own check is blocked. Once ChatCtrl had been in the background there, it no longer asked the server for anything when you came back, and didn't say so.
- **A file you send keeps its name.** The others saw a long number in front of it, and spaces, accents and emoji had become "_". Now only a path, invisible characters and what is over 200 bytes long go; the ending stays. Voice messages keep the name ChatCtrl gives them.
- The copy ChatCtrl makes of a file before it sends it is deleted right after that, also when sending fails, and at the next start if ChatCtrl was ended in between.
- **Sharing something into ChatCtrl always shows where to choose the chat.** With a chat open nothing seemed to happen: the list to choose from only came after you went back yourself. If ChatCtrl was locked meanwhile, the chat that was open took the file.
- **A half-typed message stays when you share something into its chat.** It was lost. A shared text now goes under it.
- **An edit you started stays an edit when you send a file, a sticker or a location in between.** Its text would have gone out as a new message.
- **An edit that the server refuses no longer looks sent.** The message showed the new text with a tick, while the others never got it. Now ChatCtrl says so, the message shows its old text again, and what you typed is back in the message box.
- **A reaction or a deletion that the server refuses no longer looks done, and no longer holds up the chat.** A refused reaction, deletion or edit kept everything written after it from leaving, and nothing said so. Now ChatCtrl says what wasn't sent, the message shows again what the others see, and the rest goes out. In a chat that isn't open this happens when you open it.
- **A vote that the server refuses no longer looks cast, and no longer closes the chat for everything you write after it.** Votes, and the end of a poll, now go straight to the server: while that lasts it says "Sending", and a refusal is told at once. Without a connection a vote doesn't wait any more; ChatCtrl says it wasn't sent. **A chat that already holds messages back behind a refused vote stays that way with this update.**
- **"Tap to retry" also works under a photo, a video, a voice message, a file and a location,** and on the red line itself. A tap only opened the photo, while the chat stayed held up.
- A sticker still goes out when you leave the chat right after choosing it.
- **An edit you started is always sent as an edit.** With the app lock on, its text went out as a new message once the lock had come up in between. If the message is far back, ChatCtrl loads the older ones when you send; if it doesn't turn up, ChatCtrl says so, sends nothing, and your text stays in the message box.
- **What you are typing in a chat stays when the app lock comes up over it:** a poll, a caption, the reason of a report, and the files you picked.
- **When the phone changes between light and dark, the page stays as it is.** Until now it started again, and what you had typed in a form was gone: a new group, a poll, a recovery key.
- **The same when the phone turns:** open questions, what is typed in them, and the search and the filter of the chat list stay. In an open chat a poll you are writing, a caption and the reason of a report stay too.
- **A voice message goes on recording when you turn the phone.** The screen keeps its direction until you send or discard it. On tablets and unfolded phones Android may turn it all the same, and then the recording ends.
- **Every question can be read to its end with large text or with the phone on its side.** Title and words scroll together, the question is wider, and long buttons stand under each other.
- Explanations under settings, such as the one about the battery, are no longer cut short with "…".
- The notice about settings that can't be read looks like ChatCtrl's other questions.

### Changed
- The line about privacy in the settings names everything ChatCtrl talks to: also your homeserver's sign-in page, its call service during calls, and OpenStreetMap for maps.

### Known
- In an open chat, questions without a text to type, such as the one before deleting a message, close when the phone turns.
- An edit you begin while your message is still waiting to be sent comes back as a new message if you leave the chat before it's sent.

## v2.12.8 (2026-12-28)

Checked before this release was published, with a made-up Matrix server on a computer and a made-up account, without a crash of ChatCtrl. The test builds could reach nothing but that server.

On a Samsung Galaxy S9, with a build shrunk like the released one: the update from 2.12.7 with the app lock on, where the PIN, the sign-in and the messages were kept; the lock off and on again, each with a restart; five wrong PINs and the wait after them; ChatCtrl ended by Android at several moments while the lock was going off, where the lock stayed on and the PIN still worked, or it was off for good; a sign-in the server renewed while ChatCtrl was locked; "Forgot PIN?". A sticker added, removed and refused, somebody ignored and not ignored any more, and invitations to direct chats: with a server that gave the list, gave none, answered with a web page or an error, or cut the connection. Messages written while the server asked for a rest, while its answer got lost, while it refused one, during an outage with ChatCtrl in the background, and while another program answered in its place: each arrived once and in order, some only after "Try again", and the account stayed signed in.

With a build that lets the test damage the settings file, on that phone and on an Android emulator: the page about it, signed in, signed out and with the app lock on. On the emulator: with settings that can't be read, text, a photo, a voice message, a reaction, an edit and a reply from a notification in an encrypted chat stayed on the phone, also after a new start, and so did the next message in a chat that became encrypted while it was open; a chat without encryption went on. After "Try again" or "Start over" the rest went out once and in order, without the message that was cancelled. A sticker and a call were refused. Signing out with a silent server and signing in again after 14 seconds. With a build like the released one, also on the emulator: messages written without a connection or while the server was busy, with ChatCtrl closed in between; a message forwarded to a chat that wasn't open yet, where 2.12.7 failed.

**Not tried:** a real Matrix server, a real fingerprint, calls, a phone that is really full, and a list that changes on another device in the same moment.

### Changed
- **Messages that were still waiting when you closed ChatCtrl go out at the next connection,** in the order you wrote them. Until now you had to open that chat first. A message that couldn't be sent still waits for your "Try again".

### Fixed
- **Signing out no longer waits for the server.** ChatCtrl deletes this phone's copy, shows the sign-in page, and tells the server in the background, for 15 seconds at most. If that doesn't work, the page says that the session may still be listed there.
- **One message that fails for a passing reason no longer stops the ones after it.** When the server was down or busy for a moment, everything you wrote after that message in the same chat waited until you opened the app or the chat again. ChatCtrl now tries again by itself, after 5 seconds and then with longer pauses, up to 5 minutes, and at once when the connection is back. The order stays. A message the server really refuses still waits for you, and now says that the ones after it wait too.
- **Forwarding a message to a chat you hadn't opened yet works.** It failed with a technical message, and after that no chat could be opened or written in until you started ChatCtrl again.
- **Settings are kept twice.** A damaged settings file comes back from its copy. If neither can be read, ChatCtrl says so, deletes nothing and lets you try again or start over. Until then everything that hides or protects something counts as on: "Hide in screenshots", "Hide in recent apps", "Verified devices only" and private read receipts. Typing notices and link previews are off, and notifications don't show who wrote what.
- **While the settings can't be read, nothing you write goes out to encrypted chats,** because ChatCtrl can't know whether you had "Verified devices only" on. Messages, files, voice messages, reactions, edits and polls wait on this phone, also after ChatCtrl was closed, and the chat says why. After "Try again" they go out in the order you sent them. "Start over" says that they then go to every device, and you can cancel one first. Stickers and starting a call are refused with the reason. Chats without encryption, reading, deleting a message and answering or joining a call go on. Declining a call in an encrypted chat stops the ringing here, but the caller keeps hearing it until it times out. Signing out and "Forgot PIN?" say that messages that aren't sent yet are deleted.
- A reply from a notification says when it couldn't be sent, or when it waits because the settings can't be read. Both looked like a sent one. Without a connection it still shows as yours while it waits.
- If you still had the PIN lock from before 1.4.0, a damaged settings file turned it off. ChatCtrl now asks for the phone's own screen lock once at every start when it can't know whether that lock was on.
- **Turning the app lock off only counts once that's saved.** If it can't be saved, for example on a full phone, the lock stays on with the same PIN and says so.
- **Your sign-in can't stay locked when you turn the app lock off.** It was read twice; if the phone's secure storage failed just at the second reading, it stayed encrypted with the lock that was going, and with it the key to the messages on this phone. Now everything is opened first, and if the phone doesn't answer just then, the lock stays on. Found by reading the code, not seen on a phone.
- When your server had renewed the sign-in while ChatCtrl was locked, and the secure storage failed just then, the old one could be used or saved in its place. Found by reading the code too.
- **Turning on fingerprint unlock asks for your app PIN first.** Before, somebody who got hold of the unlocked phone and could add a fingerprint to it could keep a way into ChatCtrl.
- After signing out, ChatCtrl says so when part of this phone's copy of your chats couldn't be deleted.
- **Adding or removing a sticker can't empty your sticker pack any more.** When your own pack couldn't be read, ChatCtrl took it for an empty one and would have saved it that way, over all your stickers. Now it changes the pack the server has, and without one it changes nothing. Found by reading the code.
- **Ignoring somebody can't empty your list of ignored people any more.** Before ChatCtrl had heard from the server, it changed the empty list on this phone and would have saved that one over yours. Now it changes the list the server has. Found by reading the code.
- **Accepting an invitation to a direct chat can't empty your list of direct chats any more.** Before ChatCtrl had heard from the server, for example right after signing in, the list it wrote back had only the new chat in it. ChatCtrl now waits until it has your whole list, 10 seconds at most, and otherwise changes nothing and says so. Found by reading the code.
- When accepting or declining an invitation, or leaving a chat, fails in the chat list, ChatCtrl says why. Nothing happened before.
- When the server refuses to stop ignoring somebody, or to change what you're notified about, the settings page says so, and the switch goes back.
- When stickers can't be loaded, added or removed, the sticker sheet says why. The message was hidden behind it.
- The sticker sheet shows a sticker you added or removed that way at once, also when the server is late to report the change back to the phone. Seen with a made-up server.
- On the PIN page, the keys no longer lose their background after a wrong PIN, and a long message that goes away doesn't move them. While a PIN is being saved the page says so, and Cancel and Back wait for it.
- The "New chat" button has a name for TalkBack.
- A long name of a setting isn't cut off after two lines any more with large text.
- A settings file that can't be written no longer leaves an empty or half file behind.

## v2.12.7 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with a stand-in server and a made-up account: updating from 2.12.5 with a PIN, and changing the PIN; the saved sign-in damaged, its copy damaged, both damaged with "Try again" and with a new sign-in; the app lock's file damaged in the same three ways, and the lock's reset when neither can be read; signing out with a server that answers and one that stays silent; a secure storage that doesn't answer for a while. For what 2.12.6 lists below: a new chat or room whose answer got lost or came back as a web page; a voice message that was refused, with the app closed in between, sent again and deleted; the phone turned with a new message, a reply, an edit and a picked file. **Not tried on a phone:** a full phone, a real server, a real recording (the test used a made-up tone), a real screen lock for the reset (a stand-in confirmed it), and a fingerprint.

### Fixed
- **A damaged sign-in file no longer looks like "signed out".** The sign-in, with the key to your messages on this phone, was in one small file. If that file was damaged, for example by a full phone or an empty battery, ChatCtrl took you for signed out. Now there is a second copy, encrypted in the same way and never part of a phone backup, and ChatCtrl repairs one from the other.
- If neither can be read, ChatCtrl says so and deletes nothing. When you sign in again, what couldn't be read stays on this phone, encrypted, because it may hold the only key to older messages. You can delete it under You, or when you sign out. "Try again" looks once more without a restart.
- When a new sign-in can't be saved, for example because the phone is full, ChatCtrl says so and keeps what was saved before. The sign-in it gave up could come back at a later start, although the server had already ended it.
- An earlier sign-in that stays on this phone is shown under You right after you sign in again.
- **Signing out deletes the saved sign-in on this phone first, and only then tells the server.** Found by reading the code: on a full phone it could stay behind although the server had ended it, and ChatCtrl closed. Now it says that you're still signed in. "Forgot PIN?" works in the same order. If the app is closed while it waits for the server, you are signed out here but the session can stay listed at your server: end it under the sessions or devices in another Matrix app.
- **A damaged file can no longer turn the app lock off.** Android reads such a file as empty, and ChatCtrl then took it for "no PIN was ever set". The lock now has a second copy too. If neither can be read, ChatCtrl stays locked and offers the reset with the phone's own screen lock.

## v2.12.6 (2026-12-24)

This version was never published on its own; its changes came with 2.12.7, where it says what was checked.

### Fixed
- **Turning the phone keeps what you're writing in a chat:** the text, the message you're answering or editing, and the files you picked. The message box started empty when the phone was turned on its side or back.
- An edit you didn't finish comes back as an edit. It could come back as a new message.
- The list of unsent messages is always set aside when it can't be opened, also when an earlier one was already set aside. Nothing is written over it.
- **A new chat or room is asked for once.** When the server made it and the answer got lost, ChatCtrl's Matrix library asked again, up to three times in all. Now each request leaves a random mark in the new room, visible to its members. After a lost answer ChatCtrl opens the room only if it finds that mark, and otherwise says that it isn't known.
- **A voice message is kept until it was really sent.** The recording was deleted as soon as ChatCtrl's Matrix library had taken it over, or when sending failed right away, for example on a full phone. Now ChatCtrl keeps an encrypted copy until the server has the message. What couldn't be sent stays above the message box with "Try again" and "Delete", also after ChatCtrl was closed or your server signed you out. Signing out yourself or resetting the app lock with "Forgot PIN?" deletes it, and both say so. A recording that didn't stop cleanly but plays is sent too.

## v2.12.5 (2026-12-24)

Checked before this release was published, on a Samsung Galaxy S9 with a stand-in server, a made-up account and made-up failures of the secure key: updating from 2.12.4 with the lock on, with the right and wrong PINs and a change of PIN; the PIN's key and the sign-in's keys failing, before and after the update, and working again later; signing in again meanwhile, then going back to the earlier sign-in or deleting it; unsent messages through all of that; and the way back in with a stand-in for the fingerprint and for the screen lock. Not tried: a real server, encrypted messages from a real account, a real fingerprint or screen lock, and a phone with a separate security chip. The same repair of the PIN lock, as released in MemoCtrl 0.16.1, brought one phone with this fault back in.

### Fixed
- **A saved sign-in is never deleted because the phone can't open it for a moment.** When the phone's secure storage failed at a start, ChatCtrl took the account for signed out and deleted its messages and message keys from the phone. Now nothing is deleted: ChatCtrl says that the sign-in can't be opened, and tries again at every start.
- **Signing in again keeps the earlier sign-in,** with its messages and message keys. When the phone can open it again, you'll find it under You: go back to it, or delete it.
- **"Wrong PIN" for the right PIN after a phone update.** The PIN is checked with a key in the phone's secure hardware, and after a system update some phones can't use that key any more. ChatCtrl now asks the hardware itself. If the key is lost, the lock screen says so, your fingerprint opens it, and you choose a PIN again. Without a fingerprint, the phone's screen lock lets you reset the lock and keep your settings. If the secure storage only didn't answer, it says that instead of counting a wrong try.
- After a fingerprint was added on the phone, fingerprint unlock turns itself off once the PIN has opened the app, instead of saying so at every lock. Turn it on again in Settings.
- With the phone on its side, the PIN digits are next to the dots instead of below the edge of the screen.
- Unsent messages that can't be opened for a moment are kept and come back later.

### Security
- The sign-in is encrypted twice, with two separate keys, and either one opens it. New keys are no longer made in the separate security chip but in the phone's ordinary secure hardware; a sign-in that still opens moves over by itself. This gives up some protection against someone who takes the phone apart, for keys that survive a phone update.
- Recent searches are no longer saved unencrypted when they can't be encrypted.
- The PIN's key is only replaced after the new copy was read back and opened, and nothing is deleted before that.

## v2.12.4 (2026-12-23)

Checked before this release was published, with test builds on a Samsung Galaxy S9 without a screen lock, a made-up account and a stand-in server: updating from 2.12.3 with the app lock on keeps you signed in; Cancel on the second question goes back to the PIN, and with the PIN the chats are still there; after "Sign out and reset", with the app closed at that very moment, the next start finishes the reset and shows the welcome page. Not tried: a real server, and confirming a reset with the phone's own screen lock.

### Changed
- **"Forgot PIN?" asks twice before it erases.** One tap on Continue was enough until now; a second question says that it can't be undone.

## v2.12.3 (2026-12-23)

Checked before this release was published: on a Samsung Galaxy S9 without a screen lock, against a test server with made-up chats: a reset while the server answers, refuses or is slow, and one cut off halfway; the tab bar in dark and light; the second tap on Chats and Explore. Checked after publishing, on a release-like test build: updating from 2.12.2 with an app PIN and an encrypted chat keeps the sign-in, the PIN and the old messages. Not tried: confirming the reset with a phone's screen lock.

### Added
- **Tap the tab you're on** (Chats or Explore) to go back to the top of its list, as in the other Ctrl apps.

### Fixed
- **"Forgot PIN?" deletes this phone's copy of your chats even when the server can't be reached**, and only then takes the app lock off. The sign-in page then says that this phone may still be listed in your sessions, so you can sign it out from another device.
- **A reset that is cut off is finished at the next start**, before anything is shown.
- **The tab bar** is blurred again: chats under it can no longer be read through it.

## v2.12.2 (2026-12-18)

Checked on a test phone against a local test server, updating from 2.12.1 with an account signed in.

### Changed
- **The wordmark at the top of the main screens reads "ChatCtrl"**, the app's own name.

### Security
- **A homeserver over plain `http://` is only accepted on your own network** (home, VPN, this phone). One on the internet is refused with an explanation, also when a server name points there by itself. Accounts already signed in are not touched.
- **A copied recovery key leaves the clipboard after a minute**, unless you copied something else in the meantime. That gives you about a minute to paste it into your password manager.
- The keyboard is asked not to learn from what you type in ChatCtrl, messages included. Words it already knows are still suggested.
- Releases are signed with APK Signature Scheme v3 as well as v2, with the same key: updates install as before.

### Fixed
- **Something you shared to ChatCtrl and then cancelled no longer comes back** when the screen is rebuilt (dark theme, language or text size changed) or after Android closed the app in the background. A share you hadn't finished is still there after that.
- **Large text:** the "Set up recovery" card puts its button under the message instead of squeezing the text into a narrow column, and the "Not encrypted (HTTP)" tag goes under the homeserver's address instead of breaking it into pieces.
- The tab bar with large text, switch explanations that were cut short, screens on a phone held sideways, and single-line texts that were cut off instead of ending in an ellipsis.

## v2.12.1 (2026-12-15)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed
- **The floating tab bar sits lower.** It is now 12 dp above the navigation bar instead of 28 dp, so it sits closer to the bottom edge and covers less of the screen. Everything that floats above it (buttons and pop-up messages) and the room left at the end of lists move down with it, so the gaps stay the same.

### Documentation
- README: the Ctrl series table now lists DiagCtrl, the new offline phone test and report app. Docs only; the app itself is unchanged.
- README: the Ctrl series table now lists AuthCtrl, the new offline two-factor authenticator (TOTP, HOTP, Steam, Yandex and mOTP codes in an encrypted vault, with Aegis-compatible backups). Docs only; the app itself is unchanged.

## v2.12.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **A hidden easter egg.** Typing /shrug sends ¯\_(ツ)_/¯ and /tableflip sends (╯°□°)╯︵ ┻━┻ (with confetti), like other Matrix clients. Anything you type after the command follows the face.

### Changed
- **System fonts only.** The app no longer bundles its own fonts: numbers, IDs and other fixed-width text now use your phone's built-in monospace font, and everything else uses the system font as before. The app is a little smaller too.

## v2.11.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed
- **New look: Ctrl Tonal.** The background glows are gone. Every screen is built from deep, dark tones in one colour family (soft light ones in light mode), with cards as solid rounded blocks one tone above the background instead of glass.
- **Colours follow your wallpaper.** With "Colour from wallpaper" on (the default), the background, cards, text tones and accent all come from your wallpaper. Turn it off in Settings and the same tones are worked out from the app's own colour instead.
- **Buttons and the selected tab** use the accent: main buttons are filled with it, and the selected tab sits on a soft pill of a deeper accent tone instead of a white (or black) pill.
- **Tab bar** is more see-through over the screen content, in the new bar tone. "Reduce transparency" in Settings makes it solid.
- **Switches** are one solid accent colour when on (no more two-colour gradient).

## v2.10.0 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **New look: Ctrl Island.** Cards and settings lists now sit in frosted-glass islands with rounded corners and a thin edge, over a true-black (or light) background with soft glows in two colours. Text inside cards keeps clear of the edges.
- **New app icon.** A drawn pair of chat bubbles on violet on a tile that follows your phone's theme: light in light mode, dark graphite in dark mode. With themed icons turned on, it takes your system colours like the other icons.
- **Reduce transparency** (Settings): turns the glass into solid panels and switches off the blur, if you find it easier to read or want to save a little battery.

### Changed
- **Colours from your wallpaper are now on by default.** The accent and the second glow colour come from your wallpaper (Material You). To keep the app's own violet, turn off "Colour from wallpaper" in Settings; if you had turned it off before, it stays off.
- **Switches** run from the accent into the second colour when on, the knob is white and springs across, and the phone gives a light tick when you flip one.
- **Tab bar**: the floating tab bar is glass with a thin edge, and the selected tab is a soft tint of the accent instead of a solid white (or black) pill.

## v2.9.4 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **The top of the Chats screen no longer shows a darker band.** The header with the app name and the "Chats" title drew its own glow, which didn't line up with the glow on the rest of the screen, so the header looked like a darker block with a visible edge under the title. It now uses the same glow as the screen behind it, so the background runs smoothly from the status bar down.

## v2.9.3 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **Text in the cards no longer touches the edge.** The filled cards had space above and below their contents but none on the left and right, so labels, numbers and rows sat right against the card's rounded edge. Every card now keeps 16dp of space on each side, like the design.

## v2.9.2 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **Text and icons are readable again.** The previous version made screen backgrounds see-through to show the glow, and on those screens text and icons without their own colour, such as screen titles, list names and top-bar icons, fell back to black on the dark background. They use the theme's text colour again.
- **No more bright blocks in lists.** Every row drew its glow past its own edges, so the rows stacked their glow on top of each other and the top of a list showed a bright, hard-edged block of colour. Each row now draws only its own part of the glow, so the glow looks the same as on the rest of the screen.
- **Labels above the big number are no longer cut off.** The first and last letters of the small labels at the top of the main card (for example the label on the left and the sort order on the right) were clipped by the card's rounded corners, left over from when the card had a box.

## v2.9.1 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **The glow on every screen.** Screens, top bars, tab rows and the lock screen used to paint a plain background over the accent glow, so it only showed on some screens, or only behind the status bar. They now draw the same glow, lined up with the rest of the app, so it looks the same everywhere and nothing shows through when a list scrolls under a top bar.
- **No more black bar at the top of the chat list.** The bar behind the app name, search and your avatar now shows the glow like the rest of the screen.
- **A softer status bar over pictures.** The layer behind the clock is now slightly see-through (92%), so over a backdrop or artwork it reads as a soft shade rather than a solid band, while text that scrolls under it stays hidden.

## v2.9.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **The Pulse ring on the main screen.** The chat list opens with the number of chats with something new inside a glowing ring, lit for their share of all your chats.
- **The status bar follows the theme.** The strip behind the clock and icons now shows the app's soft accent glow over its background instead of plain black (or white), and lists scroll softly under it instead of stopping at a hard edge.

## v2.8.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **Your phone's own font.** All text now uses your phone's system font (Roboto, or the font your phone maker uses) instead of the bundled Instrument Sans, so the app matches the rest of your phone. Numbers and code keep JetBrains Mono. The app is a little smaller because it no longer carries its own font.
- **A floating tab bar.** The tab bar at the bottom is now a rounded pill only as wide as its tabs, centred, slightly see-through with a soft shadow and no outline. The selected tab is a round white pill (black in light mode) with its name; the others show just their icon.
- **A smaller tab title.** Each tab's title is now 24-point semibold instead of the big bold heading, and sits right under "ChatCtrl", so lists start higher on the screen.
- **Icons in small tiles.** Icons in lists and settings sit in small rounded grey tiles, and grey icons are drawn in the text colour so they're easier to see.

## v2.7.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Colour from wallpaper.** A new switch in Settings, "Colour from wallpaper", lets ChatCtrl use your wallpaper's colour (Material You) as its accent instead of its own, for the glow, switches, highlights and anything else in the accent colour. It's off by default; black, white and the rest of the look stay the same.

### Changed

- **No more boxes.** Lists, settings groups, cards and stat tiles no longer sit in grey boxes: everything is straight on the background, separated by spacing and thin lines, like AdCtrl.
- **The big card at the top is no longer a coloured box.** Its big number and text now sit straight on the background in white (black in light mode), with the accent kept for highlights.
- **A simpler header.** The top of each tab shows "ChatCtrl" small and grey instead of the capitalised wordmark.

## v2.6.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **A new look: Pulse.** ChatCtrl gets the calmer, more modern design that AdCtrl got first, replacing the violet "Signal" look. Dark mode is now pure black with deeper, borderless cards; light mode is a soft cool white. Dark or light still follows your phone.
- **A colour of its own.** ChatCtrl's accent is now violet instead of violet, so each Ctrl app is easy to tell apart while they all share the same look.
- **A soft glow.** A faint violet glow sits behind the top of the screen.
- **The selected tab is a white pill** (black in light mode) in the tab bar, instead of a violet one.
- **Main buttons are white pills** (black in light mode) instead of violet rounded rectangles.
- **Rounder controls.** Switches, chips, small buttons and the profile picture are now fully round.
- **A new font.** Text uses Instrument Sans instead of Space Grotesk, and small labels use it too instead of a monospaced font, so the app reads more calmly. Section names are no longer in capitals.
- **Cards no longer have outlines**; they stand out from the background by their colour alone.

## v2.5.0 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Send several photos, videos and files at once, with a preview first.** **+ › Photo or video** (the photo picker), **+ › GIF** and **+ › File** let you select up to 20 items in one go, and sharing several items to ChatCtrl from a gallery or file manager works the same way, also when pictures, videos and other files are mixed. Before anything is sent, a window shows them in a strip: pictures as thumbnails, videos with a still and a play mark, other files with an icon, each with its name and size and an **×** to take it out. The title says how many there are and the button says **Send 5** (for example). One file still opens the familiar single preview, now with its name and size. Pick more than 20 and the rest are left out, with a short message saying how many.
- **One caption for a batch.** Matrix sends every file as its own message, so a caption can only go on one of them: it goes on the **first** one (as Telegram does with albums; Element X only offers captions for a single file). The window says so under the caption field.
- **Upload progress in the chat.** A picture, video or file that is still uploading now shows a thin progress bar under its message, filling up as it goes. Each file of a batch has its own.
- **Too big for your server? You see it before sending.** ChatCtrl asks your server for its largest allowed upload. Files over that limit get a red border and "Too big" in the strip, a line says how many and what the limit is, and **Send** stays off until you take them out. A file that turns out too big when it's copied (because the other app didn't give its size) is refused with the same message instead of failing halfway through the upload.

### Changed

- **Sending several files keeps going when one fails.** Files are sent one after the other in the order shown, each through the same path as a single file: photo location details removed as in 2.4.2, size check, upload progress, and a failed upload shows its reason under its own message with **Retry**. If a file can't even be read or queued (it was deleted, or it's too big), the others are still sent and one message afterwards lists which ones weren't sent and why. Stay in the chat until they have all appeared in it.
- **Replying with several files:** the first file is sent as the reply (it quotes the message you replied to) and the others follow it without repeating the quote; the window says so. In a thread, every file goes into the thread.
- **Files are never loaded into memory to show or check them.** The preview only asks the other app for the name, size and a thumbnail; each file is copied to ChatCtrl's private upload folder only when it's its turn to be sent, and that copy is deleted as soon as the Matrix library has taken it over. Cancelling the window leaves nothing behind.

## v2.4.2 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Security

- **"Forgot PIN?" now asks for your phone's own screen lock first.** Before, anyone holding your unlocked phone could tap **Forgot PIN?** on ChatCtrl's lock screen (also on the one-time screen after updating from the old PIN lock) and reset it, signing out to get past the app lock. Now, after you confirm in the dialog, Android shows its own screen-lock prompt (your phone PIN, pattern or password, or a strong fingerprint) and ChatCtrl only resets once that succeeds. Cancelling the prompt changes nothing. If your phone has no screen lock, the reset works as before, straight after the confirmation. The dialog text says so in all four languages. Not yet tried on a phone.

### Privacy

- **Photos sent through "File" or shared to ChatCtrl no longer reveal where they were taken.** Android's photo picker (the Photos and GIF buttons) already removed the location, but a picture you browsed to with **File**, or shared to ChatCtrl from a camera app, gallery or file manager, went out with its full EXIF details: the GPS position, the time it was taken and the camera's serial number, visible to everyone in the room and their servers. For JPEG, PNG and WebP pictures, ChatCtrl now removes all GPS details, the capture time, the camera and lens serial numbers and the camera owner's name from its own copy before sending; the picture itself, its rotation and other details stay as they are, and the original on your phone isn't touched. If removing them fails for some reason, the picture is still sent (as before) rather than the send failing. HEIC/HEIF pictures and videos sent this way are still sent as they are (the README says so). Not yet tried on a phone.

### Fixed

- **Large attachments open instead of failing.** Opening, saving or sharing a file, video or audio attachment loaded the whole file into ChatCtrl's memory first, so a very large one (hundreds of MB, from another server for example) failed with "Couldn't open" and could make the rest of the app run out of memory. The Matrix SDK now downloads (and decrypts) it straight to a file in the same private cache folder, which is cleaned up as before (after a day and when ChatCtrl locks).
- **Retry and Cancel on a failed message are more reliable.** The list of failed messages that **Retry**, **Retry all** and **Cancel** use was changed from several places at once without protection, which could lose a message's entry (so Retry did nothing) when you tapped **Retry all** while new updates arrived. It is now safe to use from several places at once, and messages that were sent or removed no longer stay in it until you leave the chat.

## v2.4.1 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Removed

- **Connection log.** Settings › Troubleshooting › Connection log is gone, with its window and Copy button. ChatCtrl no longer writes that log at all (sync states, the app coming and going, network changes, restarts, failed sends, call audio device switches, the Reconnect button and the "verified devices only" switch were noted in it), and the file an older version kept on the phone is deleted the first time the new version starts.
- **Debug logging.** Test builds no longer send the Matrix SDK's logs (at debug level) to Android's system log: every build now uses the quiet setting release builds always had (errors only, written nowhere). The few remaining log lines in the app (push, pusher checks, timeline and sync errors) are gone too.
- **Call page debugging.** Test builds no longer let a computer inspect the call page over USB. Release builds never allowed it.

Kept as they were: the reason shown under a message that failed to send, with **Copy reason** and **Retry all**. Reconnecting, automatic reloads when the connection is stuck, push, calls and audio device switching work exactly as before. Nothing else changes.

## v2.4.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **ChatCtrl in French and German, following the phone's language.** Next to English and Dutch, every screen, message and notification of ChatCtrl now also exists in French and German, so all three Belgian languages are covered. Android picks the language from the phone's settings, and the app's own language setting in Android (Settings > Apps > ChatCtrl > Language) now offers English, Dutch, French and German. Translated by Claude and checked by script (every string present, placeholders identical); not yet reviewed by a native speaker or run on a phone.

## v2.3.1 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Removed

- **ChatCtrl no longer has any location permission.** It never asks for, and can no longer get, access to where your phone is: the location permissions (precise and approximate) and the location foreground-service permission are gone from the app, and the app's manifest now explicitly strips any location permission a library might try to add. After updating, *App info › Permissions* no longer lists Location.
- **Live location sharing is gone.** **+ › Location › Share live location**, its "Sharing your live location" notification with the **Stop** button, the background service that kept sending your position, and the **Stop sharing** button on your own live location in a chat are all removed. The "Live location" notification channel is deleted from Android's notification settings when the app starts. A share you started before updating stops getting new positions and ends by itself at the end time you picked.
- **"Send my current location" is gone.** The location screen no longer has the my-location button or **Send my current location**, and it no longer jumps to where you are when it opens. It opens on Belgium; move the map (or tap a spot) to put the pin where you want and send that spot as a dropped pin, with an optional description. This never touches the phone's location.

### Unchanged

- **Locations other people send still show.** A location in a chat still shows its coordinates; tap it to open it on the OpenStreetMap map, copy the coordinates or open it in a maps app. Other people's live locations still show as "Live until 14:30 · updated 14:02" (or "ended"), and the map's pin follows their newest position while it's open. None of this needs a permission, and the map never shows your own position.

## v2.3.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Copy why a message failed, and retry all at once.** Hold a message that wasn't sent: **Copy the reason it failed** puts the reason shown under it on the clipboard (marked as sensitive, so keyboards don't keep it), and when more than one message in the chat failed, **Retry all failed messages** switches sending for the chat back on and tries them all again, oldest first. Not run on a phone.
- **Sign out old devices in one go.** *You › Devices* has **Sign out old devices**: pick "not active for 30, 90, 180 or 365 days" (each choice shows how many devices it covers; devices without a last-active date are a separate choice), confirm, and they are all signed out together, with your password if the server asks for it. Every signed-in device gets a copy of the key for each encrypted chat, so fewer old sessions makes sending lighter. This device is never in the list. Not run on a phone.
- **Private read receipts.** *Settings › Privacy and security › Private read receipts* (off by default): others no longer see what you've read, your own devices still do, and unread counts keep clearing. It applies to reading a chat, **Mark as read** in the chat list and the **Mark as read** button on a notification. Not run on a phone.
- **A switch for "typing…".** *Settings › Privacy and security › Show when I'm typing* (on by default): turn it off and ChatCtrl no longer tells a chat that you're typing. You still see when others type. Not run on a phone.
- **Forward a message.** Hold a message › **Forward**, pick a chat (with a search box), confirm, and a copy is sent there as a new message from you. Works for text, pictures, videos, audio, files and locations; a picture or file is not uploaded again, the copy points at the same file. People mentioned in the original are not notified again. Stickers, polls and live locations can't be forwarded. The confirmation warns when the chat you picked isn't encrypted. Not run on a phone.
- **Send several files at once.** Sharing several pictures or files from another app to ChatCtrl now works (up to 20), and **Photo or video** and **File** in a chat let you pick more than one. One file still opens the dialog with a caption; several are listed and sent as separate messages in order. Stay in the chat until they are all sent. Not run on a phone.
- **Verified devices only (strict mode).** *Settings › Privacy and security › Verified devices only* (off by default): the keys for your encrypted messages then only go to devices their owner has verified (cross-signed), and encrypted messages from devices that aren't verified show as "not shown" instead of their text. This is the Matrix SDK's "identity based" key sharing, the same thing Element X calls excluding insecure devices. It applies to this app only, and ChatCtrl restarts when you change it. Not run on a phone.
- **Other UnifiedPush apps besides ntfy.** *Settings › Notifications › Delivery* now lists every UnifiedPush app installed on the phone, ntfy first, and you can pick one for instant push. Switching removes the registration with the old app and its pusher on your homeserver before the new one is set up. ntfy stays the default and nothing changes if you keep it. The rule that pushes only ever go through the push server's own Matrix gateway stays: an app whose server has no such gateway shows an error saying so, and the public gateway is still never used. The battery warning and the status lines name the app you chose. Not run on a phone, and only checked against the UnifiedPush Android specification, not against other push apps.
- **Back up and restore settings.** *Settings › Back up and restore* saves ChatCtrl's own settings to a small JSON file in a place you pick, and restores them from one. The file holds how chats look and behave (bubble style, profile pictures, double-tap reaction, read receipts, room events, Enter sends, link previews) and the privacy switches (private read receipts, typing, link previews in encrypted chats). Nothing about your account is in it: no sign-in, tokens, keys, PIN, server names, drafts or push registration. The app lock, "Hide in screenshots", "Hide in recent apps", notification settings and "Verified devices only" stay out, so a file can't weaken them. A restore lists every setting it would change and asks first, and privacy switches are only ever changed to the more private side. Not run on a phone.
- **Send stickers.** **+ › Stickers** in a chat opens a sticker picker with your own pack, the room packs you turned on, and the chat's own pack. Tap one to send it (nothing is uploaded: the message points at the pack's picture), also as a reply or in a thread. **Add** puts a picture from your phone in your own pack, **Add to my stickers** (hold a sticker someone sent) saves theirs, and holding one of your own removes it. Packs use the same format as FluffyChat, Cinny and Nheko (Matrix image packs, MSC2545), so packs made there show up here and the other way round. Sticker pictures are kept on your homeserver without encryption, like profile pictures; the message that sends one is encrypted like any other. Only a room's default pack and the packs you enabled are listed. Not run on a phone.
- **Send GIFs.** **+ › GIF** opens the phone's picture picker showing only GIFs (several at once if you like); they are sent as they are, so they stay animated. There is no GIF search: that would mean a third-party service. Not run on a phone.
- **Spaces.** When you are in a space, the chat list gets a **Spaces** chip in front of the filters: pick a space (or a space inside it) and the list shows only that space's chats, together with the other filters and search; **All chats** clears it. The globe button next to a space lists everything in it as your homeserver describes it, including rooms you haven't joined: tap one you're in to open it, tap **Join** for one you're not in, or look inside a space within it. An invitation to a space now shows in the chat list, so it can be accepted or declined (before, it wasn't shown anywhere). Creating spaces and adding rooms to them is not in this version. Not run on a phone.
- **Live location.** In a chat, **+ › Location › Share live location** asks how long (15 minutes, 1 hour or 8 hours) and then shares where you are with that chat, updated about every 15 seconds, until the time runs out or you tap **Stop**. While it shares, a notification "Sharing your live location" (no chat names in it) has a **Stop** button, and it keeps going with ChatCtrl in the background or the screen off; it also keeps the app connected meanwhile, like a call, so it uses more battery. Your own running share in the chat has **Stop sharing**. Other people's live locations show in the chat as "Live until 14:30 · updated 14:02" (or "ended"), and tapping one opens the map, where the pin moves as new positions come in. Positions are read from Android's own location service, no Google services. In an encrypted chat the positions are encrypted like messages. It uses the Matrix live location format (MSC3489) through the Matrix Rust SDK, the same as Element X. **New permission:** `FOREGROUND_SERVICE_LOCATION`, which Android requires for a location notification service; there is still no background location permission. Not available inside a thread. Not run on a phone.
- **ChatCtrl in Dutch.** The whole app is translated into Dutch (Belgian Dutch, informal "je") and follows the phone's language: with the phone set to Nederlands, ChatCtrl is in Dutch, otherwise in English. There is no language picker in the app; Android's own per-app language setting (*App info › Language*) lists English and Nederlands if you want ChatCtrl in another language than the phone. Names, units and technical terms (homeserver, push, Matrix ID, space, thread) stay as they are, and anything not translated falls back to English. The names of the notification channels follow the language the next time the app starts. Not run on a phone.

## v2.2.3 (2026-11-21)

Built and checked by CI only: not run on a phone when it was published.

### Restored

- **Everything from 2.2.0 and 2.2.1 is back; the rollback in 2.2.2 is undone.** The "Not sent" failures were not caused by the app. The reverse proxy in front of the homeserver (Nginx Proxy Manager) had lost its folder for buffering large requests (`/tmp/nginx/body`), so it answered every large request with an error 500 before it reached Synapse. The request that failed was the one that hands a message's encryption key to the other devices (`sendToDevice`), which is large; ordinary small requests kept working. Recreating the folder on the proxy fixed sending, on every app version.
- Back in this version: the 2.2.0 changes (background sync that no longer wakes up every 5 seconds when the app is away, the room list shown once per batch of updates, the draft index read off the main thread), the new build tools (Android Gradle Plugin 9.5.1, Gradle 9.9.2, Kotlin 2.4.21, Compose BOM 2026.09.00) and the 2.2.1 changes (the reason under a failed message, and retry that switches sending for the chat back on).
- Because this is the first version with the new build tools that stays installed: update over your installed version and check sign-in, sending, encrypted chats, calls and notifications.

## v2.2.2 (2026-11-21)

Built and checked by CI only: not run on a phone when it was published.

### Rolled back

- **Back to the 2.1.0 app code and the old build tools, because sending stopped working after 2.2.0.** After updating to 2.2.0, messages failed with "Not sent" (the server answered the send with an error 500) while the other side got a notification without a message. The cause is not found yet, so this version goes back to what worked: the app code is exactly 2.1.0's, and the build tools are the ones 2.1.0 was built with (Android Gradle Plugin 8.9.1, Gradle 8.14.3, Kotlin 2.1.20, Compose BOM 2025.04.00). That undoes, for now, everything 2.2.0 added: the background-sync and room-list changes and the new build tools with their stricter code shrinking. Your data is untouched; no storage format changed between these versions.
- Kept from 2.2.1: a failed message shows the reason under "Not sent", and tapping it to retry switches sending for that chat back on first.
- Kept: the separate signing job in CI and the trimmed checksum workflow. `gradle/verification-metadata.xml` is back to the list for the old build tools.

### Project

- **Checksum list regenerated without the old entries.** `gradle/verification-metadata.xml` was regenerated on CI with the fixed workflow and committed exactly as printed (its SHA-256 matches the log). It now lists only the 435 components the build downloads today; the leftovers from earlier library and build-tool versions are gone.
- **The checksum list no longer collects old entries.** The hand-started workflow that regenerates `gradle/verification-metadata.xml` used to add the new checksums to the existing file, so entries for library versions that are no longer used stayed in it. It now clears the old entries first and writes only what the build uses. Nothing in the app changes.

## v2.2.1 (2026-11-21)

Built and checked by CI only: not run on a phone when it was published.

### Fixed

- **A message that fails to send now says why.** Under "Not sent. Tap to retry, hold for options." the chat shows the reason the Matrix SDK reported (for example a server error, or a device or identity that needs verifying). Until now that reason was thrown away, so a failed send could not be explained. The connection log (Settings) gets one line per failed message with only the kind of error, no names, rooms or servers.
- **Tapping a failed message to retry really retries.** After a failed send the SDK pauses sending for that chat. ChatCtrl never switched it back on, so a retry (and every later message in that chat) could stay stuck until the app was restarted. Retry now switches sending for the chat back on first.

## v2.2.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published. It is the first release built with the new build tools (Android Gradle Plugin 9, stricter code shrinking), so update over your installed version and check that your data and settings are still there.

### Fixed

- **Fixed before release: the app would have crashed at start with the new build tools.** ChatCtrl uses WorkManager for its background work, and WorkManager stores its jobs in a small Room database that is created by name when the app starts. The shrinker (R8) in Android Gradle Plugin 9 is stricter than the old one and removed the constructor that needs, which makes the app stop right at launch (a known problem with Room 2.6.1 under Android Gradle Plugin 9). A keep rule for that constructor, the same one newer Room versions ship themselves, is now in `app/proguard-rules.pro`. No released version was affected: the new build tools have not been in any release. Built by CI only; not yet run on a phone.

### Faster

- **Starting the app does a little less before the first frame.** The small index behind the "Draft: …" lines in the chat list is stored encrypted, and it was read and decrypted (a call into the phone's secure key storage) on the main thread while the app started, before anything was drawn, also when the app was only started in the background for a notification. It is now read in the background right after the start. The chat list shows its draft lines as soon as the index is in, which is long before the list itself is there. Nothing can be lost by this: saving a draft line always waits for the index first, and signing out still clears it.
- **The chat list is rebuilt less often while it loads.** During the first sync the server sends the room list as many small updates in a row, and the whole list was copied, de-duplicated and redrawn after each one. Updates that are already waiting are now applied one after the other exactly as before, and the list is shown once they are all in (and at least every 150 ms during a long run, so a big account still fills in as it goes). The list ends up the same.
- **No more waking up every 5 seconds for nothing in the background.** The part that starts and stops syncing re-checked everything every 5 seconds whenever the app was not on screen, also when syncing had already been stopped and nothing could change. In that state it now simply waits until something does change (the app comes back, a background check starts, the network or the sync state changes). While syncing is running or being stopped, and whenever the app is on screen, the regular checks and all the "stuck connection" timers are exactly as before.
- **Typing in a chat and scrolling search results build two small text patterns once** instead of on every typed letter (the "@name" suggestion) and for every result row (highlighting). Same results.

### Changed

- **Newer build tools and libraries; nothing changes in how ChatCtrl looks or works.** ChatCtrl is now built with the current stable toolchain: Android Gradle Plugin 8.9.1 → 9.5.1, Gradle 8.14.3 → 9.9.2, Kotlin 2.1.20 → 2.4.21 (with its Compose compiler plugin) and Compose BOM 2025.04.00 → 2026.09.00 (Compose 1.12.1, Material 3 1.4.0). The libraries move to the versions the newest Ctrl apps use: activity-compose 1.10.1 → 1.13.0, core-ktx 1.16.0 → 1.18.0, lifecycle (runtime-compose, viewmodel-compose, process) 2.8.7 → 2.10.0, navigation-compose 2.8.9 → 2.9.8 and kotlinx-coroutines-android 1.10.2 → 1.11.0. The Material icons library is now pinned to 1.7.8, the version it already resolved to. Everything else stays at the version it had, including the Matrix Rust SDK (26.10.15), JNA, the rustls verifier, Coil, CameraX, WorkManager, zxing-cpp, osmdroid and Element Call. No library was added, and CI still checks that no Google Play services, Firebase, ML Kit, Play Core or Tink is in the app.
- **Compiled against the Android 17 SDK.** Compose 1.12 needs `compileSdk` 37, so that goes from 36 to 37. The Android versions ChatCtrl runs on and targets are unchanged (`minSdk` 35, `targetSdk` 36), so Android treats the app exactly as before.
- **The app is shrunk by a newer R8.** Android Gradle Plugin 9 compiles Kotlin itself (the separate Kotlin Android plugin is gone from the build files) and brings the R8 version that understands Kotlin 2.4. ChatCtrl's own keep rules are unchanged. The newer R8 has stricter defaults than the old one, and ChatCtrl reaches the Matrix SDK through native code, so the release build needs a check on a phone (sign-in, sync, encryption, notifications, calls, QR scan, map) before the next version is published.
- The checksums Gradle verifies every download against (`gradle/verification-metadata.xml`) were regenerated on CI for the new versions. Built and checked by CI only; not yet run on a phone.

### Security

- **The signing key is no longer available to the build.** Until now the release key and its passwords were present in the same GitHub Actions job that runs Gradle, so any build plugin or library could in principle have read them. The build job now has no secrets at all and produces an unsigned APK. A separate job, which checks out no code and runs no Gradle, signs it with `apksigner`, and then refuses to hand it on unless it is signed by exactly the certificate published in SECURITY.md and README.md and its contents are identical to what the build job made. Releases are signed with the same key and the same signature scheme (v2) as before, so updates install as usual. The app itself is unchanged by this. The release step of the new workflow has not run yet for ChatCtrl: it runs for the first time with the next version.
- **The build checks that the published fingerprint and the enforced one are the same.** If `build.yml`, SECURITY.md and README.md ever disagree about the signing certificate, the build fails.

### Project

- **Builds no longer use a saved Gradle cache, and the Gradle plugin portal is no longer a plugin source.** Other Ctrl apps had builds fail with "Dependency verification failed ... from repository Gradle Central Plugin Repository", and keep failing until the caches were deleted by hand. The cause (found on DateCtrl): with a restored cache Gradle still fetches the plugin files from Maven Central on every build; when Maven Central can't be reached for a moment, Gradle takes the Kotlin plugin "marker" file from the Gradle plugin portal instead, the portal serves a different file under the same name, verification rightly refuses it, and the failed run then saved that state as the cache for every later run. Now every build and the code scan start from a clean Gradle home (a build takes a minute or two longer), and `settings.gradle.kts` lists only Google's Maven and Maven Central for plugins. The separate cache for Element Call's own build is not affected. Dependency verification itself is unchanged and as strict as before. Nothing in the app changed.

## v2.1.0 (2026-11-20)

**This release encrypts some of what the app stores on the phone. An older version cannot read it afterwards, so export or back up anything you need before you update (details below).** Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Security

- **The list of your own servers on the sign-in screen is now stored encrypted.** ChatCtrl remembers up to five custom homeservers you signed in to before ("Your servers"), so you don't have to type them again. That list names your own servers and was kept in plain text in ChatCtrl's settings; it is now encrypted with the same Android Keystore key that already protects your saved sign-in and the drafts index. A list saved by an older version is encrypted in the background the next time the app starts: the encrypted copy is made and read back first, and the plain copy is removed in the same write that stores it. If encrypting fails, the list simply stays as it was. If the Keystore key is ever lost, the list reads as empty (you type the server once more); nothing else depends on it. An older version of ChatCtrl doesn't know the encrypted list and shows no "Your servers" after a downgrade.
- **Everything else was checked and deliberately left as it is:**
  - *Messages, rooms, keys and the search index* are in the Matrix SDK's own stores, which are already encrypted with a random key that is itself kept encrypted by the Keystore. Not touched.
  - *Your saved sign-in and the drafts index* were already encrypted.
  - *Decrypted attachments in the cache* (things you opened, shared or are sending) stay normal files, because the viewer, the player and other apps open them directly; they are removed after a day and when the app locks. The same goes for the map tiles of the location screen, which the map library reads itself.
  - *Notification bookkeeping* (which room was last notified when, and pushes still waiting to be fetched: room and event IDs, no names or text) and *the push address and token* stay in plain settings: they are read and written the moment a push arrives, also when Android has only just started the app, and that path must not wait for a key or fail because of one.
  - *The connection log* (Settings › About) holds times and connection states only, no names, servers or content, and a line is added to it from every part of the app; it stays a plain file.
  - *Settings* (theme, bubbles, switches) are not content.

## v2.0.8 (2026-11-20)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Security

- **Decrypted attachments are deleted when the app locks.** When you open, share, save or play an attachment or voice message, ChatCtrl keeps a decrypted copy in its private cache so it can hand it to another app, and removes it after a day. Those copies used to stay there while ChatCtrl was locked. They are now deleted the moment the app locks (with the app lock on). Opening a file in another app doesn't lock ChatCtrl, so the file is still there for that app; if you come back so much later that ChatCtrl locks, the copy is removed, and tapping the attachment again simply downloads it again. Files that are still being sent are not touched, and the one-day limit is unchanged.
- **The app is hidden from screenshots from its very first frame when it opens locked.** The "not in screenshots or screen recordings" protection was switched on a moment after the first frame was drawn. It is now set before anything is drawn when the app opens locked or with "Hide in screenshots" on. Nothing changes while the app is open.

### Privacy

- **Your homeserver no longer gets your phone model and Android version with every request.** ChatCtrl identified itself to the server as "ChatCtrl/version (Android 16; phone model)". It now says only "ChatCtrl/version (Android)". The name of the session in your device list ("ChatCtrl on ...") is unchanged.

### Faster

- **Recording a voice message no longer redraws the whole chat.** The moving level bars and the timer updated the entire chat screen many times a second while recording; now only the recording bar itself is redrawn. It looks the same.
- **Loading older messages does less work.** While history loads, the Matrix SDK sends many small updates in a row, and the whole message list was copied and handed to the screen after each one. Updates that are already waiting are now applied together and the list is handed over once. The messages shown are the same.
- **Links in formatted messages are checked a little quicker.** The two text patterns used to compare a link's visible text with its real address are built once instead of for every link.

### Not changed

- ChatCtrl has no home-screen widgets and no Quick Settings tiles, so there was nothing to remove. ("Widget" in the call code is Element Call's own term.)
- The Matrix SDK version, end-to-end encryption, key storage and the map library are untouched.

## Project updates (2026-11-19)

### Project

- **The weekly code scan no longer fails at random.** CodeQL has to watch the app being compiled, but its build could take the compiled code from Gradle's build cache instead, and then the scan stopped with "CodeQL detected code written in Java/Kotlin but this run didn't build any of it" (and GitHub mailed a failed run). The scan's build now runs with `--no-build-cache`, so the code is always compiled. No app changes, so no new version.

## v2.0.7 (2026-11-13)

### Security

- **Your sign-in and the key to your messages can use the phone's security chip.** On a new sign-in after a fresh install, the key that encrypts your sign-in and the key to ChatCtrl's encrypted message and encryption-key databases is made in the phone's separate security chip (StrongBox) when it has one, and in its regular secure hardware otherwise. If you're already signed in, your existing key stays where it is and nothing changes for you.
- **Wake-ups from ntfy are checked more strictly.** The secret that proves a push really comes from ntfy is now compared in a way that gives nothing away about it, however many fake pushes another app sends.
- **The build tool download is checked.** The exact Gradle version used to build ChatCtrl is now verified against its published checksum before it's used.

### Fixed

- **No more lost sign-in on a first start that does two things at once.** If a push arrived at the very moment ChatCtrl first set up its encryption key, two keys could be made and the first one lost. Making the key now happens one at a time.

## v2.0.6 (2026-11-12)

### Changed

- **Slightly smaller download.** The bundled JetBrains Mono font (numbers, readouts and labels) no longer carries the Cyrillic, Vietnamese and maths-alphabet letters ChatCtrl never shows itself, which takes about 0.1 MB off the download and 0.2 MB off the installed app. Everything looks the same; if a name or a log line shown in that font uses one of those scripts, those letters are now drawn with your phone's own font.

## v2.0.5 (2026-11-05)

ChatCtrl now needs Android 15 or newer.

### Changed

- **Needs Android 15 or newer.** Android 13 no longer gets security updates and Android 14's end early 2027, so ChatCtrl now supports Android 15, 16 and 17 only. On older phones the version you have keeps working, but it won't get updates.

## v2.0.4 (2026-11-05)

Password managers work on sign-in and secret screens again.

### Fixed

- Password managers can fill the password sign-in, the recovery key and the other secret dialogs (such as the key backup passphrase) again. 2.0.3 hid them, and "can't be undone" confirmations, from every app that reads the screen through accessibility, which also blocked password managers that fill that way; now only the lock screen, the PIN screens and "Forgot PIN?" are hidden from them. Other apps' floating windows are still kept off those screens and dialogs, and screen readers such as TalkBack keep working everywhere.

## v2.0.3 (2026-11-05)

More protection for the PIN screen, your recovery key and confirmations, built for Android 16, and a way to check that a download really comes from this repo. Nothing works differently in day-to-day use.

### Security

- **No floating windows over the PIN screen:** while the lock screen, a PIN screen, the recovery-key, sign-in or device-linking screens, "Forgot PIN?", a dialog showing your recovery key or a confirmation such as leaving a room or signing out is open, other apps' floating windows (chat heads, overlays) are hidden, so they can't cover or imitate it. They come back as soon as it closes and keep working everywhere else in ChatCtrl, including during calls. This uses Android's "hide overlay windows" permission, which is granted at install without a prompt.
- **PIN and secret screens hidden from accessibility misuse (Android 14+):** the same screens are hidden from apps that use accessibility access to read the screen. Real accessibility tools such as TalkBack keep working.
- **Shared files must belong to the sender (Android 15+):** when another app shares a picture or file into ChatCtrl, Android now checks that the app is allowed to read that file itself, so no app can use ChatCtrl to reach a file it has no access to. Sharing from your gallery, file manager and other apps works as before.
- **Stricter about other apps' requests (Android 16+):** ChatCtrl now only accepts requests from other apps that match what it declares, such as the launcher, matrix.to and `matrix:` links, the sign-in page returning to the app, shares, and ntfy.
- **Every library checked:** the build now refuses any library or build plugin whose SHA-256 doesn't match the one recorded in the repo.

### Changed

- **Built for Android 16:** ChatCtrl now targets Android 16 (API 36). The back gesture, edge-to-edge screens and calls work as before.

### Project

- **Check a download:** this is the first release with GitHub build provenance. The release notes end with the APK's SHA-256, and `gh attestation verify ChatCtrl-v2.0.3.apk -R VoidedKN0X/ChatCtrl` proves the APK was built by this repo's workflow from the tagged commit. The README explains both, next to the signing-certificate fingerprint.

## Project updates (2026-11-05)

### Project

- **Proof of where each APK comes from:** from the next release on, the build workflow attests every APK with GitHub's build provenance (signed through Sigstore), and the release notes end with the APK's SHA-256. `gh attestation verify ChatCtrl-vX.Y.Z.apk -R VoidedKN0X/ChatCtrl` then proves an APK was built by this repo's workflow from the tagged commit.
- **Workflow audit:** a new zizmor workflow checks the GitHub Actions workflows for security problems whenever they change. zizmor itself is installed pinned to one version with its SHA-256.
- **Least privilege in CI:** every workflow now starts with no permissions, and each job asks only for what it needs. Only the release job can write, and it alone gets the permissions to sign the build provenance.
- **CodeQL:** a new workflow scans the app's code for security problems every week and when the app changes. Results go to the repo's Security tab; it never blocks a release.
- **Corepack checked before it's installed:** the Element Call build job now downloads Corepack and checks it against the npm registry's SHA-512 before installing it, instead of installing it by version only.
- **Dependency verification:** a new workflow writes `gradle/verification-metadata.xml`, the SHA-256 of every library and Gradle plugin the build downloads, so the build can refuse anything that doesn't match. CLAUDE.md explains how to update it when a dependency changes.
- **The build that signs ChatCtrl no longer runs third-party install scripts.** Building the call screen (Element Call) installs its JavaScript dependencies with pnpm, which runs those packages' own install scripts. That used to happen in the same build step as signing the app, so a bad package could in theory have reached ChatCtrl's signing key. Element Call is now built in a separate job that only has read access to the code and no secrets; only the finished Element Call files are handed to the job that builds and signs the APK. The app and its call screen are unchanged, so there's no new version.

## 2.0.2

Three security fixes: a second plain-HTTP warning when your server points elsewhere, only ChatCtrl's own notifications can open a chat, and one fewer component other apps can reach.

### Security

- **A plain-HTTP warning for every server, not just the one you typed.** When you entered an `http://` address and accepted the "Not encrypted" warning, and that server's `.well-known` file then pointed to a different server that also uses plain HTTP, ChatCtrl went straight on to that other server without asking. It now shows the warning again, naming both addresses, so you decide about the server your password will actually go to. An `http://` server that points to itself (or to its own https address) connects as before, with a single warning.
- **Only ChatCtrl's own notifications can open a chat.** Tapping a message, invite or missed-call notification opens that chat. Before, any other app on the phone could ask ChatCtrl to open a chat the same way. ChatCtrl's notifications now carry a secret made once on your phone, and a request to open a chat without it is ignored (ChatCtrl just opens as usual). Notifications, `matrix:` and matrix.to links, sharing to ChatCtrl and returning to a chat after **Restart app** work as before.
- **One fewer component other apps can reach.** A small component from Android's build tools let any app tell ChatCtrl to write or skip its start-up speed profile. ChatCtrl doesn't need it, so it's gone; the app starts just as fast.

## 2.0.1

A privacy and security check-up.

### Privacy

- **Copied messages stay out of clipboard previews**: copying a message's text, its event source or a location now marks the copy as sensitive, as copying the recovery key already did. Android hides it from the clipboard preview, and keyboards don't keep it in their clipboard history. Pasting works as before.
- **One fewer component other apps can reach**: Android's background work library came with a diagnostics receiver for debugging over a USB cable. ChatCtrl never uses it, so it's gone.

### Project

- README: the permissions table now also lists the startup permission Android's background work library adds (to keep the 15-minute check for new messages scheduled after a restart) and explains the internal permission Android adds to every app. The Privacy section says ChatCtrl is Google-free and explains the addresses that are never contacted: the other map providers built into the map library, the links inside Element Call and the old public push gateway.
- README: the Ctrl series list now shows all 28 apps, with CallCtrl, ClockCtrl, ContactCtrl, DateCtrl, LijnCtrl, MailCtrl, RecorderCtrl and TextCtrl added.
- The build now checks that the Gradle wrapper is an official Gradle release, that no Google Play services, Firebase, ML Kit, Play Core or Tink library ends up in the app, and that the APK is signed with ChatCtrl's own release key (not just any non-debug key) before it's published. `.gitignore` also keeps more signing files and `google-services.json` out of the repo.

## Project updates (2026-11-03)

### Project

- **README:** the Ctrl series list now includes SumCtrl, the offline calculator, unit converter and work-tools app. No app changes, so no new version.

## 2.0.0

ChatCtrl's first release under its own name, with a new app ID and a new signing key.

### Changed

- **New name, new app ID and new signing key.** This is a separate app on your phone: it doesn't update an earlier install, and it starts without any accounts. Install it, sign in again, and verify this new session with your recovery key or from another of your devices so you can read your older encrypted messages. Before you remove the earlier install, check that key backup is turned on and that you have your recovery key. Settings, drafts and the app lock don't carry over.
- **Notifications through ntfy are registered again** the first time you open ChatCtrl, under the new app ID.
- This phone shows up as **ChatCtrl on** *your phone's name* in the session list of your other devices, and files you save go to *Downloads/ChatCtrl*.

## 1.9.4

A security update: notification replies respect the app lock, safer file names when saving, and a tighter call screen.

### Security

- **No inline reply on notifications while the app lock is on.** If you chose to show message content in notifications with the app lock on, the notification still had a **Reply** button, so someone holding your unlocked phone could send a message as you without the app PIN. With the app lock on, message notifications now only have **Mark as read**; tap the notification to open the chat behind the lock screen. Nothing changes without the app lock.
- **Saving a file to Downloads cleans up its name first.** The file name comes from the person who sent it; slashes, colons and other characters that aren't allowed in file names are replaced, so a file always lands in *Downloads/ChatCtrl* under a plain name.
- **The call screen only listens to itself.** The bridge between the call screen and the app now ignores messages that don't come from the bundled Element Call page. Other pages could already not be loaded in the call screen; this is an extra guard.

### Project

- New **SECURITY.md**: how to report a security problem privately, and the release signing fingerprint.
- New issue forms for bug reports and feature requests, with a reminder to leave out server addresses, passwords and personal details.
- README: clearer install steps for first-time GitHub users, a new **Is it safe to install?** section (how releases are built and signed, and what every permission is for), **How ChatCtrl is made**, the full Ctrl series list, and a note that ChatCtrl isn't affiliated with Element or the Matrix.org Foundation.

## 1.9.3

### Fixed

- **Bottom sheets no longer show a stray grey box or outline.** The sheets that slide up from the bottom had a thin border that was drawn in the wrong place: a grey rectangle cut across the open sheet (often right through the first row) and a stray rounded outline could show near the top of the screen. The border is gone, so sheets are now a plain card-coloured surface with rounded top corners; the dimmed background already sets them apart. This fixes:
  - the message long-press menu (reactions, reply, edit, copy, delete…),
  - the emoji picker for reactions,
  - the read receipts list,
  - the chat list's long-press menu (mark as read, favourite, low priority, leave),
  - the bubble style picker and the other choice lists in Settings (notification modes, lock timeout, double-tap reaction…),
  - the session details sheet in Devices.
- Dialogs keep their thin border (theirs was drawn correctly), and popup menus keep the look from 1.9.2. Nothing else changes.

## 1.9.2

### Fixed

- **Popup menus no longer show a grey box.** The attachment menu in a chat (the **+** button next to the message box: Photo or video, File, Poll, Location) used Android's default menu shadow, which was drawn as a grey, square-ish edge around the menu, most visible in light mode. It's now a flat Ctrl surface: the card colour (white in light mode, near-black in dark mode), 16 dp rounded corners, a thin border and no shadow.
- The menu's text uses the normal text colour and its icons the grey secondary colour, in both light and dark mode.
- Checked the other popups for the same grey edge: the message long-press menu, the reaction and emoji pickers and the read receipts list are bottom sheets that already have no shadow, and dialogs are flat with a thin border, so they're unchanged. Nothing else in the app works differently.

## 1.9.1

### Fixed

- **No more crash when closing the app with the app lock set to lock straight away.** Pressing Back on the chat list or swiping ChatCtrl away from Recents could crash it, because the lock screen (and its fingerprint prompt) tried to open on a screen that was already closing. The app still locks, and opens on the lock screen next time.
- **The fingerprint prompt no longer crashes the app** when Android refuses to show it, for example while you're leaving the app. You can unlock with your PIN instead.
- **Closing the QR scanner right after opening it** no longer leaves the camera switched on in the background (the camera indicator could stay on until you left the screen).
- **Calls:** audio switches that were still pending when a call ended (Bluetooth earphones reconnecting, a device picked at the last moment) no longer run after the call, so the phone's audio is left in its normal mode and the earpiece screen-off sensor isn't turned on again. The call screen also no longer crashes when it's closed while it's asking for the camera or microphone.
- **Fewer crashes in the background:** an unexpected error in background work (syncing, the chat list, a chat, search, voice messages, calls) while the app is closing or a chat goes away is now ignored instead of closing the whole app.
- **Signing in with a QR code** stops when you leave the screen or the app is closed, instead of carrying on in the background.

### Security

- **QR sign-in only accepts servers with an encrypted (https) connection.** A QR code pointing at a plain http server is refused with a message, as the server list asks you to confirm such servers first and a QR code skips that step.
- **Link new device** only opens the account page from your server when it's an https address.
- **Call screen hardening:** messages to the call page are always passed as data and can never run as code there, the page can't load any unencrypted (http) content, only the bundled call page over https can ask for the camera and microphone, and the call page's web cache is cleared when a call ends.
- **The audio output picker can't open on top of the lock screen** during a call while the app is locked.

### Changed

- **Signing out also deletes the cached map tiles** from location maps, which show which places you looked at.
- Internal cleanup: removed unused text.

## 1.9.0

### New

- **Sign in with a QR code.** The first screen has a new **Sign in with QR code** option at the top. On a phone or computer where you're already signed in (Element X, Element Web or ChatCtrl), choose **Link new device** and show its QR code, then scan it with ChatCtrl. The server comes from the code, so you don't pick one first.
  - ChatCtrl shows a two-digit code to type on the other device, so both sides know they're talking to each other and nobody else; then the other device approves the sign-in (and may show a code to compare).
  - Your encryption keys come over from the other device, so ChatCtrl is verified straight away and can read your encrypted messages without comparing emojis or entering the recovery key.
  - It needs a server that signs in through Matrix Authentication Service (OAuth) with QR sign-in (MSC4108) turned on. Other servers, or a code that isn't a sign-in code (or is from a device that itself wants to sign in), get a clear message saying so, and you can sign in the usual way below.
- **Link new device.** *You › Devices* has a new **Link new device** row, to sign a new phone or computer in to your account from ChatCtrl:
  - **Show QR code**: the new device scans the code on your screen, then you type the two-digit code it shows.
  - **Scan the new device's QR code**: for a new device that shows a code ("Sign in with QR code" there); ChatCtrl shows a two-digit code to type on it.
  - Then ChatCtrl opens your account page to approve the new device (check that its code matches), and after **I've approved it** it sends your encryption keys over, so the new device is verified straight away.
  - If your server can't do QR sign-in, the page says so instead. The screen is never in screenshots, screen recordings or Recents while it's open, as the QR code gives access to your account for a few minutes.
- **Send a location.** The **+** menu in the message box has a new **Location** item. It opens an OpenStreetMap map (no Google Maps) with a pin in the middle:
  - **Send my current location** reads where you are once from Android's own location service (no Google Play services, never in the background) and shows it on the map before sending.
  - **Send the pinned location** sends wherever the pin is: move the map, or tap a spot to move it there. The round button on the map jumps to where you are.
  - Before anything is sent, a preview shows the spot on a small map, its coordinates (and how accurate your location is), with an optional **Description**.
  - The first time, Android asks for location access. ChatCtrl asks for precise location; if you only allow approximate, it says the spot may be a few kilometres off. If you say no, or location is off, you can still drop a pin.
  - It's sent as a standard Matrix location (`m.location` with a `geo:` link, your description, the map's zoom and whether it's your own location or a pin), so Element X, Element Web and other apps show it on their maps. A reply that was being written is sent as a reply.
  - The map is dimmed in dark mode, and map tiles come from tile.openstreetmap.org and are cached on the phone.
- **Locations open on a map in the app.** Tapping a location someone sent now opens it full screen on an OpenStreetMap map with a pin, the description, the coordinates (with **Copy**) and the accuracy when it's known, plus **Open in maps app** for directions in another app (only the coordinates are passed on). Location messages in the chat show their description and coordinates. Locations from the media gallery still open in your maps app.

### Changed

- The app now asks for the **location** permission (only when you send your current location) and uses the **camera** for scanning QR codes as well as for video calls.

### Not included

- **QR code verification** (scanning or showing a QR code instead of comparing emojis) isn't possible yet: the Matrix Rust SDK that ChatCtrl (and Element X) is built on only offers emoji and number comparison for verification so far. A device signed in with a QR code is already verified, so it doesn't need it.

## 1.8.0

### New

- **Light mode that follows the device theme.** ChatCtrl now switches between the dark Ctrl look and a new light one ("Signal Light") on its own, following your phone's dark/light setting (including scheduled or automatic dark mode). There's no setting for it in the app and wallpaper (Material You) colours are still not used.
  - **Light colours:** a warm off-white background (#F5F5F1), white cards, sheets and dialogs with thin #DEDED7 borders, near-black text (#0B0B0D) and grey secondary text (#5C5C64). Thin dividers between rows (#E6E6E0) and slightly darker borders around buttons, fields, the profile picture and the bottom bar (#D2D2CA).
  - **Accent:** fills stay the same violet (#B48CFF) with near-black text in both modes: the unread hero card, main buttons, the selected tab, switches that are on, PIN dots, your own message bubbles and the send button. Violet *text and icons* (the slash in the wordmark, unread times, links in previews, focused text field borders, the fingerprint key, banner icons, text buttons) use a deeper violet (#6A3BDB) in light mode so they're readable on white.
  - **Chats:** your own bubbles stay violet with near-black text; other people's bubbles are white with a thin #DEDED7 border. Names in group chats use darker versions of each person's colour so they're readable on light backgrounds.
  - **Switches:** off is a light grey track (#DCDCD5) with a grey knob; on is violet with a dark knob.
  - **Progress bars** use a light grey track with a near-black fill (violet for the main ones).
  - **Lock screen:** white keypad keys with thin borders, empty PIN cells outlined in #C9C9C1, the fingerprint key outlined in the deeper violet.
  - **Bottom bar:** white at about 92 % with a thin border, floating over the list as before.
  - **Errors** are shown in a deeper red (#D93636) in light mode.
  - **Status and navigation bars** use the app's background colour, with dark icons in light mode and light icons in dark mode.
- Switching the phone between dark and light while ChatCtrl is open changes the app straight away.

### Changed

- The call screen, the photo and video viewer and video thumbnails stay dark in both modes, so pictures and video come first.
- In dark mode nothing changes from 1.7.0.

## 1.7.0

ChatCtrl gets the new **Ctrl / Signal** look shared by the whole Ctrl series: near-black, high-contrast, one violet accent (#B48CFF), new fonts and squarer shapes. Every feature, setting and screen works as before; only the look has changed.

### Changed

- **Dark only.** The app now always uses the Ctrl dark palette: a #08080A background, #141417 cards and sheets with thin #232328 borders, #F4F4F2 text, muted grey secondary text and a violet accent. The status and navigation bars use the same background with light icons, whatever the phone's own theme is.
- **New fonts.** All text is set in **Space Grotesk**; times, IDs, server addresses, section labels and the wordmark use **JetBrains Mono**. Both are bundled in the app (nothing is downloaded) and replace Manrope.
- **New type scale.** Big bold headlines with tight letter spacing (40 sp screen titles, 56 sp display), 18 sp titles, 16 sp body text, and small upper-case mono labels with wide spacing above each settings group.
- **Squarer shapes.** Cards have 22 dp corners, big cards 26 dp, buttons and controls 14–16 dp, badges 9–10 dp. Status dots and unread markers are small rounded squares instead of circles. Profile pictures and chat avatars are rounded squares.
- **Top bar.** The chat list and Explore now show the app's wordmark (in JetBrains Mono, the slash in the accent colour) with the screen title below it, and your profile picture on the right as a 44 dp rounded square with a thin border. A small accent square on its corner shows you're connected. Tapping it still opens your profile and settings.
- **Detail screens** (chats, settings, room details, search, devices…) have a square 44 dp back button with a border instead of a plain arrow, and the title in Space Grotesk. Top bars have no coloured background.
- **Unread hero card.** The top of the chat list has a large violet card with the number of chats that have something new (unread messages or invites) and how many chats you have.
- **Chat list rows** are plain rows separated by thin dividers. The time of the last message is shown in mono, in the accent colour when there's something unread and grey otherwise. Unread counters are small rounded rectangles.
- **Filter chips** (All, Unread, People…) are square-cornered; the selected one is filled with the accent colour.
- **Message bubbles.** Your own messages are in the accent colour with near-black text; other people's are on the dark surface colour with a thin border. Bubbles have 18 dp corners. Replies, link previews, poll answers and file progress inside your own bubbles use the bubble's text colour so they stay readable. Reactions are small square-cornered chips with a border (accent border for your own). Day separators and the "New" marker are small mono labels. Message times are in mono.
- **Bubble styles** in Settings › Appearance › Bubbles are kept: Modern and Vivid now both use the Ctrl bubbles; Round keeps the small tail, Outlined keeps outlines, Sharp and No bubbles are unchanged in layout.
- **Message box.** The floating composer is a flat dark island (surface colour with a thin border, no glow or shadow) with 22 dp corners. The send and voice buttons are accent rounded squares. The recording bar matches.
- **Bottom bar.** The Chats/Explore bar floats 28 dp above the bottom with 20 dp side margins: a dark bar with a thin border, where the selected tab is a violet rounded rectangle with its icon and name and the other tabs are grey icons. On tablets the side rail uses the same colours.
- **Switches.** All switches are the new Ctrl switch: a rounded rectangle with a square-ish knob, violet with a dark knob when on, dark grey with a grey knob when off. They are still announced as switches by TalkBack.
- **Buttons and text fields.** Main buttons are filled with the accent colour with dark text; secondary buttons are dark with a thin border. Text fields are dark with a thin border and turn violet when you type in them.
- **Dialogs and bottom sheets** are on the dark surface colour with 26 dp corners and a thin border.
- **Lock screen.** A violet rounded-square lock icon, a small "VKNXWORKS · CTRL" label and a big "Locked" title. The PIN dots are small squares (violet when entered, outlined when empty) and the keypad keys are dark rounded rectangles with mono digits. The fingerprint button now sits on the keypad (bottom left, outlined in violet) while no PIN is typed; once you've typed enough digits that spot becomes OK. The delete key is a plain grey icon. How the lock works (PIN, fingerprint, lockout, "Forgot PIN?") is unchanged.
- **Profile page.** Your picture or initial in a 68 dp violet rounded square, your name, and your Matrix ID and server in mono. Settings are grouped in dark cards with thin dividers between rows and mono group labels (ACCOUNT, PRIVACY AND SECURITY…). **Support ChatCtrl** is now a large violet button at the bottom of the page, followed by a "GOOGLE-FREE · TELEMETRY-FREE · ARM64" footer (also at the end of Settings).
- **Icons** use the outlined style throughout.
- Empty states, banners (notifications, battery, verification), the "Call in progress" banner, the onboarding and verification screens and the call screen all use the new cards, buttons and colours.

### Removed

- **Theme** (Follow system / Dark / Light / Pure black) and **Use wallpaper colours** are gone from Settings › Appearance: ChatCtrl is dark only and always uses the Ctrl colours. A theme or wallpaper-colour choice you made before is ignored.
- The Manrope font.
- The blurred glass glow and drop shadows on the tab bar and message box (they're now flat, as in the rest of the Ctrl series).

## 1.6.12

### New

- **Audio output button in calls.** The call's button bar now has an audio output button (the speaker icon, next to hang up). Tap it to choose where the call plays: earpiece, speaker, Bluetooth earphones, or a wired or USB headset. The one in use is marked. Before, this was only reachable through the call's settings. Your choice is passed on to the call itself, so its own menu always agrees.

### Changed

- **The call's buttons sit in a floating island**, the same frosted-glass look as the message box and tab bar in the rest of ChatCtrl: rounded, slightly see-through with a soft blur of the video behind it, a light edge along the top and a shadow so it floats. The bar takes up a little less height at the bottom of the screen, leaving more room for video. Picture-in-picture keeps its compact layout.

## 1.6.11

### Fixed

- **Calls work with Bluetooth earphones.** With earphones connected, a call could be completely silent: you couldn't hear the other person and they couldn't hear you. The call screen's audio engine (the one inside Android's WebView) only uses Bluetooth earphones for calls when the app has Android's **Nearby devices** permission. ChatCtrl didn't have it, so the engine kept moving the call back to the phone's speaker while ChatCtrl moved it to the earphones, and the sound got lost both ways.
  - ChatCtrl now asks for **Nearby devices** before a call starts (once; Android remembers your answer). It's only used to send call audio to your earphones; it doesn't scan for or connect to devices.
  - If you don't allow it, calls stay on the phone's earpiece or speaker, so you can always hear each other, and the earphones aren't offered in the call's audio menu.
  - If you allow it during a call, it takes effect from the next time ChatCtrl starts.

## 1.6.10

### Fixed

- **Calls with Bluetooth earphones are more reliable.** Several things could leave a call silent on Bluetooth earphones, and they're now handled:
  - Earphones that offer both classic Bluetooth and Bluetooth LE Audio were listed twice, and the call could pick the LE Audio route that not every phone can use for calls. They're now listed once, using the classic call route when it's there.
  - When Android refuses to send the call to the earphones, the app now tries the earphones' other Bluetooth mode, and otherwise falls back to the phone's earpiece or speaker, instead of leaving the call without sound.
  - Bluetooth call audio takes a moment to connect: two seconds after switching, the app checks the call really is on the earphones and asks Android again if it isn't.
  - Earphones re-announce themselves with a new ID when they switch from music to call mode. A call that had picked them now follows them instead of losing its sound.
  - Earphones connected during a call show up in the call's audio menu straight away (and are switched to), instead of only after another change.

### New

- What the call's audio routing does (which devices were found, what Element Call picked, whether Android accepted it, where the sound actually goes) is now written to **Settings › About › Connection log**, so if a call is still silent, the log shows why. It names only the kind of device (earpiece, speaker, Bluetooth…), not its name.

## 1.6.9

### Fixed

- **ChatCtrl now asks for permission to show notifications.** On Android 13 and newer an app has to ask before it can show any notification. ChatCtrl only asked when you turned "Notifications on this device" on, but that switch starts out on, so on a fresh install the question never came and messages arrived without any notification (seen on Samsung phones). The app now asks once, right after you sign in.
- **The notifications switch tells the truth.** Settings › Notifications › "Notifications on this device" now only shows as on when Android actually lets ChatCtrl show notifications. Turning it on asks for the permission, or, if you said no before or turned notifications off in Android's settings, opens ChatCtrl's notification settings in Android.

### New

- A **"Notifications are off"** banner on the chat list when notifications are on in ChatCtrl but Android isn't letting it show them (permission not given, notifications turned off for the app, or the Messages category switched off). **Allow** asks for the permission or opens the right Android settings page. It disappears as soon as notifications work.

## 1.6.8

### Fixed

- **Call updates no longer clutter your chats.** Every time someone joined or left a call, the chat showed a line like "Alice changed org.matrix.msc3401.call.member" under the "started a call" message, often several in a row. These are the behind-the-scenes updates calls use to keep track of who's in them, and they're now hidden everywhere in the chat, including when **Show room events** is turned on. The call itself still appears as "started a call".
- **The chat list shows "📞 Call" instead of that technical name** when a call update was the latest thing in a chat.

## 1.6.7

### Fixed

- **Calls from ChatCtrl now ring on the other person's phone.** When you called someone who uses Element X (on iPhone or Android), their phone only showed a "call started" message instead of the incoming-call screen, even though ChatCtrl asked it to ring. Before ringing, Element X checks that the caller is really in the call, and it couldn't read ChatCtrl's "I'm in this call" announcement because one detail it needs (which call room on the server the call uses) was missing. That happened with servers that tell apps about their call server in the newer way, as current Synapse does. ChatCtrl now always includes it, the same way Element Desktop does, so Element X sees the call and rings like a phone call.
- **Calls between two ChatCtrl phones** are fixed by the same change: ChatCtrl also checks that the caller is in the call before ringing, and couldn't read the announcement from another ChatCtrl either.

## 1.6.6

### Fixed

- **Calls from a chat with one person ring again.** When you called someone from a one-to-one chat, their phone sometimes only showed a "call started" message instead of ringing like a phone call. ChatCtrl counted anyone who had once been invited to the chat but never joined, so a single old invite made it treat the chat as a group room and start the call without ringing. Now only the people who have actually joined count, the same way Element Desktop decides, so a chat between the two of you rings the other person's phone even if an old invite is still hanging around.
- **Those chats also look like chats again.** The same old invites made some one-to-one chats appear under Rooms instead of People, show room settings (with Invite and room name options) instead of the other person's profile when you tap the name, and show their notifications as group-room notifications. They now show as a normal chat with that person everywhere in the app.

## 1.6.5

### Fixed

- **Fingerprint unlock works again after you leave the app.** Once you'd left ChatCtrl with the back gesture or by swiping home, the lock screen no longer asked for your fingerprint when you came back, and tapping **Use fingerprint** did nothing either; only the PIN worked until the app was force-closed. The fingerprint prompt was asked for while the app was still coming back on screen, and the phone dropped it without answering, which left ChatCtrl waiting for an answer that never came. Now the prompt only opens once ChatCtrl is fully back on screen, a prompt that never answered can't block the next one, and the lock screen offers your fingerprint again every time you come back to it, not just the first time after it locked.

## 1.6.4

### Security

- **Room links ask before you join.** Opening a matrix.to or matrix: link to a room you're not in joined it straight away, without asking, and a link to a room you were invited to accepted the invite. Now ChatCtrl asks **Join …?** first, with the room's name, topic and number of members when your server can show them, and the room's address so you can check where the link really goes; nothing happens until you tap **Join**, and **Cancel** drops the link. A link to a room you're invited to now opens that room's invite, where you choose **Accept** or **Decline** yourself. A link that arrives while ChatCtrl is locked waits until you unlock, and then still asks.
- **The app lock now also works during a call in picture-in-picture.** ChatCtrl never counted shrinking a call to the small picture-in-picture window as leaving the app, so it never locked during a call, however long it went on. Now it does: with **Lock again: as soon as you leave** it locks the moment the call goes to picture-in-picture, and with a lock time it counts from then. The call carries on; the small window shows a lock instead of the call, and you unlock when you open it full screen or go back to ChatCtrl.
- **Shared files can't point back to ChatCtrl's own files any more.** A share from another app with an address like "content://0@…" (with a user number in front) slipped past the check that stops other apps from making ChatCtrl read and send its own private files, such as your chat database. That form is now recognised and refused too.

### Privacy

- **No hidden dependency list in the app file any more**: the build tools used to tuck an encrypted list of the libraries ChatCtrl is built with into the APK's signature block. Only Google can read it, so nobody checking the app could see what it holds. It's now left out, the same as in the other Ctrl apps. Nothing changes in how the app works.

## 1.6.3

### Changed

- **Devices and Security & recovery use the series cards**: their rows now sit in rounded cards with a heading above each one (This device, Other devices, Verify this device, Recovery), with round icons, the same as Settings, the You page and the other Ctrl apps. Before, they were flat lists with small section labels. Everything on them works the same: tap a device for its details, rename or sign out; **Sign out all other devices** and **Manage on your account page** (with its explanation under the card) are in cards of their own; your Session ID and Session key are still copied with a tap.
- **Whole sentences instead of joined pieces, ready for translations**: thread summaries ("2 replies · latest message"), chat previews ("🖼 Image", "📎 file name"), "removed by … : reason", the chat bubble setting's summary, "Search this chat", "This is the beginning of this room", "Verify …" (now with the person's Matrix ID when they have no display name, instead of "user") and the " · " between details are now each one piece of text.

### Fixed

- **Thread summaries count correctly**: "1 reply" and "2 replies" now come from the app's plurals.

## 1.6.2

The last screens now look like the rest of ChatCtrl and the other Ctrl apps, and all text is ready for translations.

### Changed

- **Devices, Security & recovery and the other inner screens use the series top bar**: Devices, Security & recovery, Verify this device / Verify user, Recovery key, Sign in, New chat, Create room, Room info / Chat info, People, a person's Profile, Media and files, and the "Room isn't available yet" screen now have the same plain top bar (back arrow and title on the app background) as You and Settings. Before, they used a different, older bar.
- **Your profile picture looks the same as in the other Ctrl apps**: at the top right of every tab and at the top of the You page it's your Matrix avatar when you have one, otherwise the first letter of your name on a softly tinted circle in the app's colour (before, your initial in white on a randomly coloured circle). Other people keep their coloured initials in chats.
- **All text is now in one place, ready for translations.** About 500 pieces of text that were written straight into the code, including the whole chat screen (composer, message menu, polls, voice messages, typing and read indicators, attachments, link warnings), room info and members, devices, security and recovery, verification, sign-in, push setup, notifications and error messages, now come from the app's text resources. The wording stays the same.

### Fixed

- **Counts read correctly in the singular and plural**: "1 member", "1 vote", "Final results · 1 vote", "1 new message" in notifications, "Signed out 1 device" and "Sign out 1 device?" instead of "1 members", "1 votes" and so on.

## 1.6.1

The call screen is now built from source, without Google's code. Calls work exactly as before.

### Privacy

- **Element Call is now built from source**: the call screen (Element Call 0.28.0, the same release Element X bundles) used to come prebuilt from Element's Android package. ChatCtrl now builds it itself from Element Call's published source code, and every release is built that way, so what's inside is exactly what's in the source plus ChatCtrl's changes, which are public in the `element-call` folder of the repository.
- **What was removed from it**, all of it code that calls inside an app never use and that was already switched off in 1.6.0, now left out of the app entirely instead:
  - **Google reCAPTCHA** and Element Call's own **sign-up and account pages**, with their links to Google's privacy policy and terms of service.
  - **PostHog analytics**, including its lists of search engines and web crawlers (Googlebot and others).
  - **Sentry crash reporting**.
  - **Bug-report (rageshake) upload**: nothing in the call screen can send logs anywhere, and requests from other people in a call to send them your logs are ignored.
  - **Background blur**, which needs Google's MediaPipe and was never available on phones anyway.
- **What's still named "Google" in the call screen, and why**: only names, no Google code or services: the message type names of the protocol the LiveKit call service speaks (such as `google.protobuf.Timestamp`), the `x-google-…` settings in WebRTC video connection descriptions, which calls need, and Google in the Matrix library's list of sign-in providers. Nothing in the call screen contacts Google.
- **Checked on every build**: the build fails if any of the removed code comes back, and the call screen is started the way ChatCtrl starts it to check that it loads and tries to reach nothing but your homeserver.
- **Nothing changes in how calls work**: the same call screen, the same calls with Element X and Element Web, the same server setup and the same call service your homeserver announces.
- **README**: the Calls, Privacy, Build from source and License sections say how Element Call is built, which release and commit it's from, and what ChatCtrl changes. The APK carries Element Call's licence (AGPL-3.0) and a note of its source next to it.

## 1.6.0

Voice and video calls, compatible with Element X and Element Web.

### New

- **Voice and video calls** in direct chats and rooms. Tap the phone (voice, in direct chats) or camera (video) button at the top of a chat. Calls use MatrixRTC, the same calls Element X and Element Web make, so you can call anyone on your homeserver who uses them. The call screen is Element Call, the same one Element X bundles (version 0.28.0), shipped inside ChatCtrl and shown in your phone's own WebView: nothing of it is loaded from the web.
- **Join a call that's going on**: a chat with a call in progress shows a **Call in progress** banner with how many people are in it and a **Join** button (and a voice-only join in direct chats). The chat list shows a camera icon next to chats with a call going on.
- **Incoming calls ring**: when someone calls you in a direct chat, ChatCtrl rings on a full screen, also over the phone's lock screen, with **Answer** and **Decline** (in the notification too). It stops ringing when the caller hangs up, when you answer or decline on another of your devices, or after 90 seconds, and then leaves a **Missed call** notification. Declining tells the caller's phone to stop ringing. Ringing comes through the existing push through ntfy, so instant push has to be on. A call started in a group shows as a normal notification ("Started a call").
- **During a call**: mute, camera on or off, switch between the front and back camera, and pick where the sound goes (speaker, earpiece, wired headphones or Bluetooth) on the call screen. The volume buttons control the call, and the screen turns off when you hold the phone to your ear on the earpiece.
- **Picture-in-picture**: going back or home shrinks the call into a small floating window, so you can keep chatting. Closing that window hangs up.
- **Ongoing-call notification** with **Hang up**, which keeps the call going while you use other apps or the screen is off.
- **Settings › Calls**: shows whether your server is set up for calls (and which call service it uses), and on Android 14 and newer whether incoming calls may ring on a full screen, with a shortcut to allow it.
- **Calls aren't set up on your server**: if your homeserver doesn't announce a MatrixRTC (LiveKit) call service, the call button explains that instead of opening a call, with a link to the README's new **Calls** section on what Synapse, LiveKit and lk-jwt-service need.

### Changed

- **The app lock and calls**: answering a call or opening the call screen while ChatCtrl is locked shows the lock screen first; a call that's already running keeps going when the app locks (the connection to your homeserver is only closed once the call has ended); and the call screen never shows in Recents while the app lock is on. With message content hidden in notifications (the app lock's default), the ringing screen and call notifications say "Incoming call" without the caller's name or picture.
- **Permissions**: ChatCtrl can now use the camera and microphone for calls, and asks for them only the first time you start or answer a call. It also declares what Android needs for an ongoing call (a phone-call foreground service, and full-screen ringing). It doesn't get access to your phone calls or contacts.
- **Signing out** now also clears what the call screen stored on the phone.
- **README**: new Calls section (how calls work, the app lock, and the server setup for Synapse, LiveKit and lk-jwt-service), the network destinations for calls in Privacy, and Element Call's licence (AGPL-3.0). Calls are no longer listed under "Not included yet".

### Privacy

- **Calls only go through your own server's call service.** ChatCtrl asks your homeserver which MatrixRTC (LiveKit) service to use and never falls back to a public one. During a call the phone talks to your homeserver, that call service, the LiveKit server it points to, and the TURN/STUN servers that LiveKit server hands out; the call screen refuses every other web address.
- **No analytics or crash reporting in calls.** Element Call's PostHog analytics, Sentry crash reporting, bug-report upload and its fallback STUN server are all switched off, and the call WebView doesn't use Google Safe Browsing or send usage metrics. Element Call's source maps and its MediaPipe background-blur model are left out of the app, so background blur isn't offered in calls.

## 1.5.0

ChatCtrl now has the same layout as the other Ctrl apps. Your chats, encryption and settings are unchanged.

### New

- **Chats and Explore tabs** on a floating glass tab bar at the bottom of the screen, the same frosted island as in the other Ctrl apps. **Explore** is the public room directory that used to be under **New chat › Explore**: search rooms on your server or another one (such as matrix.org) and join them. On tablets and unfolded foldables the tabs are a side rail on the left, next to the chat list and the open chat.
- **Your profile picture is at the top right** of Chats and Explore. Tapping it opens the new **You** page: your picture (tap it to change it), display name, Matrix ID and server at the top, then **Account** (display name, your profile, security and recovery, devices, manage account and the homeserver address), **Settings**, **Sign out**, and **About** with the version underneath.
- **The Ctrl series look**: the same graphite colours, the Manrope typeface, rounded grouped cards, spacing and empty screens as the other Ctrl apps, with pink, the colour of ChatCtrl's icon, as its accent.

### Changed

- **Settings moved to your profile picture › Settings**, in the same grouped cards and order as the other Ctrl apps: **Appearance** (theme, wallpaper colours, chat bubbles), **Notifications**, **Privacy and security** (app lock, fingerprint, lock again, Hide in screenshots, Hide in recent apps), **Chats** (profile pictures, seen by, double-tap to react, room events, Enter sends, link previews), **Ignored people** and **Troubleshooting**. Before, tapping your picture at the top left of Chats opened one long Settings list. The You page is now the only way in.
- **Your account moved to the You page**: display name, your profile, security and recovery, devices, manage account and the homeserver address used to be in Settings › Account; **Sign out** and **About** are on the You page too.
- **Theme, Lock again, notification modes and double-tap reaction** are chosen from a sheet that slides up from the bottom, as in the other Ctrl apps, instead of a dialog.
- **Use wallpaper colours is now off by default**, so ChatCtrl uses its own colours like the other Ctrl apps. If you had turned it on yourself it stays on; otherwise turn it on again in Settings › Appearance if you prefer your wallpaper's colours.
- **The chat list** has a big "Chats" title like the other Ctrl apps' tabs, with search next to your profile picture, and the **New chat** button sits just above the tab bar. Empty screens ("No chats yet", "Pick a chat") use the series style.
- **README**: describes the tabs and the You page, and every settings path now starts with your profile picture.
- Everything else stays as it was: the shared app lock, recents staying blank while locked, Hide in screenshots and Hide in recent apps (both off by default), push through ntfy only with the 15-minute background check, the battery warnings, the two-pane tablet layout, and the chat timeline and composer.

## 1.4.2

### Security

- **With the app lock on, the recent-apps preview always stays blank**, whatever **Hide in recent apps** is set to, so it never shows what's behind the lock. Android takes that preview the moment you leave the app, before it locks.
- **README**: the App lock and privacy text now reads the same as in the other Ctrl apps.

## 1.4.1

### Changed

- **Hide in screenshots** and **Hide in recent apps** are now two separate switches in Settings › Privacy and security, both off by default. **Hide in screenshots** makes screenshots and screen recordings show a blank screen; **Hide in recent apps** makes the recent apps view show a blank card instead of the app, while screenshots still work. If you had turned on the single "Hide from recents & screenshots" (or 1.4.0's "Hide in screenshots and recent apps") switch yourself, both are on after the update.
- **The recent apps view now shows your chats unless you turn on Hide in recent apps.** Before, ChatCtrl always showed a blank card there; now it's your choice, off by default.
- **Always hidden, whatever the switches say**: the lock screen, choosing or changing the app PIN, password sign-in and the recovery key screens, because a password, PIN or key is typed or shown there.
- **README**: describes the two switches.

## 1.4.0

ChatCtrl's app lock is now the one every Ctrl app shares, with its own app PIN that also encrypts your saved sign-in.

### Changed

- **Updating with the app lock on:** the first time you open ChatCtrl, enter your old PIN (or use your fingerprint) one last time, then choose your new app PIN. You can't skip this step. The old PIN's hash and its fingerprint key are deleted as soon as the new PIN is set.
- **The app PIN needs at least 6 digits** (the old lock accepted 4), and very obvious ones like 111111 or 123456 are refused. It's chosen and changed on a full-screen PIN pad instead of a dialog, and turning the lock off asks for it too.
- **Settings > Privacy and security** replaces the App lock section, with the same rows as the other Ctrl apps: **App lock**, **Change app PIN**, **Unlock with fingerprint**, **Lock again** and **Hide in screenshots and recent apps**.
- **Lock again** has the series' choices: as soon as you leave the app (the default), after 1, 5 or 15 minutes or 1 hour away, or only when the app restarts. Your old choice carries over (30 seconds becomes 1 minute). Picking photos or files, sharing, opening a file or link, and the notification and battery settings no longer count as leaving the app, unless you stay away for more than 5 minutes.
- **Unlock with fingerprint** has to be turned on again after you choose the new PIN (**Settings > Privacy and security > Unlock with fingerprint**), because it now unlocks the key that opens your sign-in. The PIN is also needed after the phone restarts and at least every 72 hours.
- **Hide in screenshots and recent apps** now works without the app lock too, and keeps your old setting. The recent-apps screen still never shows your chats.
- **Settings are in the same order as in the other Ctrl apps**: Appearance, Notifications, Privacy and security, then Account, Chats, Ignored people and Troubleshooting, with About last.
- **Pure black theme**: **Settings > Appearance > Theme** now also has Pure black, as in the other Ctrl apps. **Material You colours** is now called **Use wallpaper colours**.
- **Forgot your PIN?** now signs out on this phone and deletes its copy of your chats and keys, even when the app can't reach your homeserver. With recovery set up, your message history comes back after you sign in again.
- **Removed the store listing files** (`fastlane/metadata/android/en-US`) that 1.3.1 added to the repo. Nothing changes in the app.

### Security

- **Your saved sign-in is encrypted with your PIN while ChatCtrl is locked** (with notifications off): the access and refresh tokens and the key to the encrypted message store can only be opened after unlocking, and the connection to your homeserver is closed while the app is locked. The key that decrypts them only exists in memory while the app is unlocked and is wiped the moment it locks.
- **With notifications on**, the background check and push still need your account while ChatCtrl is locked, so your saved sign-in then stays encrypted with the Android Keystore only, as without the app lock. Settings > Privacy and security says so, and message text stays hidden in notifications unless you choose to show it.
- **The PIN can't be guessed off the phone.** It's never stored. It's stretched with 600,000 rounds of PBKDF2 and mixed with a secret held in the phone's secure hardware (StrongBox where available). The old lock only stored a PBKDF2 hash with 120,000 rounds.
- **Wrong PINs lock the screen**: after 5 tries you wait 30 seconds, doubling with every further 5 wrong tries up to 15 minutes. Restarting the app or the phone, or changing the clock, doesn't reset the wait.
- **Fingerprint unlock can't be faked**: the fingerprint has to unlock the key that opens your sign-in, so a tampered "success" on a rooted phone doesn't open the app. Adding a new fingerprint turns fingerprint unlock off until you turn it on again with your PIN.
- **The lock and PIN screens are never in screenshots** or screen recordings, whatever "Hide in screenshots and recent apps" is set to.
- **No logs at all in release builds**: error logs, which could name a server or user, are now removed from the app too, like the other logs before.
- **One library fewer**: the app lock no longer needs the AndroidX Biometric (alpha) and Fragment libraries; it uses Android's own fingerprint prompt.

### Fixed

- **README**: describes the new app lock, and the Ctrl series table lists AdCtrl and MemoCtrl.

## 1.3.1

### New

- **Profile pictures in notifications**: message notifications now show the sender's profile picture next to their message, and the chat's picture (the group's picture, or the other person's for a direct chat) as the notification's icon, instead of a letter. This also works when the app hasn't been opened for a long time: pictures come through the Matrix SDK's own encrypted media cache on the phone, so once a picture has been seen it doesn't need the network again. A picture that can't be loaded within a few seconds never holds up the notification; the letter is shown instead.
- The 15-minute background check's notifications (used when push isn't set up) show the chat's picture too.
- Pictures are only shown when message content is shown: with app lock on, or "Show message content in notifications" off, notifications stay as plain "New message" without any picture. They're cleared from memory on sign-out, and nothing new is written to storage.

## 1.3.0

### Changed
- **Push notifications through ntfy only.** Instant push now always comes through [ntfy](https://f-droid.org/packages/io.heckel.ntfy/), and other push apps can no longer be picked. If you used ntfy before, nothing changes: your registration and your homeserver's pusher are kept as they are. If you used another push app, ChatCtrl removes its registration there and moves to ntfy automatically when ntfy is installed; otherwise instant push is off until you install ntfy and turn it on in *Settings → Notifications → Delivery*. The background check keeps running either way.
- **Pushes only go through your own ntfy server.** Your homeserver now always sends pushes to the Matrix push gateway built into your ntfy server (`/_matrix/push/v1/notify`). The public UnifiedPush gateway (`matrix.gateway.unifiedpush.org`) is no longer used as a fallback. If your ntfy server's gateway can't be found, *Settings → Notifications* shows a clear error (with a **Try again** button) instead of quietly sending pushes through another server, and a pusher left over from the public gateway is removed from your homeserver.
- **The 15-minute background check now always runs**, also when push through ntfy is on. If a push never arrives (ntfy lost its connection, or your homeserver dropped the pusher), the message still turns into a notification within about 15 minutes. Messages that already showed a notification from a push aren't shown a second time.
- **The Notifications settings warn clearly when something will stop notifications**, each with buttons to fix it:
  - **ntfy isn't installed**, with an **Install ntfy** button that opens ntfy on F-Droid. This is checked again every time you come back to the screen, so it disappears as soon as ntfy is installed.
  - **ChatCtrl is battery-restricted** (battery optimisation on, or battery usage set to Restricted), with **Allow** and **App info** buttons.
  - **ntfy is battery-restricted**: Android can then cut ntfy's connection to your ntfy server while the phone sleeps. With **ntfy's App info** (to set its battery usage to Unrestricted) and **Open ntfy** buttons.
  - **Instant push isn't working**, with the reason in full (for example "ntfy didn't answer" or a missing gateway) and a **Try again** button.
- **The "Notifications may be missed" banner** in the chat list now also appears when ntfy is battery-optimised, and its button takes you to ntfy's battery setting.
- **ntfy temporarily unavailable**: when ntfy reports that your ntfy server is down, *Delivery* now says so. Push picks up again by itself once the server is back, and the background check keeps running in the meantime.

### Fixed
- **Messages that sometimes didn't arrive as notifications.** A message pushed while ChatCtrl was still catching up on an earlier one could wait up to half a minute, plus a growing back-off delay, before it was fetched; it is now fetched right away. A message that can't be fetched yet (no network, homeserver not answering) is now tried again within 20 to 60 seconds in a separate job, so new pushes never wait behind it, and after three tries it still shows a "New message" notification instead of nothing.
- **Push setup no longer hangs on "Setting up push…"** when ntfy doesn't answer: after 30 seconds it says so and asks you to open ntfy once.

### Privacy
- **De-Googled.** The push library ChatCtrl used is gone, together with the Google crypto library (Tink) it brought along and its built-in check for Google Play services. ChatCtrl now talks to ntfy directly, contains no Google libraries or services and never contacts Google. The "ntfy on Play" button and every other mention of Google in the app are gone; ntfy is only offered from F-Droid.
- **README**: the Google-free line now reads "Google-free and de-Googled", push is described as ntfy-only with the background check as a fallback, and the setup steps are updated.

## 1.2.15

### Privacy
- **No more usage stats: ChatCtrl is now telemetry-free.** The optional anonymous usage stats are gone completely, along with the Usage stats setting in Settings and the one-time question after sign-in. The app no longer contacts VKNXWorks' stats server at all, and the settings it used are deleted from your phone when you update. ChatCtrl now only talks to your homeserver and, if you use push, your push app's server (such as your ntfy server).

### Changed
- **README**: a Screenshots section (screenshots are coming soon), and a link preview image (`.github/assets/social-preview.png`) with ChatCtrl's icon, name and summary, for when the repo is shared on Reddit, Discord or elsewhere. It also gets a "Telemetry-free" badge and tag, and a Privacy section listing exactly what ChatCtrl connects to, in place of the old Usage stats section.

## 1.2.14

### Changed
- **One About section in every Ctrl app**: Support, Report a bug, Source code and Licence (GPL-3.0), with the version underneath, at the bottom of Settings (tap your profile picture at the top of Chats). The rows are in the same order, with the same wording and icons, as in the other Ctrl apps. **Report a bug** ("Found a problem or have an idea? Open an issue on GitHub") opens ChatCtrl's issue tracker, **Source code** opens its GitHub page and **Licence** opens the GNU General Public License v3.0. The version ("ChatCtrl 1.2.14 · VKNXWorks") is shown under the section instead of in its own row.
- **Homeserver moved to the Account section.** The row showing your homeserver address (tap to copy, with the "not encrypted" badge for http:// servers) is now under Account instead of About.
- **New Troubleshooting section** with the **Connection log** and the **Matrix Rust SDK** version the app is built with, both of which used to be under About.
- **Sign out** is now just above the About section, which is the last section in Settings.

## 1.2.13

### New
- **Support ChatCtrl** under Settings → About opens VKNXWorks' GitHub Sponsors page in your browser. ChatCtrl is free and open source, and this is the place to sponsor its development if you'd like to. Settings opens when you tap your profile picture at the top of Chats; the new row is the first one under About, above Homeserver.
- The README's **Support the project** section now also points to the **Support ChatCtrl** button.

## 1.2.12

### Fixed
- **Messages that arrive after the app hasn't been used for a while are decrypted much sooner.** When a message's key hadn't reached your phone yet (it was asleep or offline when the message was sent), the app now fetches that key from your encrypted key backup straight away, instead of waiting for another device to send it. This works both for notifications and for messages you see when opening a chat.
- **"🔒 New encrypted message" notifications now update themselves.** After a push, the app keeps syncing that chat for up to 30 seconds in the background (like Element X's "opportunistic sync") so the key can come in, then fetches the message again and replaces the placeholder with the real text in the same notification, without ringing a second time.
- After any message notification, the app also keeps that chat syncing for about 10 seconds, so when you tap the notification the chat is already up to date and decrypted.

## 1.2.11

ChatCtrl is now completely Google-free. Nothing changes in how you use it.

### Privacy

- **Emoji no longer make ChatCtrl ask Google for a font.** A standard Android library inside the app asked Google Play services for a downloadable emoji font every time ChatCtrl started, which could make Google Play services fetch that font from Google. This lookup is now switched off: emoji are drawn with your phone's own emoji font. On phones without Google Play services nothing changes; on other phones, emoji can look slightly different if the phone's built-in emoji font is older.
- **Checked: ChatCtrl is Google-free.** It contains no Google Play services, Firebase, ML Kit, Google Cast or Play Core, and it doesn't load fonts or anything else from Google's servers. It also never switches server addresses by itself: it always uses the address you set up, and only you can change it.

### Changed

- **README: new Google-free line** under Requirements: works without Google Play services, contains no Google libraries that contact Google, and draws emoji with your phone's own emoji font.
- **README brought up to date with ChatCtrl 1.2.10.** The feature list no longer suggests you can send stickers (the sticker and GIF picker was removed in 1.2.1); it now says stickers and GIFs other people send still show in chats. It now also mentions swipe to reply, double-tap to react, read receipts, the six chat bubble styles, the media and files view for each chat, reply and Mark as read on notifications, member management and moderation, sharing into ChatCtrl from other apps, renaming and signing out devices, and hiding chats from Recents and screenshots. Getting started now uses the **Use another device** and **Use your recovery key** buttons by name. The Usage stats section now lists the one other server the app contacts: your push app's server, once, to check for a Matrix gateway when you turn on push. No change to the app itself

## 1.2.10

A privacy review of the new optional usage stats and of every connection the app makes. The stats are still off unless you said yes.

### Security

- **Switching usage stats off now throws away anything not yet sent.** Before, a stat recorded just before you switched them off could still be waiting in the app, and if you switched stats back on within a few seconds it could have been sent after all. Now everything waiting is discarded the moment you switch stats off, so nothing recorded before that point can ever go out.
- **Settings shows when pushes go through the public UnifiedPush gateway.** If your push app has no Matrix gateway of its own (ntfy has one), your homeserver sends pushes through the public gateway run by the UnifiedPush project. A push only ever carries the room and message IDs and an unread count, never the message, sender or room name, but it's still a third party, so *Settings → Notifications → Delivery* now says "through the public UnifiedPush gateway" when that's the case. The README explains what a push contains.

## 1.2.9

### Changed

- **New app icon, matching the rest of the Ctrl series.** The icon is now the same dark keycap as the other Ctrl apps, with two pink chat bubbles, an outlined one behind a filled one with three dots on its screen. The themed (monochrome) icon on Android 13+ home screens uses the same design.
- **All Ctrl apps in the README.** The README's Ctrl series table now lists all 14 apps. New in the table: [ArrCtrl](https://github.com/VoidedKN0X/ArrCtrl) (Radarr, Sonarr, Prowlarr, Bazarr, qBittorrent, autobrr and Cleanuparr in one app), [PaperCtrl](https://github.com/VoidedKN0X/PaperCtrl) (scan and browse documents on Paperless-ngx), [ProxCtrl](https://github.com/VoidedKN0X/ProxCtrl) (manage your Proxmox VE server) and [TrueCtrl](https://github.com/VoidedKN0X/TrueCtrl) (monitor and manage your TrueNAS server). Every app in the table is also in the [CtrlF-Droid repo](https://voidedkn0x.github.io/CtrlF-Droid/) for automatic updates.

## 1.2.8

### New
- **Optional anonymous usage stats.** After you sign in, ChatCtrl asks once whether you'd like to share anonymous usage stats. Nothing is sent unless you tap **Share stats**, and you can switch it on or off any time in **Settings › Usage stats**.
- **What's shared:** which screens you open (the kind of screen, for example the chat list, a room or Settings, never which room or person), whether you send a text, voice message, picture or file (only the kind of message), whether you use search in the chat list or inside a chat, the app version, Android version, phone model, language, phone or tablet, and whether your notifications come through push, the background check or are off.
- **What's never shared:** your homeserver, your Matrix ID or anyone else's, room names or IDs, who you talk to, what you write, send or search for, how many messages you send in any chat, or any ID that follows you between sessions. Each session gets a new random ID, and stats from before and after you switch them off and on again aren't linked.
- **Where it goes:** to VKNXWorks' own self-hosted server (Aptabase), not to Google or any analytics company. Your messages still only go to your homeserver. Builds you make from source can't send stats at all, and the setting doesn't appear in them.

### Changed
- **PrintCtrl in the Ctrl series list.** The README's table of Ctrl apps now includes [PrintCtrl](https://github.com/VoidedKN0X/PrintCtrl), the app for Bambu Lab printers through a self-hosted Bambuddy server, and Spoolman spools.
- The README has a new **Usage stats** section listing exactly what's collected.

## 1.2.7

### Fixed
- **Coming back to the app after a while in the background no longer leaves it disconnected.** While the app sits in the background Android freezes it, and the connection it had open can die without the app noticing. Each start, stop and restart of the connection now has a time limit, so one that never gets an answer can't block the others, and after more than a minute away the app always opens a fresh connection when you return instead of trusting the old one.
- The app now notices when the connection says it's running but hasn't received anything from the server for 40 seconds, and restarts it.
- When the connection keeps failing, the app now also asks the server for a completely new sync session (from the third try), since the old one may have expired during the break.
- **Last resort, automatic reload:** if the app still isn't syncing after 45 seconds on screen while the phone has a working network and your homeserver is answering, it reloads itself, exactly like force-stopping and reopening it, and reopens the chat you were in. This happens at most once every 10 minutes, so a server problem can't cause a reload loop. If app lock is on you'll be asked to unlock again.
- "Online" now means a network that Android has confirmed actually reaches the internet, so Wi-Fi without internet (or a captive portal) no longer counts as a working connection.

### New
- **Reconnect** button on the chat list's connection banner ("Offline", "Connection problem", "Can't reach the server"): reloads the app's connection on the spot, without having to force-stop it in Android's settings.
- **Connection log** in Settings › About: a record of what the connection did (going to the background and back, network changes, every start, stop and restart and how long it took). It contains no messages, names, servers or tokens. If disconnects still happen, tap it and use Copy to share what happened. It's deleted when you sign out.

## 1.2.6

### Fixed
- **The app no longer loses its connection after you switch away and come back.** Leaving ChatCtrl stopped syncing and returning started it again, but the two could overlap: if you came back before the stop had finished, the stop landed last and the app sat disconnected (no new messages, nothing sending) until it was force-stopped. Syncing is now started and stopped from a single place, one step at a time, the way Element X does it, so this can't happen any more.
- After a long break the server may have expired the app's sync session; the app now notices that the connection died and reconnects on its own, waiting a little longer after each failed try (1 second up to about half a minute) so it doesn't hammer the server.
- When Wi-Fi or mobile data comes back (for example after the phone woke up or you left a dead spot), the app reconnects as soon as Android reports a working network, instead of staying in "offline" mode.

### Changed
- Briefly switching to another app (under 3 seconds) keeps the connection open, so coming straight back doesn't need to reconnect.

## 1.2.5

### Fixed
- **Notifications no longer go missing when ChatCtrl hasn't been opened for a while.** Before, a push from ntfy had to be turned into a notification within the few seconds Android gives a sleeping app, and if the phone was in deep sleep the app had no network to fetch the message, so the notification was silently dropped. Now each push is saved first and fetched by a priority background job (the same approach Element X uses), which Android starts straight away and which keeps trying until the network is back, so the notification still arrives.
- If a message really can't be fetched after a few tries (server unreachable, message not found yet), you now get a plain "New message" notification for that chat instead of nothing. Tapping it opens the chat, and it has Mark as read.
- **Lost push registrations are repaired automatically.** Synapse quietly deletes a pusher when the push gateway reports it as unknown (for example after the ntfy server restarted), after which no pushes arrive at all. ChatCtrl now checks at every start and twice a day that the homeserver still has its pusher, and adds it back if it's gone.
- Pushes that arrived while the app couldn't handle them are picked up the next time it starts.

### New
- **Run in the background** in Settings › Notifications shows whether battery optimisation is restricting ChatCtrl, and opens Android's prompt to allow it. Restricted apps get no network in deep sleep, which is the main reason notifications go missing (Element X asks for the same permission).
- On OPPO, OnePlus and realme phones there's an extra shortcut to App info, where ColorOS keeps its own "Allow background activity" and "Auto launch" switches that can also stop notifications.
- A banner on the chat list warns when notifications are on but the app is battery-restricted, with **Allow** and **Not now**. After Not now it only comes back if a message actually had to fall back to a plain notification.
- Choosing ntfy (or another push app) in Settings now asks right away to let ChatCtrl run in the background.

## 1.2.4

### Security
- **Sign-out wipe can't be left half done**: if the app is closed (or the phone turns off) in the middle of signing out, the next start finishes the job, removing any drafts, downloaded or decrypted attachments, files waiting to upload and notification state that were left behind. Before, some of these could stay on the phone after sign-out.
- When the server signs this device out, syncing now stops before the account's data is deleted, so nothing new can be written back into the folders being removed.
- Downloaded and decrypted attachments older than a day are now also removed while the app keeps running, not only when it starts, so they don't stay around for days when the app is never fully closed.
- Error messages shown in the app now also hide tokens and passwords in the formats servers and the Matrix SDK use in JSON and debug output (for example `"access_token": "…"`), and web tokens (JWTs) used by OIDC sign-in.
- The password field when signing out other devices now tells the keyboard not to suggest, learn or remember what you type.

## 1.2.3

### Security
- **Recovery key screens are private**: the recovery key entry after sign-in, the Security & recovery screen and its dialogs (new recovery key, enter recovery key, identity-reset password) can no longer be captured in screenshots, screen recordings or screen sharing, whatever the app-lock setting.
- The recovery key and identity-reset password fields now tell the keyboard not to suggest, learn or remember what you type.
- Copying a new recovery key marks it as sensitive, so Android hides it from the clipboard preview and keyboards don't keep it in their clipboard history.
- If a recovery key doesn't work, the error message never repeats the key, and the field is cleared once recovery succeeds.
- The password sign-in screen is also protected from screenshots and recordings, and the typed password is no longer kept in Android's saved screen state.
- **Reply** and **Mark as read** on message notifications now ask you to unlock the phone first when used from the lock screen, so nobody holding your locked phone can send messages or read receipts as you.
- **Signing out now wipes everything** this device had for the account: besides the session, keys and message databases, also downloaded and decrypted attachments and voice messages, files waiting to upload, leftover databases from unfinished sign-ins, the list of already-notified chats, open notifications, link previews and pictures held in memory. Background checks stop too. The same happens when the server signs this device out, which now also drops the local push registration.
- Pictures (including ones decrypted from encrypted chats) are only ever cached in memory, never written to storage.
- Downloaded attachments are removed from the app's cache after a day, and the plain copies of files and voice messages you send are deleted as soon as they're handed to the encrypted send queue.
- Downloaded attachments are stored under a full hash of their source, so two different files can never be mixed up.
- Device-management requests and the push-gateway check no longer follow redirects (so your access token can't be forwarded to another server) and refuse oversized replies.
- Error messages shown in the app have anything that looks like a token, password or URL query removed.
- Release builds no longer write the Matrix SDK's logs, or the app's own info and warning logs, to the system log.

## 1.2.2

- Version numbers are now plain, with no build number on the end, and a new version only comes out when something in the app actually changes. Nothing else in the app has changed.

## 1.2.1

- Chat list: the time of the last message now always sits flush on the right
- **Double-tap to react**: double-tap a message to react with ❤️ (or another emoji, or off, in Settings › Appearance), with a little pop
- Quick reactions in the message menu start with the emojis you use most recently (shared with Element through your account)
- **Media and files** in chat info, for direct chats and rooms: a photo and video grid and a list of files, audio and voice messages, by month
- **Seen by**: small pictures under messages show who has read up to there; tap them for names and times (Settings › Appearance › Seen by)
- Swipe a message to the right to reply: the reply arrow fills in with a little buzz once you've pulled far enough, and the keyboard opens ready to type
- Profile pictures next to messages, in direct chats and next to your own messages too (Settings › Appearance › Profile pictures to turn off)
- Messages sent close together are grouped: the profile picture sits by the last message of the group, and only that bubble keeps its tail
- Fixed a black screen that could appear when going back or switching screens quickly, until the app was restarted
- The message box island is evenly balanced: the + and send buttons line up with the text and sit the same distance from the edges
- The "New messages" line goes away once you've read to the end, instead of staying put; marking a chat read from a notification moves it too
- "Mark as read" on every message notification, including when message content is hidden
- Removed the sticker and GIF picker, Tenor GIF search and "Add to my stickers". Stickers and GIFs other people send still show in chats
- Verification now happens right after sign-in, before your chats appear: choose **Use another device** (approve in Element or ChatCtrl and compare emojis) or **Use your recovery key**. Requests started from your other device are answered on the same screen. An unverified device is asked again on every start until it's verified
- Security hardening:
  - Plain-http homeservers need an explicit "Not encrypted" confirmation and show a badge in Settings; no silent https→http downgrade
  - Files shared into ChatCtrl must come from another app (no file: links or ChatCtrl's own files)
  - While locked, chats aren't drawn at all (nothing for accessibility services to read); the app never leaves a snapshot in recent apps
  - Message notifications show only "New message" on the lock screen; with app lock on, message content is hidden in notifications too (new setting: Show message content in notifications)
  - PIN lockout survives clock changes and reboots, with longer waits after repeated wrong PINs; new PINs need at least 6 digits (existing PINs keep working)
  - Fingerprint unlock is tied to a hardware-backed key (turn it on again once after updating)
  - Locations only open as map locations; message links are limited to web, matrix and email addresses, and a link whose text shows a different address asks before opening
  - Draft previews and the Tenor key are stored encrypted; nothing is included in Android backups or device transfers
  - Pushes for rooms you're not in are ignored
- New app icon: twin chat bubbles on deep purple, matching the other Ctrl apps; themed (monochrome) icon and notification icon updated to match
- The first-start server list now offers just matrix.org and Mozilla, plus servers you used before and custom / self-hosted addresses

## 1.2.0

- **Instant push notifications** through ntfy or any UnifiedPush app (Settings › Notifications › Delivery). Messages are fetched and decrypted on the phone; notifications are grouped per chat with inline reply and mark-as-read
- **Search inside a chat**, including encrypted chats, using an on-device index; tap a result to jump to it
- **Voice messages**: tap the mic when the message box is empty, with a live waveform; voice and audio play inline with a seekable waveform
- **Link previews** under messages (fetched by your homeserver; off in encrypted chats unless you turn it on)
- **Drafts** are kept per chat and thread, and shown as "Draft: …" in the chat list
- **Devices**: see your signed-in sessions, rename them and sign them out (password or your account page)
- **App lock** with PIN and fingerprint, lock delay and hiding from recents, same as the other Ctrl apps
- **Stickers** from Matrix image packs (yours and rooms'), "Add to my stickers" on any picture, and **GIFs**: animated playback, sending from the gallery, and Tenor search with your own key
- **Tablet and foldable layout**: chat list and conversation side by side

## 1.1.0

- Chats follow new messages as they arrive, unless you've scrolled up to read; then a badge on the jump-down button counts what's new
- The message box is now a floating frosted-glass island, like the other Ctrl apps, with replies, edits and @-mention suggestions in a small island above it
- Choose a chat bubble design in Settings › Appearance › Chat bubbles: Modern, Round, Sharp, Outlined, Vivid or No bubbles (Element Web style), each with a live preview

## 1.0.1

- After signing in on an account that already uses encryption, a "Confirm it's you" step asks you to verify the device (another device or recovery key), like Element X. Unverified devices can't get message keys, which made messages slow to decrypt or stay locked
- Messages that can't be decrypted now say when verifying or entering your recovery key would fix them, with a button to do it
- Fixed background sync running non-stop (and notification checks being skipped) when Android started the app just for a notification check

## 1.0.0

First release.

- Server picker on first start with popular public servers and custom/self-hosted addresses
- Sign-in with OAuth (Matrix Authentication Service, including registration), password or SSO
- Room list with filters, search, invites and quick actions
- Timeline with rich messages, media, polls, threads, replies, edits, reactions, read receipts and typing
- Attachments, mentions, polls and shares from other apps
- Create rooms, start DMs, explore and join public rooms, matrix.to links
- Room and member management, profiles, ignore, moderation
- End-to-end encryption with emoji verification, recovery key and identity reset
- Settings for profile, notifications, appearance; background notifications every ~15 minutes
