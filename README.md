# dagbric

runs [daggry](https://github.com/graypfroot/daggry-api) mods on fabric, so you can have them next to your fabric mods.

it's a normal fabric mod with [daggry-loader](https://github.com/graypfroot/daggry-loader) inside. if you don't need fabric mods, use daggry-loader on its own.

## install

1. install [fabric](https://fabricmc.net/use/installer/) for minecraft 26.4.1, 1.21.1 or 1.20.1. if you already have it, make sure the loader is 0.19.5 or newer
2. get the [jar for that version](https://github.com/graypfroot/dagbric/releases/latest), like `dagbric-1.21.1.jar`, and put it in your `mods` folder
3. put daggry mods, the `.java` files, in the same folder

you don't need fabric api for it. if you use it anyway, it may want an even newer fabric loader. don't use it together with the `-javaagent` part from daggry-loader, it's one or the other.

how to write mods is in the [docs](https://github.com/graypfroot/daggry-api/blob/main/docs/README.md). everything in there works the same here, live reload too.

on a fabric server it works the same way, put the jar and the mods with their picture folders in the server's `mods` folder. the server needs a jdk. [what players need](https://github.com/graypfroot/daggry-api/blob/main/docs/multiplayer.md#who-needs-what).

java edition 26.4.1, 1.21.1 and 1.20.1. all tested with fabric api and sodium. more versions are planned.

## older versions

the same mod file works on every version, as long as the blocks and items it uses exist there. a few things are different on 1.21.1 and 1.20.1:

- mods can't use minecraft's own classes, only `daggry.api`. their names are scrambled in those versions
- 1.21.1 runs on java 21 and 1.20.1 on java 17, so newer java features won't compile
- on 1.20.1 items stack to 64 at most, even if you set more
- `like` only knows items from that version, `copper_sword` isn't in the old ones
- on 1.20.1 a recipe can make more than fits in a slot
- hoppers don't put your food in composters, and villagers don't pick it up
- a pickaxe works on every wall, no matter what `tool` says
- `#dirt` has grass blocks in it there. on 26.4.1 it doesn't, so write `grass_block` too
- if two things use the same key, only one of them gets it

## build

needs java 25, and fabric opened at least once for the minecraft version you build.

```
git clone https://github.com/graypfroot/daggry-api
git clone https://github.com/graypfroot/daggry-loader
git clone https://github.com/graypfroot/dagbric
cd dagbric
java Build.java 26.4.1
java Build.java 1.21.1
java Build.java 1.20.1
```

for 1.21.1 and 1.20.1 it also gets a list of names from mojang, less than 10 MB each. that stays in `build` and isn't part of the jar.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft. Not part of fabric either.
