# Security

This mod touches your Minecraft session token, in exactly one place. A mod that does
that starts out presumed guilty, and the way to answer is not to ask for trust but to
make the code short enough to read. This file says where to look. Every claim below
points at a file, and if a claim and its file ever disagree, the file is right and
that is a bug to report.

## What the mod reads

The session's **access token**, and nothing else of the session. It is read when you
press **Apply** in the export window, and at no other moment: not at startup, not on
a timer, not in the background.

- [`GameSession`](src/main/java/fr/clixmods/mcsc/mod/account/GameSession.java) is the
  only code that reads it. It is package-private, so nothing outside
  `fr.clixmods.mcsc.mod.account` can reach it, and the only public way into that package
  is [`AccountSkin`](src/main/java/fr/clixmods/mcsc/mod/account/AccountSkin.java).
- The token is passed as a method argument to `MojangSkins.upload` and is never stored
  in a field, a file, or a cache.

## Where the token goes

To **one address**, and it is a Mojang one:

```
https://api.minecraftservices.com/minecraft/profile/skins
```

That is the call the official launcher makes to change a skin. It is a single constant,
[`MojangSkins.ENDPOINT`](src/main/java/fr/clixmods/mcsc/mod/account/MojangSkins.java),
and `Authorization` is set in one place in the whole code base, the request built in
that same file. Uploading happens once per press of the button, and the button locks
between two uploads.

## What the mod never does with it

- **It never sends the token to the MC Skin Creator back-end.** The back-end client,
  [`McscApi`](src/main/java/fr/clixmods/mcsc/mod/remote/McscApi.java), sets no
  `Authorization` header and has no access to `GameSession`.
- **It never logs it.** Nothing in `MojangSkins` logs a header, a body or a request.
  A failed upload raises an exception that carries an HTTP status and nothing else,
  and the log line in `AccountSkin` receives that exception, never the request.
- **It never writes it to disk**, and so it cannot end up in a crash report through
  a file the mod wrote.
- **It never uses it to read anything.** The check that the account is wearing the
  skin you applied,
  [`WornSkin`](src/main/java/fr/clixmods/mcsc/mod/account/WornSkin.java), asks
  Mojang's public session server for the public profile, with no token and no
  `Authorization` header.
- **It stays silent when the session cannot upload.** A session without an Xbox user
  id and a token (an offline one, for instance) gets no Apply button and a message
  saying why.

You can check the first ones yourself: search the repository for `getAccessToken` and
`Authorization`. `getAccessToken` appears only in `GameSession`, and `Authorization` only in `MojangSkins`.

## What the mod does on a server

The mod can be installed on a server, where it does one thing: show everyone the skin a player
has just applied. The two halves talk through one command, `/mcskincreator refresh <texture>
<model>`, sent by [`ServerNotice`](src/main/java/fr/clixmods/mcsc/mod/account/ServerNotice.java)
after Mojang has accepted a skin, and only to a server that lists that command.

- **The token never goes to the server.** The command carries the public name of the texture and
  the word `classic` or `slim`, and nothing else.
- **The server does not believe the client.** It asks Mojang for the profile of the account the
  player is connected with, and
  [`SignedSkin`](src/main/java/fr/clixmods/mcsc/mod/server/SignedSkin.java) refuses a skin that
  is not signed by Mojang for that very account. A player can change nobody's skin but their
  own, and only to the one their account wears.
- **It cannot be flooded.** [`LookupPlan`](src/main/java/fr/clixmods/mcsc/mod/server/LookupPlan.java)
  allows one look every 5 seconds and 60 an hour for a player, whatever they send.
- **It can also carry the skins that follow the game**, for the players who chose to show them. The
  pixels then go to the server and from there to the players who have the mod, and nowhere else:
  not to Mojang, not to the MC Skin Creator site. Nothing of the session goes with them.
  - A player speaks for themselves alone, and
    [`SkinImage`](src/main/java/fr/clixmods/mcsc/mod/server/SkinImage.java) takes 64 by 64 pixels
    and nothing else: not a picture file, so there is no decoder to attack, and never more memory
    than one skin. The client checks what it receives the same way.
  - [`SharedLooks`](src/main/java/fr/clixmods/mcsc/mod/server/SharedLooks.java) bounds it: 16 images
    kept for a player, one change a second, four images a second each way. All of it goes when the
    player leaves, and nothing is written to disk.
  - **Nobody checks what these skins show**, Mojang included. A player stops seeing them by
    unticking *See the other players' automatic skins*. A server stops carrying them with
    `"automaticSkins": false` in `config/mcskincreator/server.json`.
- The server's only address is `https://sessionserver.mojang.com/session/minecraft/profile/`,
  through the game's own library, with the player's public UUID. It stores nothing.

## Every address the mod talks to

| Address | What for | Carries |
|---|---|---|
| `https://mcskincreator.app/api/v1` | the catalogue, the atlases, search, credits, and the front-view picture of a skin | the skin project, to be drawn (the server keeps nothing). No identifier, **no token.** |
| `https://api.minecraftservices.com/minecraft/profile/skins` | applying a skin to your account | the session token and the PNG, **only when you press Apply** |
| `https://sessionserver.mojang.com/session/minecraft/profile/` and `textures.minecraft.net` | reading the skin an account is wearing, yours or a player's you look up | the account's public UUID, nothing of the session |
| `https://api.mojang.com/users/profiles/minecraft/` | finding the UUID of a player you look up | the name you typed, nothing of the session |
| an image's address you type in the import window | reading a skin from it | nothing. **Only when you press Find**, over https, and never to an address of your own machine or network, a redirect included |

The Minecraft server you are playing on is not in that table, because the mod opens no
connection to it: on a server that has the mod too, and on no other, it sends the 3D hat you
wear and its colours over the game's own connection, and receives the other players'. The
server hands them to the players who have the mod, keeps them until you leave and writes
nothing down. Both ends treat what arrives as hostile: see
[`SharingMessages`](src/main/java/fr/clixmods/mcsc/mod/sharing/SharingMessages.java) and
[`SharingRoom`](src/main/java/fr/clixmods/mcsc/mod/sharing/SharingRoom.java).

The back-end address can be replaced with `-Dmcskincreator.api=…` or the
`MCSKINCREATOR_API` environment variable, which is a developer setting; nothing in
the mod sets it. The token goes to the Mojang endpoint above whatever that address is.

## What is stored on your disk

| File | Where | What it holds |
|---|---|---|
| `mcskincreator/skins/` | the game's `config/` folder | your saved skins, one file each, and the picture drawn for the list. They are stored here and nowhere else. |
| `mcskincreator-project.json` | the game's `config/` folder | the skin you are editing, so it survives a restart |
| exported PNGs | the game's `mcskincreator/` folder | the skins you chose to export |

Nothing else is written. In particular there is nothing that resembles a credential
in any of them. Nothing you save is sent to a server, and the mod sends no identifier:
an older `mcskincreator-client.txt` is no longer read and can be deleted.

## Reporting a vulnerability

Please **do not open a public issue** for something exploitable. Use GitHub's private
report instead:
[report a vulnerability](https://github.com/MC-Skin-Creator/mcskincreator-mod/security/advisories/new).

You will get an answer within **7 days**, and a fix or a stated plan within
**30 days** of a confirmed report. Reports are credited unless you ask otherwise.

The most useful report is a path by which the session token reaches anything other
than the Mojang endpoint above — that is the one promise this mod is built around.
Anything that contradicts a claim in this file counts, even if it is not exploitable.

## Supported versions

Only the latest release, and the latest pre-release after it, receive fixes.
