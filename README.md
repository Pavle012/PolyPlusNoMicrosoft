# PolyPlusNoMicrosoft

This is a fork of the PolyPlus mod (the OneClient online features) which allows login with Discord instead of Microsoft. 

## Currently working features:

### Friends and chat

Open the Social menu with `Shift+K`, or from the lobby.

- Add friends by username
- Direct messages and group chats
- Block players
- See your world invites and rejoin worlds you were invited to

### Cosmetics

Capes, wings, head and face items, gloves, feet, auras, back and shoulder items, plus pets on modern versions and emotes from an emote wheel.

- Try things on in the wardrobe and buy new ones from the marketplace
- Choose whose cosmetics you see for each type: everyone, friends only, just yourself or nobody
- A badge on nametags and in the tab list shows who else uses PolyPlus

### The lobby

The main menu is a live 3D lobby made from places you've played. While you play, PolyPlus saves scenes from your worlds and servers, and the lobby rebuilds one behind the menu and puts your player in it.

- Pages for multiplayer, singleplayer, your wardrobe, the cosmetics marketplace, friends, stats and news from the Polyfrost blog
- Browse and watch your Replay Mod or Flashback recordings from the Replays page
- Pick how the scene reveals itself, what time of day it shows and which music plays
- Save the spot you're standing on as a scene, rename scenes and pin the one you like most
- Switch to the classic PolyPlus main menu (Quickplay, featured servers and a player preview) or back to vanilla

### Pause screen

The pause screen shows your player next to the menu and has shortcuts to the wardrobe, your party and your replay recording. There's a compact style too, or you can keep the vanilla one with PolyPlus's buttons beside it.

### Chat emoji

Type a shortcode like `:sob:` and it turns into an emoji. You get suggestions while you type, and there's a picker next to the chat box.

### Extras

- A first launch setup screen for toggle sprint, motion blur, GUI scale and other OneClient mods
- A branded loading screen
- A warning when your memory allocation is hurting performance
- A raw input switch in the controls screen (1.8.9)


## Partially implemented features:

### Parties but without voice chat yet

Start a party with your friends and it follows you between worlds and servers.

  These do work:
- Play Together moves everyone to the leader's server or hosted world
- Your party sees your lobby scene, and you can share your own captures with them
- Ping blocks, players and dropped items with middle click, or hold it for a wheel of ping types

  Not working yet:
- Voice chat for the whole party, with voice activity or push to talk (`V`)
- Proximity mode, where you hear party members from the direction they're standing in

## Not working at all yet:

### Host a world

Pick a world from the main menu, or use the button that replaces "Open to LAN", and your friends can join without any port forwarding (they need PolyPlus too).

- Choose the game mode and whether cheats are allowed
- Invite single friends, a group or your party
- Share your resource pack with everyone who joins using `/polyplus sharepack`
- Works with Simple Voice Chat
- Regular LAN hosting is still there

PolyPlus doesn't work together with Auto Reauth or with wWaypoints older than 0.9.0.

## Supported versions

- Minecraft 1.8.9 on Ornithe.
- Minecraft 1.21.1, 1.21.11, 26.1-26.3, and 26.4 on Fabric.

PolyPlus needs [OneConfig](https://modrinth.com/mod/oneconfig), the Compose Multiplatform mod and Fabric Language Kotlin. The Fabric builds also need Fabric API.
