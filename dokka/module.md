# Module ksteampowered

A non-official Kotlin client for the [Steam Web API](https://steamcommunity.com/dev), covering Dota 2 matches, player
profiles, games and news.

[SteamPoweredClient][io.github.yesitskev.ksteampowered.SteamPoweredClient] owns the Retrofit, OkHttp, JSON and rate
limiting wiring, and hands you the service as `steamPowered`:

```kotlin
val client = SteamPoweredClient(allowance = RequestAllowance(apiKey = System.getenv("STEAM_API_KEY")))

val matches = client.steamPowered.getMatchesFrom(startAtMatchSeqNum = 7634814095L)
```

## Things to know

- **Nullability.** Every model property is nullable, because Steam omits fields it has no data for.
- **Steam IDs.** Dota 2 matches carry 32-bit account IDs and everything else 64-bit Steam IDs.
  [SteamId][io.github.yesitskev.ksteampowered.SteamId] converts between them.
- **Rate limits.** Calls are held to what a [RequestAllowance][io.github.yesitskev.ksteampowered.RequestAllowance]
  permits, 100,000 a day by default, and wait where there is no room.

# Package io.github.yesitskev.ksteampowered

[SteamPoweredClient], the [SteamPowered] service it builds, and the rate limiting, configuration and failures that go
with them.

# Package io.github.yesitskev.ksteampowered.model

Response models. Each endpoint has a top-level `…Response`, and the objects nested in it are classes of their own.
