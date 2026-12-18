# Changelog

# 2.0.1

## Additions
- Added Minecraft 26.4 and 26.4.1

# 2.0.0

## New flight
- Birds use the new Boids Reforged 2.0 flocking: smooth turns, flocks that stay together, and any bird can take the lead and steer the flock somewhere new
- Birds bank into turns, tilt up when climbing and down when diving, and alternate between flapping and gliding instead of flapping nonstop
- Flocks have moods: calm flocks drift low over the treetops, travelling flocks fly faster and higher. The whole flock shares one altitude
- Birds look at the terrain ahead and climb before hills and ridges instead of flying into them, then glide back down. Trees and cliffs in front of them are avoided

## Perching
- Tired flocks land together in trees or on the grass, fold their wings and rest, look around, then take off together and fly on
- Perched birds scatter when a player walks up, when one of them is hurt, or when a cat, ocelot, fox or phantom comes close (data tag `#birds:bird_predators`). Panic spreads through the flock

## Fixes
- Fixed the crash on Fabric when the other Boids mod (same `boids` mod id) was installed instead of Boids Reforged. Birds now requires Boids Reforged 2.0.0 or newer and the loader tells you which mod is missing instead of crashing
- The spawn weight and group size settings did nothing (spawns were hardcoded to weight 50, groups of 7-10). They now apply on Fabric, Forge and NeoForge
- Flight, flocking and speed settings now apply to birds already in the world instead of only to newly spawned ones
- Removed leftover debug code and a cooldown timer that never did anything
- Birds no longer take fall or suffocation damage

## New
- Birds scatter away from nearby players they can see and from whatever hurt them (new Behavior tab)
- Birds now also spawn in birch forests, dark forests, plains, sunflower plains, meadows, cherry groves and taiga
- `/birds config reload` command for servers
- A spawn weight of 0 disables natural spawning
- New turn rate option
- Added Minecraft 26.2 and 26.3 support. On 26.3, Fabric Loader 0.20.1 or newer is required

## Config
- Existing `config/birds.json5` files are upgraded automatically: values you changed are scaled to the new flight model, values you left alone move to the new defaults, and the new options are added
- The default height offset is now 8 blocks above the treetops instead of 15
- Spawn settings apply to worlds loaded after the change
