# Security

This mod touches your Minecraft session token, in exactly one place. A mod that does
that starts out presumed guilty, and the way to answer is not to ask for trust but to
make the code short enough to read. This file says where to look. Every claim below
points at a file, and if a claim and its file ever disagree, the file is right and
that is a bug to report.

## What the mod reads

The session's **access token**, and nothing else of the session. It is read when a skin is
sent to your account, which starts from a button and from nothing else: **Apply** in the
export window, or **Prepare and show them** for the automatic skins, see below. Never at
startup.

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
that same file. **Apply** sends one skin, a minute at least after the one before.

**Showing your automatic skins to the other players is the one press that sends several.**
Mojang signs only what an account wears, so
[`SkinPreparation`](src/main/java/fr/clixmods/mcsc/mod/account/SkinPreparation.java) puts each
skin on your account once, a minute apart, reads its signed public profile, then puts your own
skin back. The window says so before it starts, and it can be stopped. Your own skin is written
to `config/mcskincreator/skin-to-put-back.json` before anything is sent, so a game that stops
halfway offers to put it back the next time the editor opens.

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
- **It can also show skins that follow the game**, when the player asked for it. The client then
  sends the property Mojang signed, in several `/mcskincreator keep` commands, and one short
  `/mcskincreator wear` at each change
  ([`ShownToOthers`](src/main/java/fr/clixmods/mcsc/mod/account/ShownToOthers.java)). It is the
  text of a public profile. The server checks it with the same `SignedSkin`, so a player can only
  wear what their own account has worn, and
  [`WearPlan`](src/main/java/fr/clixmods/mcsc/mod/server/WearPlan.java) allows one change every
  5 seconds and 240 an hour. A server refuses it all with `"automaticSkins": false` in
  `config/mcskincreator/server.json`.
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
