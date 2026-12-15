# Game design patterns

Every pattern lives in its own Java package. Non-pattern code (map, loot, Swing client, WebSocket
code, `GameServer`, `BotController`) is in package `game`. The repository has three demo classes,
`prototype.PrototypeDemo`, `flyweight.FlyweightDemo` and `proxy.ProxyDemo`; the other outputs quoted below were captured from throwaway demo runs of the
classes described.

| Requirement | Package | Implementation and evidence |
| --- | --- | --- |
| a. Singleton, thread-safe | `singleton` | `Logger`; a 200-thread run saw one instance (see below). |
| b. Factory, 3+ classes | `factory` | abstract `WeaponFactory` (factory method `createWeapon()`) → `PistolFactory`, `AssaultRifleFactory`, `ShotgunFactory`, `LaserFactory`. |
| c. Abstract Factory, 2+ factories × 3 classes | `abstractfactory` | abstract class `AbstractFactory`; `CombatFactory` and `TrainingFactory` each produce 3 player classes. |
| d. Strategy, 4+ classes | `strategy` | `Sneak`, `Walk`, `Sprint`, `Dash` (`MovementStrategy`); `Pistol`, `AssaultRifle`, `Shotgun` (`WeaponStrategy`). |
| e. Observer, sequence diagram | `observer` | `PlayerSubject`, `PlayerObserver`, `PlayerEvent`; diagram below. |
| f. Builder, 2+ concrete builders | `builder` | `PlayerBuilder`; `CombatPlayerBuilder`, `TrainingPlayerBuilder`; the concrete factories use them as clients. |
| g. Adapter, different method counts | `adapter` | `LaserGunAdapter` (4-method `WeaponStrategy`) wraps `LegacyLaserGun` (6 methods). |
| h. Prototype, deep vs shallow, addresses | `prototype` | `Bullet`, `BulletModifiers`, `CopyMode`; `PrototypeDemo` prints the addresses (identity hashes) of the copies; output below. |
| i. Decorator, 3+ levels | `decorator` | `Logging(DamageBoost(RapidFire(Pistol)))`. |
| j. Command with `undo()` | `command` | `MoveCommand`, `ShootCommand`, `SwitchMovementCommand`; `CommandInvoker`. |
| k. Facade, 2+ clients, 3+ subsystems | `facade` | `GameFacade` (server side) with clients `game.GameServer` and `game.BotController`; `ClientFacade` (client side) hides the connection; details below. |
| l. Bridge, 2+ abstractions, 2+ implementations | `bridge` | `Player` → `HeavyPlayer`/`NormalPlayer`/`LightPlayer`; `Armor` → `NoArmor`/`KevlarArmor`/`PlatedArmor`. |
| m. Template Method, 2+ concrete classes (`final` or `sealed`) | `templatemethod` | abstract `BulletWeapon` with the `final` template method `fire()`; 3 `final` concrete classes `strategy.Pistol`, `strategy.AssaultRifle`, `strategy.Shotgun`. |
| n. Iterator, 3+ classes over different data structures | `iterator` | `GameIterator` (`hasNext`, `next`, `reset`); `PlayerMapIterator` (hash map), `ListIndexIterator` (array list), `WallGridIterator` (2D array). |
| o. Visitor, 3+ visitors | `visitor` | elements `Player`, `Bullet`, `Loot` (`GameObject.accept`); visitors `StateEncoderVisitor`, `MatchStatisticsVisitor`, `NearestTargetVisitor`. |
| p. Chain of Responsibility, chain of 4+ elements | `chain` | abstract `LootHandler` with a `successorsList` and the `final` forwarding method `handleRequest()`; 5 handlers `AmmoLootHandler` → `HealthLootHandler` → `RapidFireLootHandler` → `DamageBoostLootHandler` → `ShieldLootHandler`, built by `LootChain`; client `Player.collectLoot`. |
| q. Memento, secure restore | `memento` | narrow interface `PlayerMemento` (no methods); private wide interface `WideMemento` and private memento records nested in originator `Player`; `restore()` accepts only the player's own mementos; caretakers are the commands and `CommandInvoker`; client `GameFacade`. |
| r. State, 4+ states, state diagram | `state` | `PlayerState`; `SpawnProtectedState`, `NormalState`, `WoundedState`, `DeadState`; context `Player`; diagram and comparison with Strategy below. |
| s. Flyweight, speed and memory measurements | `flyweight` | `Tile`, `TileType`, `TileFactory`: the 2400 map tiles share 2 objects; `FlyweightDemo` measures memory and speed. |
| t. Interpreter, console commands | `interpreter` | `Expression` with 2 nonterminal and 6 terminal expressions; `CommandParser`, `Context`; client `game.ServerConsole`. |
| u. Mediator, 3+ different classes, vs Observer | `mediator` | `MatchMediator`, `ServerMatchMediator`; colleagues `GameServer.Client`, `BotController`, `ServerConsole`; comparison with Observer below. |
| v. Composite | `composite` | component `BotUnit`, leaf `Bot`, composite `BotSquad` (holds bots or squads); client `game.BotController`; a squad chases one shared target. |
| w. Proxy, speed and memory measured | `proxy` | subject `GameService`, real subject `facade.GameFacade`; protection proxy `ClientGameProxy` (one per connection, in `game.GameServer`); virtual proxy `LazyGameProxy` (delayed creation); measurements by `ProxyDemo` (below). |

`Player`, `PlayerType` and the three player classes are in `bridge` because they are the Bridge
abstraction. `Bullet` is in `prototype`. State they expose (`Player.health`, `Bullet.damage`, ...)
is public so the other packages can use it.

## Singleton

`Logger` is created by a `static final` field initializer. The JVM runs class initialization exactly
once under a lock, so no thread can see two instances or a half-built one; `log` is `synchronized`
so concurrent lines never interleave. A run that started 200 threads behind a latch, released them
together, and checked the result gave:

```text
Threads released simultaneously: 200
Distinct Logger instances seen:  1 (identity 4af0c6a9)
Log lines written / intact:      200 / 200
PASS: one instance, no interleaved output
```

## Prototype

`Bullet implements Cloneable`; its nested `BulletModifiers` (`damageBonus`) is the
reference field whose copying differs between modes.

- `shallowCopy()` is `super.clone()`: the copy **shares** the `BulletModifiers`.
- `deepCopy()` is `shallowCopy()` plus `modifiers.copy()`: the copy owns its own.
- `copy(id, ownerId, x, y, angle)` uses the static, runtime-switchable
  `Bullet.getCopyMode()` / `setCopyMode()` (default `DEEP`), then sets id, owner, position,
  `alive = true`, and velocity from `angle × hypot(vx, vy)`.
- `effectiveDamage()` = `damage + modifiers.getDamageBonus()`; the server applies it on hit.

### Demo: comparing shallow and deep copies

`prototype.PrototypeDemo` copies one `Bullet` with `shallowCopy()`,
`deepCopy()` and `copy()`, prints the "address" of every bullet and of its nested `BulletModifiers`, then
changes the shallow copy's `BulletModifiers` and prints again:

```bash
javac -d out prototype/*.java game/World.java game/Loot.java game/LootType.java   # or compile everything
java -cp out prototype.PrototypeDemo deep      # Bullet.copy() deep-copies (default)
java -cp out prototype.PrototypeDemo shallow   # Bullet.copy() shallow-copies
```

Java does not expose real memory addresses, so the identity hash code (`System.identityHashCode`, shown as hex)
stands in for the address: the same value means the same object. The values differ from run to run, but the
equalities do not. Captured output, `deep` mode (original has damage 25 + bonus 5 = 30):

```text
Copy mode used by Bullet.copy(): DEEP
-- before mutation
original  bullet=0x14dad5dc modifiers=0x0c387f44 effectiveDamage=30
shallow   bullet=0x232204a1 modifiers=0x0c387f44 effectiveDamage=30
deep      bullet=0x4aa298b7 modifiers=0x7d4991ad effectiveDamage=30
copy()    bullet=0x28d93b30 modifiers=0x1b6d3586 effectiveDamage=30
-- after shallow.modifiers().setDamageBonus(99)
original  bullet=0x14dad5dc modifiers=0x0c387f44 effectiveDamage=124
shallow   bullet=0x232204a1 modifiers=0x0c387f44 effectiveDamage=124
deep      bullet=0x4aa298b7 modifiers=0x7d4991ad effectiveDamage=30
copy()    bullet=0x28d93b30 modifiers=0x1b6d3586 effectiveDamage=30
-- shares the original's BulletModifiers object?
shallow: true
deep:    false
copy():  false
```

Same program in `shallow` mode (only the `copy()` rows differ from the run above):

```text
Copy mode used by Bullet.copy(): SHALLOW
-- before mutation
original  bullet=0x14dad5dc modifiers=0x0c387f44 effectiveDamage=30
shallow   bullet=0x232204a1 modifiers=0x0c387f44 effectiveDamage=30
deep      bullet=0x4aa298b7 modifiers=0x7d4991ad effectiveDamage=30
copy()    bullet=0x28d93b30 modifiers=0x0c387f44 effectiveDamage=30
-- after shallow.modifiers().setDamageBonus(99)
original  bullet=0x14dad5dc modifiers=0x0c387f44 effectiveDamage=124
shallow   bullet=0x232204a1 modifiers=0x0c387f44 effectiveDamage=124
deep      bullet=0x4aa298b7 modifiers=0x7d4991ad effectiveDamage=30
copy()    bullet=0x28d93b30 modifiers=0x0c387f44 effectiveDamage=124
-- shares the original's BulletModifiers object?
shallow: true
deep:    false
copy():  true
```

What the numbers show:

| | Bullet object | `BulletModifiers` object | Objects created per copy | Mutating the copy's modifiers |
| --- | --- | --- | --- | --- |
| shallow copy | new address | **same address as the original** | 1 | changes the original too (30 → 124) |
| deep copy | new address | **new address** | 2 | original unchanged (30) |

Every copy gets a new `Bullet` address. Only the nested object tells the modes apart: a shallow copy
copies the reference (one shared `BulletModifiers`), a deep copy copies the object behind it. In the game
this matters because a weapon owns one prototype and every shot is a copy of it. With `DEEP` (the default)
`DamageBoostDecorator` can set a bonus on a fired bullet without touching the weapon's prototype; with
`SHALLOW` the same call would raise the damage of every later bullet from that weapon.

**Changing the implementation (defense cheat sheet).** Everything is in `prototype`:
- switch the mode for the game or the demo: `Bullet.setCopyMode(CopyMode.SHALLOW)` or the demo argument;
- add another nested mutable field: put it in `BulletModifiers`, copy it in `BulletModifiers.copy()` (that is what
  makes `deepCopy()` deep), and print it with `address(...)` in `PrototypeDemo`;
- make `copy()` always deep or always shallow: change the one `copyMode == CopyMode.SHALLOW ? ... : ...` line in `Bullet.copy`;
- the copy's identity (id, owner, position, velocity, `alive`) is set in `Bullet.copy`, not in the two copy methods.

## Bridge

Abstraction: `Player` holds an `Armor` (`getArmor` / `setArmor`, default `NoArmor`) and builds two
behaviours from its primitives. `damage()` applies `armor.absorb(amount)`; `effectiveSpeed()` is
`speed * (1 - armor.speedPenalty() * armorEncumbrance())`. Refined abstractions: `HeavyPlayer`,
`NormalPlayer`, `LightPlayer`; each overrides `armorEncumbrance()` to decide how much of the armor's
speed penalty it feels (Heavy 0.0, Normal 1.0, Light 1.5). Implementors: `NoArmor` (100% damage passes,
no slowdown), `KevlarArmor` (75%, -10% speed, durability 80), `PlatedArmor` (50%, -25% speed,
durability 120); damage rounds up, so a hit never becomes 0. Both dimensions affect the outcome and neither can be folded into the other
(a 40-point hit, and effective speed in pixels per tick):

```text
              None                     Kevlar                   Plated
HeavyPlayer   40 (80/120)   2.56       30 (90/120)   2.56       20 (100/120)  2.56
NormalPlayer  40 (60/100)   3.20       30 (70/100)   2.88       20 (80/100)   2.40
LightPlayer   40 (40/80)    3.84       30 (50/80)    3.26       20 (60/80)    2.40
```

Cells are damage taken (HP left / max HP) and speed (while the armor is intact). Armor is a trade-off that depends on the class: a
Heavy gets the protection for free, a Normal pays the full slowdown, and a Light in plated armor loses its
speed advantage entirely.

Durability: `Armor` also exposes `onHit(damage)`, `durability()` and `maxDurability()`. `Player.damage()`
asks the armor to `absorb` the hit, then calls `armor.onHit(damage)`, which wears the armor down by the full
damage of the hit (each concrete armor keeps its own durability counter). Once durability reaches 0 the armor is broken: it stops absorbing damage and stops slowing
its wearer, and the player gets an `ARMOR_BROKEN` event ("Armor broken!"). A 20-damage hit sequence on a
Normal player in Kevlar: 15, 15, 15, 15 damage taken (durability 60, 40, 20, 0), then the armor breaks and
the following hits do the full 20. `NoArmor` has no durability.

The armor is chosen on the spawn and death screen (`ArmorType`: `NONE`, `KEVLAR`, `PLATED`) and travels in
`SPAWN|TYPE|WEAPON|ARMOR`. The server sends `armor,durability,maxDurability` for every player in `STATE`, and the
client shows them as a durability bar above each player and as an "Armor: Kevlar 35/80" line with a bar in the HUD.

**Bridge vs Strategy vs Adapter**

| | Bridge | Strategy | Adapter |
| --- | --- | --- | --- |
| Intent | Split an abstraction from its implementation so **both hierarchies** grow independently (3 player classes × 3 armors, not 9 subclasses). | Make **one algorithm** of a context swappable at runtime. | Make an **existing, incompatible** class usable through the interface a client expects. |
| Structure | Abstraction (`Player`) holds an implementor (`Armor`); the abstraction itself has refined subclasses. | Context holds a strategy; the context has no hierarchy of its own that varies with the strategy. | Adapter implements the target and wraps the adaptee. |
| When decided | Up front, at design time. | Up front, to allow runtime swapping. | After the fact, because the adaptee already exists and cannot change. |
| Here | `Player`/`Armor`: the armor is chosen by the builder; class and armor vary separately and combine (damage and speed). | `Player`/`MovementStrategy`: movement is swapped whenever the client's key changes. | `LaserGunAdapter`/`LegacyLaserGun`: a legacy 6-method API presented as a 4-method `WeaponStrategy`. |

In short: Strategy swaps behaviour behind one interface, Adapter converts one interface into another,
and Bridge keeps two independently varying dimensions from multiplying into a class explosion.

## Decorator

`WeaponStrategy` is the component; `WeaponDecorator` holds `protected final WeaponStrategy
wrappee` and delegates all four methods. `LoggingWeaponDecorator` logs through
`Logger.getInstance()` before and after `fire`; `RapidFireDecorator` halves
`shootingDelay()`; `DamageBoostDecorator` sets a +10 damage bonus in the `BulletModifiers` of every bullet it returns
(`Bullet.effectiveDamage()` = damage + bonus), so the bullet's nested object carries real state.
Wrapping a `Pistol` in three decorators, one level at a time, gave:

```text
level  weapon                                              delay  damage
0      Pistol                                              325 ms    25
1      RapidFire(Pistol)                                   162 ms    25
2      DamageBoost(RapidFire(Pistol))                      162 ms    35
3      Logging(DamageBoost(RapidFire(Pistol)))             162 ms    35
```

## Abstract Factory

```java
abstract class AbstractFactory {
    abstract Player createHeavy(int id, double x, double y, WeaponType w, ArmorType a);
    abstract Player createNormal(int id, double x, double y, WeaponType w, ArmorType a);
    abstract Player createLight(int id, double x, double y, WeaponType w, ArmorType a);
    Player create(PlayerType t, int id, double x, double y, WeaponType w, ArmorType a) { /* switch on t */ }
}
```

| Factory | Heavy | Normal | Light | Behaviour |
| --- | --- | --- | --- | --- |
| `CombatFactory` | `CombatHeavyPlayer` | `CombatNormalPlayer` | `CombatLightPlayer` | same as the base classes |
| `TrainingFactory` | `TrainingHeavyPlayer` | `TrainingNormalPlayer` | `TrainingLightPlayer` | `damage()` never takes health below 1 |

## Builder

`PlayerBuilder` steps: `start(Player)`, `addWeapon(WeaponType)`, `addArmor(ArmorType)`,
`addMovement()`, `addAmmo()`, `build()`. The first five return the builder; `build()` returns
the finished `Player`. `CombatFactory` and `TrainingFactory` each use their own builder inside every
`create*` method (a fresh builder per player) to equip the player they create. The builders implement every step differently:

| Step | `CombatPlayerBuilder` | `TrainingPlayerBuilder` |
| --- | --- | --- |
| weapon | plain weapon from `WeaponFactory` | `LoggingWeaponDecorator(weapon)` |
| armor | the selected `ArmorType` | the selected `ArmorType` (same) |
| movement | `Walk` | `Sneak` |
| ammo | 60 | 999 |

```java
// inside CombatFactory.createHeavy(id, x, y, w, a)
Player p = new CombatPlayerBuilder().start(new CombatHeavyPlayer(id, x, y))
        .addWeapon(w).addArmor(a).addMovement().addAmmo().build();
```

## Adapter

Target `WeaponStrategy`; adaptee `LegacyLaserGun` with an incompatible API;
adapter `LaserGunAdapter`. `LaserFactory` returns
`new LaserGunAdapter(new LegacyLaserGun())` for `WeaponType.LASER`.

| `WeaponStrategy` (target, 4 methods) | `LegacyLaserGun` (adaptee, 6 methods) | Adapter mapping |
| --- | --- | --- |
| `shootingDelay()` | `rechargeTimeMs()` (400) | `(int) rechargeTimeMs()` |
| `bulletCount()` | – | constant 1 |
| `bulletPrototype()` | `beamSpeed()` (18), `beamDamage()` (35) | `Bullet` built from both |
| `fire(player, angle, ids)` | `chargeCapacitor()`, `isCharged()`, `dischargeCapacitor()` | charge; if charged, discharge and return 1 bullet |

## Command

`Command { String execute(); String undo(); }`, receiver `Player`.

| Command | `execute` | `undo` |
| --- | --- | --- |
| `MoveCommand` | keeps `player.savePosition()`; `player.move(...)` | `player.restore(...)` |
| `ShootCommand` | keeps `player.saveShotState()` (ammo, lastShot); fires into `out` | `player.restore(...)`; fired bullets get `alive = false` |
| `SwitchMovementCommand` | keeps `player.saveMovement()` (type + strategy); `setMovement` | `player.restore(...)` |

The saved state is held as Memento objects (see Memento below), so the commands never read or write the saved
values themselves.

`CommandInvoker` keeps a `Deque<Command>` capped at 100: `run` executes and pushes, `undo`
pops and undoes; `undo(count)` repeats that for up to `count` commands, newest first, and returns what
each undo reported. `GameFacade` gives every spawned player its own invoker. Each tick it
runs a `SwitchMovementCommand` only when the requested movement differs from the player's current
one, a `MoveCommand` while a direction key is held, and a `ShootCommand` while the fire button is
held and the weapon is ready. Running each command and then undoing it gave:

```text
  [start                     ] position=(200.0, 200.0) ammo=60 ... liveBullets=0
  [run  MoveCommand          ] position=(203.2, 200.0) ammo=60 ... liveBullets=0
  [undo                      ] position=(200.0, 200.0) ammo=60 ... liveBullets=0
  [run  ShootCommand         ] position=(200.0, 200.0) ammo=59 ... liveBullets=1
  [undo                      ] position=(200.0, 200.0) ammo=60 ... liveBullets=0
```

In training mode `undo()` is also used for server-side move validation. `GameFacade(factory,
invalidMoveChance)` gives every executed `MoveCommand` a small chance (0.5%, set in `ServerMain`) of being
flagged as an invalid packet. The facade then calls the player's `CommandInvoker.undo(20)`, which rolls back
the player's last 20 commands (moves, shots and movement switches, newest first; fewer if the history is
shorter), logs a summary, and publishes an `UNDO_COMPLETED` `PlayerEvent` whose amount is the number of
commands undone. The client's observer forwards it as `EVENT|UNDO_COMPLETED|20`, and the HUD shows
"Invalid packet: undid last 20 commands" for three seconds. With 30 moves in the history, `undo(20)` put the
player back at its position after move 10 and left 10 commands in the history. Only state the commands
saved is restored: bullets that already hit someone and loot already picked up stay as they are.

## Facade

Two facades simplify the client-server boundary, one per side. Neither side builds or splits
protocol strings itself: both go through `facade.Protocol`, which holds every message format.

### Server side: `GameFacade`

`GameFacade(AbstractFactory)` hides `World`, `WorldGenerator`, the factory (which builds the players),
per-player `CommandInvoker`s, bullets, loot and `Logger`:

| Method | Does |
| --- | --- |
| `spawn(id, PlayerType, WeaponType, ArmorType)` | finds a free position, creates via the factory, equips via the builder |
| `applyInput(id, PlayerInput, now)` | one tick of a player's held input, as commands; then loot pickup |
| `tick(now)` | timed loot spawning, bullet movement and hits; returns ids killed this tick |
| `stateMessage()` | the `STATE\|...` protocol line (encoded by `Protocol.state`) |
| `remove(id)` | drops a player on death or disconnect |
| `players()`, `hasPlayer(id)`, `worldSeed()` | read-only queries |
| `visit(GameObjectVisitor)` | lets a visitor visit every player, bullet and pickup (walked with the `iterator` classes) |
| `statistics()` | the match summary from a `MatchStatisticsVisitor`; `tick` also logs it every 30 s |

**Clients (2):** `game.GameServer` (feeds it network input) and `game.BotController` (feeds it
bot input). Both use the same methods.

**Subsystems (4):** `game.World` (map, walls, loot), `abstractfactory.AbstractFactory` (builds players with
`builder.PlayerBuilder`), `command.CommandInvoker` (one per player), and `singleton.Logger`; bullets are
kept inside the facade. Internally it walks its collections with `iterator.PlayerMapIterator` and
`iterator.ListIndexIterator` and runs `visitor` operations over them (see Iterator and Visitor).

`GameServer` keeps only sockets and threads.

### Client side: `ClientFacade`

`new ClientFacade(host, port, listener)` hides the `WebSocketClient` transport (handshake, frames,
reader thread) and `Protocol` decoding. The Swing `Game` calls a few methods and implements one
listener:

| Call | Does |
| --- | --- |
| `connect()` / `close()` | opens or closes the WebSocket connection |
| `spawn(PlayerType, WeaponType, ArmorType)` | sends `SPAWN\|TYPE\|WEAPON\|ARMOR` |
| `sendInput(PlayerInput)` | sends `INPUT\|...` |

| `ClientFacade.Listener` callback | Message |
| --- | --- |
| `onWelcome(playerId, worldSeed)` | `WELCOME` |
| `onSpawned()` / `onDied()` | `SPAWNED` / `DIED` |
| `onEvent(PlayerEvent)` | `EVENT` |
| `onState(GameState)` | `STATE`, decoded into `PlayerView`, `BulletView` and `Loot` records |
| `onDisconnected()` | connection closed |

`Game` no longer contains a single protocol string.

### Training mode

`java game.ServerMain --training [port]` builds the server facade with `TrainingFactory` +
`TrainingPlayerBuilder` (players cannot die, 999 ammo, logged shots, Sneak by default), flags about 0.5% of
moves as invalid packets and undoes them (see Command), and starts a `BotController` with 2 bots. Without the flag it uses `CombatFactory` + `CombatPlayerBuilder` and no bots.

The bots have the reserved ids -1 and -2 and are ordinary players inside the facade. Every tick each bot
finds the closest living human, computes a breadth-first route over the map (rebuilt from the shared
seed, like a client does), and walks toward it until it is 60 px away. If no human is connected they idle.
Bots do not shoot.

## Observer

`PlayerSubject` declares `addObserver`, `removeObserver` and `notifyObservers(PlayerEvent)`;
`Player` implements it. Observers register with `addObserver` and unsubscribe with
`removeObserver`. State changes create typed `PlayerEvent` values; the server's
`GameServer.Client` implements `PlayerObserver` and forwards them over WebSocket, and
`ClientFacade` delivers them to `Game.onEvent` as HUD notifications.

```mermaid
sequenceDiagram
    participant Server as GameServer
    participant Facade as GameFacade
    participant Subject as Player (PlayerSubject)
    participant Observer as Client (PlayerObserver)
    participant Socket as WebSocketServer
    participant CF as ClientFacade
    participant HUD as Game (UI)
    Server->>Facade: spawn(id, type, weapon, armor)
    Facade-->>Server: Player
    Server->>Subject: addObserver(client)
    Server->>Facade: tick(now)
    Facade->>Subject: damage(bullet.effectiveDamage())
    Subject->>Subject: armor.absorb(amount), reduce health
    Subject->>Subject: notifyObservers(DAMAGED event)
    Subject->>Observer: onPlayerEvent(DAMAGED, actual damage)
    Observer->>Socket: sendText(EVENT|DAMAGED|amount)
    Socket-->>CF: onText(EVENT|DAMAGED|amount)
    CF->>HUD: onEvent(DAMAGED)
    HUD->>HUD: show hit notification
    opt health reaches zero
        Subject->>Observer: onPlayerEvent(DIED, 0)
        Observer->>Socket: sendText(EVENT|DIED|0)
        Socket-->>CF: onText(EVENT|DIED|0)
        CF->>HUD: onEvent(DIED)
        HUD->>HUD: show death notification
        Facade->>Facade: remove(player)
        Facade-->>Server: killed ids
        Server->>Observer: send(DIED)
        Observer->>Socket: sendText(DIED)
        Socket-->>CF: onText(DIED)
        CF->>HUD: onDied()
        HUD->>HUD: show respawn screen
    end
```

Damage events precede death events. The separate `DIED` protocol message controls the
respawn screen. Loot, health pickup, and empty ammo also publish events. The observer list
is a `CopyOnWriteArrayList`, and callbacks run synchronously on the publisher's thread.

## Template Method

`templatemethod.BulletWeapon` (abstract, implements `WeaponStrategy`) owns the firing algorithm that the bullet
weapons used to repeat in every class. `fire()` is the template method and is `final`, so no weapon can change the
order of the steps:

```text
fire(player, aim, ids)                 template method, final
  1. shotAngles(aim)                   primitive operation, abstract: one direction per bullet
  2. bullet(player, angle, ids)        common step: copy the weapon's bullet prototype for each direction
  3. checkShot(shot)                   common step, private: the number of bullets must equal bulletCount()
  4. afterShot(player, shot)           hook: empty by default, a weapon may override it
```

`shootingDelay()` and `bulletCount()` are the other primitive operations (declared by `WeaponStrategy`, left abstract
in `BulletWeapon`). `bulletPrototype()` is `final` too: every bullet weapon owns one prototype with speed 9.

The concrete classes are `final` and stay in `strategy`, because they are also the weapon strategies; only the
abstract template is in `templatemethod`. (A `sealed` base would require them to be in the same package, so `final`
is used.)

| Concrete class (`final`) | `shotAngles(aim)` | `shootingDelay()` | `bulletCount()` |
| --- | --- | --- | --- |
| `Pistol` | `{aim}` | 325 ms | 1 |
| `AssaultRifle` | `{aim}` | 130 ms | 1 |
| `Shotgun` | `{aim - 3..15°, aim, aim + 3..15°}` | 650 ms | 3 |

The decorators and `LaserGunAdapter` implement `WeaponStrategy` directly and are not affected. A check run gave:

```text
Pistol         Pistol        final=true delay=325 bullets=1 speed=9.0 damage=25 centreAngle=0.50
Assault Rifle  AssaultRifle  final=true delay=130 bullets=1 speed=9.0 damage=25 centreAngle=0.50
Shotgun        Shotgun       final=true delay=650 bullets=3 speed=9.0 damage=25 centreAngle=0.50
DamageBoost(RapidFire(Pistol)): delay 162 ms, damage 35       (decorators still wrap the template weapons)
```

**Template Method vs Strategy.** Strategy swaps a whole algorithm by composition (the player holds a
`WeaponStrategy` and can be given another one at runtime). Template Method fixes the skeleton of one algorithm in a
base class and lets subclasses change single steps by inheritance. Here they work together: each weapon *is* a
strategy, and the template inside the base class keeps their `fire` algorithm the same.

## Iterator

`iterator.GameIterator<T>` is the iterator interface: `hasNext()`, `next()` (throws `NoSuchElementException` past the
end), `reset()`, plus a default `forEachRemaining`. The game stores its objects in three different structures, and
each has its own concrete iterator, so the client code never sees how they are stored:

| Concrete iterator | Data structure | Walk | Used in |
| --- | --- | --- | --- |
| `PlayerMapIterator` | `Map<Integer, Player>` (hash map) | sorted snapshot of the ids, ascending; players removed during the walk are skipped | `GameFacade.tick` (bullet hits), `GameFacade.visit` |
| `ListIndexIterator<T>` | `List<T>` (array list) | by index, first to last | bullets in `GameFacade.tick`; bullets and loot in `GameFacade.visit` |
| `WallGridIterator` | `Tile[][]` (2D array) | row by row, returns only wall tiles as `Point(column, row)` | `World.wallTiles()` → `BotController` builds its route grid |

`World.wallTiles()` is the factory method of the aggregate (`World`); `GameFacade` creates the other two for its own
collections. In `tick`, one `PlayerMapIterator` is created per tick and `reset()` before each bullet. A player
killed by a bullet is removed from the map mid-walk, and the iterator simply skips it. A check run gave:

```text
WallGridIterator: 445 wall tiles (brute force 445), first java.awt.Point[x=0,y=0], after reset java.awt.Point[x=0,y=0]
PlayerMapIterator order with id 3 removed mid-walk: [-1, 5, 12]
ListIndexIterator: abca                      (a, b, c, then reset() and next() again)
```

## Visitor

Elements: `visitor.GameObject { void accept(GameObjectVisitor v); }`, implemented by `bridge.Player`
(`visitor.visitPlayer(this)`), `prototype.Bullet` (`visitBullet`) and `game.Loot` (`visitLoot`). The visitor interface
`GameObjectVisitor` has one method per element class; `accept` picks the method (double dispatch), so a new
operation over all game objects is a new visitor class and the element classes do not change.

Object structure: `GameFacade.visit(visitor)` walks players, bullets and loot with the iterators above and lets each
object accept the visitor.

| Concrete visitor | Player | Bullet | Loot | Used by |
| --- | --- | --- | --- | --- |
| `StateEncoderVisitor` | appends `id,x,y,hp,...` to the player section | appends `id,x,y` | appends `x,y,type` | `Protocol.state` → every `STATE` message |
| `MatchStatisticsVisitor` | counts players, alive, HP, ammo | counts live bullets and their damage | counts pickups by type | `GameFacade.statistics()`; `tick` logs `summary()` every 30 s |
| `NearestTargetVisitor` | keeps the closest living player that is not the seeker or excluded | ignored | ignored | `BotController`: each bot's target (bots excluded) |

`Protocol.state` produced exactly the same text as before (checked against the old implementation). Since the State
pattern was added, every player row also ends with `,shield,state` (e.g. `,0,NORMAL`). A check run at the time gave:

```text
STATE|2|1,100,201,100,60,0,NORMAL,100,1.25,ASSAULT_RIFLE,KEVLAR,80,80;2,300,50,90,60,0,HEAVY,120,0.0,ASSAULT_RIFLE,NONE,0,0|7,120,207;8,294,69;9,292,68;10,288,66|60,60,AMMO;140,60,HEALTH;220,60,AMMO
Match: 2/2 players alive, HP 190/220, ammo 120; 4 bullet(s) in flight carrying 100 damage; loot on the ground: AMMO=2, HEALTH=1, RAPID_FIRE=0, DAMAGE_BOOST=0
NearestTargetVisitor: bot -1 targets player 7 at 50.0 px
```

In a 24-second simulated training match through `GameFacade` and `BotController`, the closest bot went from 657 px
to 58 px from the human (it stops at 60 px), with its target chosen by `NearestTargetVisitor`.

## Chain of Responsibility

Intent: the sender of a request is not coupled to its receiver; the request goes along a chain of handlers until
one of them takes it. Here the request is a loot pickup, and `Player.collectLoot(type)` (the client) used to be an
if-else over the loot type. Now it hands the pickup to a chain and does not know which handler takes it, like the
single coin slot of a vending machine that accepts every kind of coin.

```text
Player.collectLoot(type) ──► Ammo ──► Health ──► RapidFire ──► DamageBoost ──► Shield ──► (end: unhandled)
```

| Handler | Handles | Refuses (loot stays on the ground) |
| --- | --- | --- |
| `AmmoLootHandler` | `AMMO`: +5 ammo | never |
| `HealthLootHandler` | `HEALTH`: up to +25 HP | at full health |
| `RapidFireLootHandler` | `RAPID_FIRE`: wraps the weapon in `RapidFireDecorator` | the weapon already has one |
| `DamageBoostLootHandler` | `DAMAGE_BOOST`: wraps the weapon in `DamageBoostDecorator` | the weapon already has one |
| `ShieldLootHandler` | `SHIELD` (new): 40 shield points that absorb damage before armor and health | a shield is still up |

| Role | Class |
| --- | --- |
| Handler | abstract class `chain.LootHandler`: `-successorsList`, `+addSuccessor(h)`, `+handleRequest(player, type): boolean` (final, does the forwarding) |
| ConcreteHandler | `AmmoLootHandler`, `HealthLootHandler`, `RapidFireLootHandler`, `DamageBoostLootHandler`, `ShieldLootHandler` (all `final`); each implements `handles(type)` and `apply(player)` |
| RequestSender | `bridge.Player`: `collectLoot(type)` calls `LOOT_CHAIN.handleRequest(this, type)` on the first handler |

```mermaid
classDiagram
    direction LR
    class Player {
        <<RequestSender>>
        -LootHandler LOOT_CHAIN$
        +collectLoot(LootType type) boolean
    }
    class LootHandler {
        <<abstract>>
        -List~LootHandler~ successorsList
        +addSuccessor(LootHandler h) void
        +handleRequest(Player p, LootType type) boolean
        #handles(LootType type)* boolean
        #apply(Player p)* boolean
    }
    class AmmoLootHandler
    class HealthLootHandler
    class RapidFireLootHandler
    class DamageBoostLootHandler
    class ShieldLootHandler
    class LootChain {
        +standard()$ LootHandler
    }
    Player --> LootHandler
    LootHandler o--> "*" LootHandler : -successorsList
    LootHandler <|-- AmmoLootHandler
    LootHandler <|-- HealthLootHandler
    LootHandler <|-- RapidFireLootHandler
    LootHandler <|-- DamageBoostLootHandler
    LootHandler <|-- ShieldLootHandler
    LootChain ..> LootHandler : links
```

- Each handler decides: if the type is its own, it handles it (picks the loot up or refuses it) and returns the
  answer; otherwise `handleRequest` offers the request to its successors in order and stops at the first that
  takes it. Exactly one handler is responsible for each type.
- List and tree: every handler has a list of successors, so handlers could form a tree. `LootChain.standard()`
  gives each handler one successor, which makes the chain a line: the list case of the same structure.
- Broken chain: the forwarding is written once, in the `final` method `LootHandler.handleRequest()` (a Template
  Method), instead of each concrete handler overriding `handleRequest` and calling `super`. Concrete handlers only
  implement `handles(type)` and `apply(player)`, so none can forget to forward and break the chain.
- Default at the end: a request that reaches a handler with no successors without being handled is unhandled; it is
  logged and `handleRequest` returns false, so the loot simply stays. A chain without a `ShieldLootHandler` shows it:
  `No loot handler for SHIELD (end of chain at AmmoLootHandler), the pickup stays on the ground`.
- Return value: false means the loot was not picked up, either because the responsible handler refused it or
  because no handler took it; for the sender both mean the loot stays on the ground.
- Configuration in one place: `LootChain.standard()` builds the chain; `Player` keeps one shared instance (the
  handlers hold no data).
- Open/Closed: the `SHIELD` loot type was added as one new handler class and one `addSuccessor` line in
  `LootChain`; no other handler and not `Player.collectLoot` changed.

## Memento

Intent: save and restore an object's state without breaking its encapsulation. Used for command undo, the use the
pattern names itself ("Commands can use mementos to maintain state for undoable operations").

| Role | Class |
| --- | --- |
| Narrow memento | `memento.PlayerMemento`: marker interface with no methods; the caretaker only sees this type, so it can keep a memento and pass it back but not read or change it |
| Wide memento | `Player.WideMemento extends PlayerMemento`: private interface nested in `Player`; only the originator uses it |
| Memento | `PositionMemento` (x, y), `ShotMemento` (ammo, lastShot), `MovementMemento` (type, strategy): private records nested in `Player`, implementing `WideMemento`; getters only, `final` fields, no setters |
| Originator | `bridge.Player`: `savePosition()`, `saveShotState()`, `saveMovement()` create mementos; `restore(PlayerMemento)` casts to `WideMemento` and reads the values back |
| Caretaker | the commands (`MoveCommand`, `ShootCommand`, `SwitchMovementCommand`) each keep the narrow memento saved before they ran (`-before`) and hand it back on undo; `CommandInvoker` keeps the list (`history`, max 100) and decides how far to roll back |
| Client | `facade.GameFacade`: holds the originators (`players`) and the caretakers (`invokers`), runs the commands, and calls `undo(20)` when a packet is invalid |

```mermaid
classDiagram
    direction LR
    class PlayerMemento {
        <<interface>>
    }
    class WideMemento {
        <<private interface>>
        +owner() Player
    }
    class PositionMemento {
        <<private record>>
        -Player owner
        -double x
        -double y
        +x() double
        +y() double
    }
    class ShotMemento {
        <<private record>>
        -Player owner
        -int ammo
        -long lastShot
        +ammo() int
        +lastShot() long
    }
    class MovementMemento {
        <<private record>>
        -Player owner
        -MovementType type
        -MovementStrategy strategy
        +type() MovementType
        +strategy() MovementStrategy
    }
    class Player {
        <<Originator>>
        +double x
        +double y
        +int ammo
        +long lastShot
        -MovementType movementType
        -MovementStrategy movement
        +savePosition() PlayerMemento
        +saveShotState() PlayerMemento
        +saveMovement() PlayerMemento
        +restore(PlayerMemento m) void
    }
    class Command {
        <<interface>>
        +execute() String
        +undo() String
    }
    class MoveCommand {
        -PlayerMemento before
    }
    class ShootCommand {
        -PlayerMemento before
    }
    class SwitchMovementCommand {
        -PlayerMemento before
    }
    class CommandInvoker {
        <<Caretaker>>
        -Deque~Command~ history
        +run(Command c) String
        +undo() String
        +undo(int count) List~String~
    }
    class GameFacade {
        <<Client>>
        -Map~Integer, Player~ players
        -Map~Integer, CommandInvoker~ invokers
    }

    WideMemento --|> PlayerMemento
    PositionMemento ..|> WideMemento
    ShotMemento ..|> WideMemento
    MovementMemento ..|> WideMemento
    Player ..> WideMemento : Wide
    Command <|.. MoveCommand
    Command <|.. ShootCommand
    Command <|.. SwitchMovementCommand
    MoveCommand o--> PlayerMemento : Narrow
    ShootCommand o--> PlayerMemento : Narrow
    SwitchMovementCommand o--> PlayerMemento : Narrow
    CommandInvoker o--> "0..100" Command : -history
    GameFacade --> "*" Player : -players
    GameFacade --> "*" CommandInvoker : -invokers
```

`WideMemento` and the memento records are nested inside `Player` (not drawn as nesting above). Compared with the textbook
version, where `IWideMemento` is public and the caretaker is only asked not to cast to it, here the compiler enforces it:
code outside `Player` that tries gets `error: WideMemento has private access in Player`.

Secure restore:
- `WideMemento` and the memento records are `private` inside `Player`, so no other class can read the saved values
  (Java enforces it, unlike dynamic languages), and records have no setters, so nobody can change them.
- `restore()` accepts only a memento created by the same player; another player's memento is rejected:
  `Player 3 can only restore its own mementos`.
- Mementos are narrow on purpose: each saves only what its command changes. Undo therefore does not wipe out
  damage taken or loot picked up in between, which a full snapshot of the player would.

Memory and lifecycle: a memento holds the owner and 2 values; the history is capped at 100 commands per player, and when a player
is removed `GameFacade.remove` drops its `CommandInvoker`, and with it the mementos.

Why not Prototype (clone the player) instead: a clone is a full snapshot, so undo would also reset health and
pickups, and `Player` has links that are hard to copy (observers, decorated weapons).

A check run (move, shoot, switch to sprint, then take 20 damage and pick up a shield, then undo 3):

```text
Player 3 moved (100.0, 100.0) -> (103.2, 100.0)
Player 3 fired 1 bullet(s), ammo 60 -> 59
Player 3 movement WALK -> SPRINT
Player 3 movement restored to WALK
Player 3 shot undone, 1 bullet(s) removed, ammo 60
Player 3 move undone (103.2, 100.0) -> (100.0, 100.0)
health 80, shield 40 afterwards: the damage and the pickup were not undone
```

## State

Intent: the player's behaviour changes with its internal state, so it "appears to change its class". `Player` is the
context; it holds a `PlayerState` and delegates to it instead of checking `health > 0` in several places.

| Role | Class |
| --- | --- |
| Context | `bridge.Player`: `-state: PlayerState`, `setState()`, `timeInState()`; its requests delegate to the state (`canShoot(now)` → `state.canShoot()`, `damage()` → `state.canTakeDamage()`, `move()` → `state.speedMultiplier()`, `update(now)` → `state.onTick(this, now)`) |
| State | interface `state.PlayerState` |
| ConcreteState | `SpawnProtectedState`, `NormalState`, `WoundedState`, `DeadState`: one shared `INSTANCE` each |
| Client | `facade.GameFacade`: calls `update(now)` every tick and uses the player; it never picks a state |

```mermaid
classDiagram
    direction LR
    class Player {
        <<Context>>
        -PlayerState state
        -long stateSince
        +getState() PlayerState
        +setState(PlayerState next) void
        +timeInState(long now) long
        +update(long now) void
        +canShoot(long now) boolean
        +damage(int amount) void
        +move(...) void
        +collectLoot(LootType type) boolean
    }
    class PlayerState {
        <<interface>>
        +type() PlayerStateType
        +acceptsInput() boolean
        +canShoot() boolean
        +canTakeDamage() boolean
        +blocksBullets() boolean
        +speedMultiplier() double
        +onTick(Player p, long now) void
        +onHealthChanged(Player p) void
    }
    class SpawnProtectedState {
        +INSTANCE$
    }
    class NormalState {
        +INSTANCE$
    }
    class WoundedState {
        +INSTANCE$
    }
    class DeadState {
        +INSTANCE$
    }
    Player o--> PlayerState : -state
    PlayerState <|.. SpawnProtectedState
    PlayerState <|.. NormalState
    PlayerState <|.. WoundedState
    PlayerState <|.. DeadState
    SpawnProtectedState ..> NormalState : next
    NormalState ..> WoundedState : next
    NormalState ..> DeadState : next
    WoundedState ..> NormalState : next
    WoundedState ..> DeadState : next
    PlayerState ..> Player : setState()
```

The dashed "next" arrows are what Strategy does not have: the concrete states know their successors and switch the
context themselves through `player.setState(...)`. Compared with the textbook diagram (one `Handle()`, called by
`Request()`), `PlayerState` has one method per state-dependent request, and the methods that make transitions take the
context as a parameter instead of storing it, so the state objects can be shared.

| State | Input | Shoot | Take damage | Blocks bullets | Speed | Leaves when |
| --- | --- | --- | --- | --- | --- | --- |
| `SpawnProtectedState` | yes | no | no | yes (they stop, no harm) | 100% | 3 s have passed → Normal |
| `NormalState` | yes | yes | yes | yes | 100% | HP below 30% → Wounded; HP 0 → Dead |
| `WoundedState` | yes | yes | yes | yes | 75% | HP back to 30%+ (health pickup) → Normal; HP 0 → Dead |
| `DeadState` | no | no | no | no (they fly through) | 0 | final: the body stays 2 s, then the server removes it |

```mermaid
stateDiagram-v2
    [*] --> SpawnProtected : spawn
    SpawnProtected --> Normal : 3 s passed
    Normal --> Wounded : HP < 30%
    Wounded --> Normal : health pickup, HP >= 30%
    Normal --> Dead : HP = 0
    Wounded --> Dead : HP = 0
    Dead --> [*] : body removed after 2 s (respawn creates a new player)
```

- Interface kept small: only operations that differ by state (`acceptsInput`, `canShoot`, `canTakeDamage`,
  `blocksBullets`, `speedMultiplier`) plus the two transition hooks `onTick(player, now)` and `onHealthChanged(player)`.
- Who changes the state: the concrete states. For example `NormalState.onHealthChanged` sets `WoundedState`. The
  states therefore know their successors; that is the price for keeping the transition rules out of `Player`.
- Operations not allowed in a state: no exceptions (that would break Liskov substitution); the state answers
  `canShoot() == false` and the action is simply not performed. Every transition is logged
  (`Player 10 state NORMAL -> WOUNDED`).
- Shared state objects: the states keep no data. The player is passed in as a parameter, and the context keeps the
  time the state was entered (`Player.timeInState`), so each state is a single shared instance (`INSTANCE`),
  i.e. Singleton, with the timing as extrinsic data in the Flyweight sense.
- Clients see it: the STATE message carries each player's state; the client draws spawn protection as a blinking
  white ring, Wounded as a blinking red ring, a dead body grey with a cross, and shows the state in the HUD.

State vs Strategy: both delegate to a composed object, but they solve different problems. State is *what* the player
is right now (protected, wounded, dead): the states know each other and switch themselves when something happens inside
the player. Strategy (`MovementStrategy`) is *how* the player does one task (moving): the client picks it from outside
(`SwitchMovementCommand`), and the strategies know nothing about each other.

A check run through `GameFacade` (ticks at the given times):

```text
t=0      spawn                -> SPAWN_PROTECTED; 50 damage ignored; canShoot false
t=2.999s                      still SPAWN_PROTECTED
t=3s     Player 10 state SPAWN_PROTECTED -> NORMAL
         71 damage (29 HP)    Player 10 state NORMAL -> WOUNDED   (moves 2.40 instead of 3.20 per tick)
         health pickup (54)   Player 10 state WOUNDED -> NORMAL
         54 damage (0 HP)     Player 10 state NORMAL -> DEAD; input ignored; STATE message says DEAD
t=5.099s                      body still in the world
t=5.1s                        removed; the server sends DIED and the client shows the respawn screen
```

## Flyweight

The map has 2400 tiles, but only two kinds: floor and wall. All tiles of one kind share one object.

| Role | Class | Function |
| --- | --- | --- |
| Flyweight | `Tile` | interface: `isSolid()`, `draw(g, x, y, size)` |
| Concrete flyweight | `TileType` | immutable; holds the intrinsic state: `solid`, fill color, border color |
| Factory | `TileFactory` | `get(TileKind)` creates each kind once, then returns the same object |
| Client | `game.World`, `game.WorldGenerator` | the generator fills a `Tile[][]` with shared tiles; the world supplies the extrinsic state (screen position and size) when it draws |

`World.isWall` and `WallGridIterator` read `isSolid()` from the same shared objects.

### Measurements

`FlyweightDemo` compares a new object for each tile ("separate") with the shared objects ("flyweight"):

```bash
java -cp out flyweight.FlyweightDemo
```

Captured output (JDK 27; the values change a little between runs):

```text
                                       separate    flyweight
Memory, 1,000,000 tiles                91.24 MB      4.19 MB
Create 1,000,000 tiles (average)       56.86 ms     15.27 ms
Draw one frame, 513 tiles (average)     0.667 ms     0.632 ms
```

- **Memory:** approximately 22 times less. A separate tile is one `TileType` and two `Color` objects;
  a shared tile is only one reference in the array.
- **Creation:** approximately 3.7 times faster, because no new objects are made.
- **Drawing:** almost no difference. Most of the time goes to filling the pixels, not to making the colors.

The demo uses 1,000,000 tiles because 2400 are too few for a clear heap measurement. The previous map was a
`boolean[][]` (about 1 byte per tile), which is smaller than an array of references. The flyweight therefore saves
memory against one full object per tile, not against that grid. In the game, it removes up to 1026 temporary
`Color` objects per drawn frame and puts the look and the behaviour of a tile in one class.

## Interpreter

The server reads commands from its terminal. The `interpreter` package gives them a small grammar, with one class for
each rule:

```text
command := "give" target "ammo" number | "heal" target number | "list" | "stop"
         | "bots" ( "stop" | "follow" ) | "say" text
target  := "all" | "humans" | "bots" | player id
number  := 1 .. 9999
text    := the rest of the line
```

| Role | Class | Meaning |
| --- | --- | --- |
| Abstract expression | `Expression<T>` | `T interpret(Context)` |
| Terminal | `NumberExpression` | the number |
| Terminal | `TargetExpression` | the list of players that the word selects |
| Terminal | `ListExpression` | shows every player with its id (bots have negative ids) |
| Terminal | `StopExpression` | asks for a server stop; the console prints the answer first |
| Terminal | `BotsExpression` | stops or starts the bots through the mediator |
| Terminal | `SayExpression` | sends a text to all clients through the mediator |
| Nonterminal | `GiveExpression` | adds ammo to the target players |
| Nonterminal | `HealExpression` | adds health, up to the maximum of each player |
| Context | `Context` | gives the expressions the players of the `GameFacade` and the `MatchMediator`; stores the stop request |
| Parser | `CommandParser` | builds the expression tree, one method per grammar rule |
| Client | `game.ServerConsole` | reads lines on its own thread, parses them and prints the result |

`give humans ammo 50` becomes:

```text
GiveExpression
├── TargetExpression(humans)
└── NumberExpression(50)
```

The parser reads the full line before anything runs, so a line with a mistake changes nothing. `GameServer.run` is
`synchronized` like the game loop, so a command always runs between two ticks. Example from a training server:

```text
> list
Players in the match:
  id -2   bot    NORMAL  HP 100/100, ammo 999
  id -1   bot    HEAVY   HP 120/120, ammo 999
  id 1    human  LIGHT   HP 80/80, ammo 999
> give humans ammo 50
Gave 50 ammo to 1 player(s)
> heal 1 25
Healed 1 player(s) by up to 25 HP
> give all ammo 5 heal 1 5
Unexpected 'heal' after the command
```

**Interpreter vs Command.** Interpreter finds the meaning of a text with a tree of grammar rules. Command stores one
player action so that it can be undone. Console commands are not in the `CommandInvoker` history and have no `undo`.
In training mode, the undo of a shot restores the ammo saved before that shot, so it can also remove ammo that the
console gave after it.

## Mediator

The network clients, the bots and the server console must work together, but they do not call each other. Each one
reports to `MatchMediator`, and the mediator decides who must react and how.

| Role | Class |
| --- | --- |
| Mediator | `MatchMediator` (interface), `ServerMatchMediator` (contains all the rules) |
| Colleague 1 | `GameServer.Client` (`ClientColleague`): one for each connected player |
| Colleague 2 | `game.BotController` (`BotColleague`): controls all bots |
| Colleague 3 | `game.ServerConsole` (`ConsoleColleague`): its `say` and `bots` commands reach the mediator through the Interpreter `Context` |

| Sender | What it reports | Who the mediator tells |
| --- | --- | --- |
| client | connected | the console |
| client | spawned, died, left | the console and the **other** clients |
| bots | a bot caught a player | **only that player** |
| console | `say <text>` | all clients |
| console | `bots stop`, `bots follow` | the bots (the action) and all clients (the message); if there are no bots, only the console gets an answer |

A text for a player travels as `MESSAGE|text`; `ClientFacade` gives it to `Game.onMessage` and the HUD shows it for
three seconds. `ServerMain` connects the bots and the console to the mediator; clients are added when they connect.
`GameServer` still runs the bots on every tick: that is the game loop, not communication between colleagues.

Output of a training server with two clients (`HUD <-` is what a client received):

```text
[match] Player 1 joined the match
      B(2) HUD <- Player 1 joined the match
      A(1) HUD <- Bot -2 found you
> bots stop
      A(1) HUD <- The bots stopped
The bots stopped
      B(2) HUD <- The bots stopped
```

**Mediator vs Observer.** Both are in the project, and `GameServer.Client` has a role in both:

| | Observer | Mediator |
| --- | --- | --- |
| Purpose | tell others that something changed | control how different classes work together |
| Direction | one way: subject → observers | both ways: colleague → mediator → colleagues |
| Who receives | every registered observer gets the same event | the mediator selects the receiver and the action |
| Where the rules are | in each observer | in the mediator |
| Here | `Player.notifyObservers(DAMAGED)`: the player does not know or select who listens | `mediator.botReached(-1, 1)`: the mediator tells only player 1 |
| In `GameServer.Client` | `onPlayerEvent(PlayerEvent)` | `receiveMessage(String)` |

**Mediator vs Facade.** `GameFacade` is a simple entrance to the game, and the classes behind it do not know it.
Colleagues know their mediator and report to it.

## Composite

Package `composite`, client `game.BotController`. Training mode's bots form a tree: a `BotSquad` holds
`BotUnit`s, which are single `Bot`s or other squads. `BotController` holds one root `BotUnit` and calls
`root.update(this, now, null)` every tick without knowing whether it is a bot or a squad.

| Class | Role | `ids()` | `update(bots, now, target)` |
| --- | --- | --- | --- |
| `BotUnit` | component (interface) | ids of every bot in the unit | one tick of play; `target` null = choose your own |
| `Bot` (record: id, class) | leaf | `[id]` | `bots.drive(...)`: respawn if missing, then chase `target` (or its own closest human) |
| `BotSquad` (name, members) | composite | members' ids, flattened | if `target` is null, take the human closest to the leader (first bot), then pass that one target to every member |

So a whole squad focuses one player, and a squad inside a squad follows its parent's target. Training mode
builds `BotSquad("Alpha")` with `Bot(-1, HEAVY)` and `Bot(-2, NORMAL)` in `ServerMain`. A deeper tree is only a
different build, for example:

```java
new BotSquad("Army")
    .add(new BotSquad("Alpha").add(new Bot(-1, PlayerType.HEAVY)).add(new Bot(-2, PlayerType.LIGHT)))
    .add(new Bot(-3, PlayerType.NORMAL));   // ids() = [-1, -2, -3]
```

**Safety vs transparency.** `add` and `remove` are only on `BotSquad`, not on `BotUnit` (the safe variant). A
leaf therefore cannot be asked to `add` (in the lecture's file system example, `FileObject.add` throws
`UnsupportedOperationException` at runtime), but code that builds a tree must know it holds a `BotSquad`.
The client only needs `ids()` and `update()`, which make sense for both.

**Composite vs Decorator.** Both wrap objects of the component type. A decorator wraps exactly one and
changes its behaviour (`RapidFire(Pistol)` is still one weapon), while a composite holds many and makes the
group look like one object (a squad is driven exactly like a bot).

**Changing the implementation (defense cheat sheet): safety → transparency.**
1. In `BotUnit`, add `default BotUnit add(BotUnit member) { throw new UnsupportedOperationException("a bot has no members"); }`
   and `default void remove(BotUnit member) { throw new UnsupportedOperationException("a bot has no members"); }`.
2. In `BotSquad`, put `@Override` on `add` and `remove`; `add` can keep returning `BotSquad` (a covariant return),
   so the chained `add(...)` calls in `ServerMain` still compile.
3. Now `BotUnit unit = new Bot(...); unit.add(...)` compiles but throws at runtime (transparent: one interface
   for everything, the error moves from compile time to run time). Safe, the current version: the same line does
   not compile. Undo the three steps to go back.

## Proxy

Package `proxy`. `GameService` is the subject, with the operations one network client can trigger:
`worldSeed`, `hasPlayer`, `spawn`, `applyInput`, `remove`. `facade.GameFacade` is the real subject.
`ClientGameProxy` is a **protection proxy**: `GameServer` gives each connection its own
`new ClientGameProxy(clientId, gameFacade)` and sends that client's spawn and input through it.

| Call | Proxy check | When refused |
| --- | --- | --- |
| `spawn(id, ...)` | `id` is the connection's own, and that player is not alive | logged, returns `null`, the real game is not called |
| `applyInput(id, ...)`, `remove(id)` | `id` is the connection's own | logged and ignored |
| `worldSeed()`, `hasPlayer(id)` | none | passed through |

The "already alive" check used to sit in `GameServer.handleMessage`; now the proxy guards access and
`GameServer` only checks for `null`. The server loop itself (`tick`, `stateMessage`, `disconnect`
cleanup) still calls the facade directly because it is not acting for one client. The bots also use the
facade directly, since they are trusted server code.

| | Proxy | Decorator | Adapter |
| --- | --- | --- | --- |
| Interface | same as the subject (`GameService`) | same as the component | different from the adaptee |
| Purpose | control **access** to one object | **add** behaviour | **convert** an interface |
| Wrapping | one layer, made by the server per connection | stacks (`Logging(DamageBoost(RapidFire(...)))`) | one layer |
| Here | `ClientGameProxy` refuses foreign or duplicate calls | weapon power-ups | `LaserGunAdapter` |

**Virtual proxy (delayed creation).** `LazyGameProxy` takes a `Supplier` of the real game and builds it
(factory plus generated world) only on the first call, like `ImageProxy` in the lecture sample;
`isCreated()` shows whether that has happened. `facade.ClientFacade` already works like a remote proxy for
the server (the client calls methods and the messages go over the WebSocket).

### Speed and memory: `proxy.ProxyDemo`

```bash
java -cp out proxy.ProxyDemo
```

The demo creates 200 real games and then 200 unused `LazyGameProxy`s. It times 1,000,000 `applyInput` calls
made directly and through `ClientGameProxy` (after a warm-up), and it measures 100,000 `ClientGameProxy`
objects. Memory is the heap in use after `System.gc()` (it includes the list's 4-byte reference). Captured
output (JDK 17+, Windows 11):

```text
=== Virtual proxy: 200 games created ===
real GameFacade                   11.26 ms       693,568 bytes  (3,467 bytes each)
LazyGameProxy (not used yet)       1.46 ms         3,496 bytes  (17 bytes each)
first call on one proxy creates the game: 0.10 ms, created=true

=== Protection proxy: 1000000 applyInput calls ===
direct GameFacade: 23.7 ns/call
ClientGameProxy:   23.9 ns/call (+0.7%)
ClientGameProxy                    2.20 ms     2,025,864 bytes  (20 bytes each)
```

| | Time | Memory |
| --- | --- | --- |
| Virtual proxy instead of 200 games | ~8× faster to create (11.3 → 1.5 ms) | ~200× less (3,467 → 17 bytes per game) until first use |
| Protection proxy per call | +1 to +10 % over runs (one id check and one extra call, ~0.2–2.5 ns) | 20 bytes per connection |

The virtual proxy pays the creation cost only for games that are actually used. The protection proxy's
checks cost about as much as noise between runs. Timings vary from run to run; the byte counts do not.

**Changing the implementation (defense cheat sheet).** All the variants implement `GameService`, so
`GameServer` only changes in the one `new ClientGameProxy(id, GameServer.this.game)` line.
- *security*: add a rule to `ClientGameProxy`. For example, refuse a spawn of `PlayerType.HEAVY`, or refuse
  input with `NaN` mouse coordinates, by returning before `real....` is called.
- *added functionality*: in a method of `ClientGameProxy`, do extra work around the real call. For example,
  count calls, or log and time `spawn` with `Logger.getInstance().log(...)`, then call `real`.
- *delayed creation*: `LazyGameProxy` already exists; to put it in front of the game, pass
  `new LazyGameProxy(() -> new GameFacade(new CombatFactory()))` wherever a `GameService` is needed.
- proxies can be chained, like the lecture's `ImageProxy(admin)`:
  `new ClientGameProxy(id, new LazyGameProxy(...))`.

## Class diagram

```mermaid
classDiagram
    WeaponFactory <|-- PistolFactory
    WeaponFactory <|-- AssaultRifleFactory
    WeaponFactory <|-- ShotgunFactory
    WeaponFactory <|-- LaserFactory
    AbstractFactory <|-- CombatFactory
    AbstractFactory <|-- TrainingFactory
    HeavyPlayer <|-- CombatHeavyPlayer
    HeavyPlayer <|-- TrainingHeavyPlayer
    NormalPlayer <|-- CombatNormalPlayer
    NormalPlayer <|-- TrainingNormalPlayer
    LightPlayer <|-- CombatLightPlayer
    LightPlayer <|-- TrainingLightPlayer
    Player <|-- HeavyPlayer
    Player <|-- NormalPlayer
    Player <|-- LightPlayer
    Player --> Armor : bridge
    Armor <|.. NoArmor
    Armor <|.. KevlarArmor
    Armor <|.. PlatedArmor
    PlayerSubject <|.. Player
    Player --> MovementStrategy
    Player --> WeaponStrategy
    MovementStrategy <|.. Sneak
    MovementStrategy <|.. Walk
    MovementStrategy <|.. Sprint
    MovementStrategy <|.. Dash
    WeaponStrategy <|.. LaserGunAdapter
    LaserGunAdapter --> LegacyLaserGun
    WeaponStrategy <|.. WeaponDecorator
    WeaponDecorator o-- WeaponStrategy : wrappee
    WeaponDecorator <|-- LoggingWeaponDecorator
    WeaponDecorator <|-- RapidFireDecorator
    WeaponDecorator <|-- DamageBoostDecorator
    PlayerBuilder <|.. CombatPlayerBuilder
    PlayerBuilder <|.. TrainingPlayerBuilder
    CombatFactory --> CombatPlayerBuilder : builds with
    TrainingFactory --> TrainingPlayerBuilder : builds with
    Command <|.. MoveCommand
    Command <|.. ShootCommand
    Command <|.. SwitchMovementCommand
    CommandInvoker o-- Command : history
    GameFacade --> AbstractFactory
    GameFacade --> CommandInvoker
    GameServer --> GameFacade
    BotController --> GameFacade
    GameFacade --> Protocol
    Game --> ClientFacade
    ClientFacade --> Protocol
    ClientFacade --> WebSocketClient
    WeaponStrategy <|.. BulletWeapon
    BulletWeapon <|-- Pistol
    BulletWeapon <|-- AssaultRifle
    BulletWeapon <|-- Shotgun
    GameIterator <|.. PlayerMapIterator
    GameIterator <|.. ListIndexIterator
    GameIterator <|.. WallGridIterator
    World --> WallGridIterator : wallTiles()
    GameFacade --> PlayerMapIterator
    GameFacade --> ListIndexIterator
    GameObject <|.. Player
    GameObject <|.. Bullet
    GameObject <|.. Loot
    GameObjectVisitor <|.. StateEncoderVisitor
    GameObjectVisitor <|.. MatchStatisticsVisitor
    GameObjectVisitor <|.. NearestTargetVisitor
    Protocol --> StateEncoderVisitor
    GameFacade --> MatchStatisticsVisitor
    BotController --> NearestTargetVisitor
    LootHandler o-- LootHandler : successorsList
    LootHandler <|-- AmmoLootHandler
    LootHandler <|-- HealthLootHandler
    LootHandler <|-- RapidFireLootHandler
    LootHandler <|-- DamageBoostLootHandler
    LootHandler <|-- ShieldLootHandler
    LootChain --> LootHandler : builds
    Player --> LootHandler : collectLoot
    PlayerMemento <|-- WideMemento
    WideMemento <|.. PositionMemento
    WideMemento <|.. ShotMemento
    WideMemento <|.. MovementMemento
    Player ..> WideMemento : creates / restores
    MoveCommand o-- PlayerMemento
    ShootCommand o-- PlayerMemento
    SwitchMovementCommand o-- PlayerMemento
    Player o-- PlayerState : state
    PlayerState <|.. SpawnProtectedState
    PlayerState <|.. NormalState
    PlayerState <|.. WoundedState
    PlayerState <|.. DeadState
    BotUnit <|.. Bot
    BotUnit <|.. BotSquad
    BotSquad o-- BotUnit : members
    BotController --> BotUnit : root
    GameService <|.. GameFacade
    GameService <|.. ClientGameProxy
    ClientGameProxy --> GameService : real
    GameService <|.. LazyGameProxy
    LazyGameProxy --> GameService : creates on first use
    GameServer --> ClientGameProxy : per client
    Tile <|.. TileType
    TileFactory o-- Tile : shared tiles
    WorldGenerator --> TileFactory
    World o-- Tile : tile grid
    WallGridIterator --> Tile
    Expression <|.. NumberExpression
    Expression <|.. TargetExpression
    Expression <|.. ListExpression
    Expression <|.. StopExpression
    Expression <|.. BotsExpression
    Expression <|.. SayExpression
    Expression <|.. GiveExpression
    Expression <|.. HealExpression
    GiveExpression o-- Expression : target, amount
    HealExpression o-- Expression : target, amount
    Expression ..> Context
    Context --> GameFacade
    CommandParser ..> Expression : builds
    ServerConsole --> CommandParser
    ServerConsole --> GameServer
    MatchMediator <|.. ServerMatchMediator
    ServerMatchMediator o-- ClientColleague
    ServerMatchMediator --> BotColleague
    ServerMatchMediator --> ConsoleColleague
    ClientColleague <|.. Client
    PlayerObserver <|.. Client
    BotColleague <|.. BotController
    ConsoleColleague <|.. ServerConsole
    GameServer --> MatchMediator
    BotController --> MatchMediator
    ServerConsole --> MatchMediator
    Context --> MatchMediator
```

## Running it

Compile everything into one output directory (Git Bash, from the project directory):

```bash
javac --release 17 -d out $(find . -name "*.java" -not -path "./out/*")
java -cp out game.ServerMain --training   # or without the flag for combat mode
java -cp out game.Main                    # one or more clients
```

In training mode a squad of two bots (ids -1 and -2) walks toward the player closest to the squad leader around walls and stops next to it.
