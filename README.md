# dagbric

runs [daggry](https://github.com/graypfroot/daggry-api) mods on fabric, so you can have them next to your fabric mods.

it's a normal fabric mod with [daggry-loader](https://github.com/graypfroot/daggry-loader) inside. if you don't need fabric mods, use daggry-loader on its own.

## install

1. install [fabric](https://fabricmc.net/use/installer/) for minecraft 26.4.1
2. put [dagbric.jar](https://github.com/graypfroot/dagbric/releases/latest) in your `mods` folder
3. put daggry mods, the `.java` files, in the same folder

you don't need fabric api for it. if you use it anyway, it wants a recent fabric loader, so take the newest one. don't use it together with the `-javaagent` part from daggry-loader, it's one or the other.

how to write mods is in the [docs](https://github.com/graypfroot/daggry-api/blob/main/docs/README.md). everything in there works the same here, live reload too.

java edition 26.4.1 and singleplayer only for now. tested with fabric api and sodium.

## build

needs java 25, minecraft 26.4.1 and fabric, both opened at least once.

```
git clone https://github.com/graypfroot/daggry-api
git clone https://github.com/graypfroot/daggry-loader
git clone https://github.com/graypfroot/dagbric
cd dagbric
java Build.java
```

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft. Not part of fabric either.
