# ksteampowered

A non-official Kotlin client for the [Steam Web API](https://steamcommunity.com/dev) at `api.steampowered.com`,
covering Dota 2 matches, player profiles, games and news.

- Endpoints exposed as `suspend` functions on a single interface
- Typed models for all responses, with field-level documentation
- Calls held to the daily limit of your API key, queueing rather than dropping them
- Request counts kept behind an interface, so one key can be shared across processes
- Built on Retrofit 3, OkHttp 5 and kotlinx.serialization

It follows the structure of [kopendota](https://github.com/yesitskev/kopendota), a client for the OpenDota API.

## Status

Early, and not yet published. Every endpoint has been called and strictly decoded against the live API, though only for a
small sample of accounts and matches; see [what has been verified](#what-has-been-verified).

## Requirements

- **JDK 17 or newer.**
- **Kotlin 2.3 or newer.** An older compiler cannot read the Kotlin 2.4 standard library and kotlinx.serialization 1.12
  that the library depends on.
- An [API key](https://steamcommunity.com/dev/apikey), for the endpoints marked below.

## Setup

Until it is published, use a composite build. In your project's `settings.gradle.kts`:

```kotlin
includeBuild("../ksteampowered")
```

```kotlin
dependencies {
    implementation("io.github.yesitskev:ksteampowered")
}
```

Or run `make server-publish-local` and depend on `io.github.yesitskev:ksteampowered:1.0.0` from
`mavenLocal()`. That signs the artifacts, so it needs a signing key in `~/.gradle/gradle.properties`.

## Usage

```kotlin
val client = SteamPoweredClient(allowance = RequestAllowance(apiKey = System.getenv("STEAM_API_KEY")))
val steamPowered = client.steamPowered

// A page of every public Dota 2 match, starting at a sequence number.
val matches = steamPowered.getMatchesFrom(startAtMatchSeqNum = 7634814095L)

// Profiles by the 32-bit account IDs matches carry, requested a hundred at a time.
val accountIds = matches.flatMap { it.players.orEmpty() }.mapNotNull { it.accountId }
val profiles = steamPowered.getPlayerSummariesByAccountId(accountIds)
```

A client owns an OkHttp connection pool, the threads that serve it and the scope queued calls wait on, so build one and
share it rather than creating one per call. `close()` releases all three.

| Argument     | Default                          | What it does                                                                                                |
|--------------|----------------------------------|-------------------------------------------------------------------------------------------------------------|
| `allowance`  | No key, 100,000 calls a day      | The API key every call carries, and the limits it is held to.                                               |
| `queueLimit` | `0` (unlimited)                  | How many calls may wait for a limit at once. Beyond it a call raises `SteamPoweredQueueLimitExceeded`.      |
| `json`       | `SteamPoweredClient.DEFAULT_JSON`| Serialiser for the responses. Keep `ignoreUnknownKeys` on: Valve adds fields without notice.                |
| `logging`    | Logs nothing                     | Level and destination of the HTTP log. The API key is redacted at every level.                              |
| `timeouts`   | 10s connect, 30s read, 10s write | Timeouts for the underlying OkHttp client. `Duration.ZERO` disables one.                                    |
| `baseUrl`    | `SteamPoweredClient.BASE_URL`    | Base URL paths resolve against. Must end with `/`.                                                          |

### Endpoints

| Function                          | Endpoint                                                 | Key |
|-----------------------------------|----------------------------------------------------------|-----|
| `getMatchHistoryBySequenceNum`    | `IDOTA2Match_570/GetMatchHistoryBySequenceNum/v1`        | Yes |
| `getMatchHistory`                 | `IDOTA2Match_570/GetMatchHistory/v1`                     | Yes |
| `getPlayerSummaries`              | `ISteamUser/GetPlayerSummaries/v2`                       | Yes |
| `getPlayerBans`                   | `ISteamUser/GetPlayerBans/v1`                            | Yes |
| `getFriendList`                   | `ISteamUser/GetFriendList/v1`                            | Yes |
| `resolveVanityUrl`                | `ISteamUser/ResolveVanityURL/v1`                         | Yes |
| `getOwnedGames`                   | `IPlayerService/GetOwnedGames/v1`                        | Yes |
| `getRecentlyPlayedGames`          | `IPlayerService/GetRecentlyPlayedGames/v1`               | Yes |
| `getSteamLevel`                   | `IPlayerService/GetSteamLevel/v1`                        | Yes |
| `getNumberOfCurrentPlayers`       | `ISteamUserStats/GetNumberOfCurrentPlayers/v1`           | No  |
| `getGlobalAchievementPercentages` | `ISteamUserStats/GetGlobalAchievementPercentagesForApp/v2` | No  |
| `getNewsForApp`                   | `ISteamNews/GetNewsForApp/v2`                            | No  |
| `getServerInfo`                   | `ISteamWebAPIUtil/GetServerInfo/v1`                      | No  |
| `getSupportedApiList`             | `ISteamWebAPIUtil/GetSupportedAPIList/v1`                | No  |

Two extensions sit on top. `getMatchesFrom` returns a page of matches and raises `SteamPoweredResultException` where
Steam reports a failure inside an HTTP 200. `getPlayerSummariesByAccountId` takes any number of 32-bit account IDs.
`SteamId` converts between those and 64-bit Steam IDs.

### Rate limits

Steam's [terms](https://steamcommunity.com/dev/apiterms) allow 100,000 calls a day. Calls are counted per UTC day, and
once the day is spent they **wait for the next one** — set a `queueLimit`, or a timeout around the call, where that is
not what you want. A per-minute limit smooths out bursts:

```kotlin
RequestAllowance(apiKey = key, limits = RequestLimits(perDay = 100_000, perMinute = 200))
```

An HTTP 429 reaches the caller as it is, and later calls are held back for its `Retry-After`, or for a minute where it
gives none. `client.statistics()` reports what is queued, in flight and spent.

The counts live in a `RequestCountCache`, in memory by default, so they start again with the process. Implement it over a
shared store such as Redis to hold one key's allowance across restarts and processes.

### Error handling

| Failure                          | Raised when                                                                     |
|----------------------------------|---------------------------------------------------------------------------------|
| `HttpException`                  | Steam answers with anything but a 2xx. A missing or wrong key is a 400, 401 or 403. |
| `SteamPoweredResultException`    | `getMatchesFrom` is answered with a 200 whose body reports a failure.           |
| `SteamPoweredQueueLimitExceeded` | `queueLimit` calls are already waiting.                                         |
| `IOException`                    | The call never got a response. The two above extend it.                         |

## What has been verified

The fixtures the tests decode are split by where they came from:

- [`recorded/`](src/test/resources/recorded) holds what the live API sent, for the endpoints that need no key.
- [`documented/`](src/test/resources/documented) is written by hand from documentation and existing Steam
  integrations, for the endpoints that do. It proves the mapping, not that Steam sends exactly those fields. The
  [live tests](#live-tests) are what check that.

Replacing a documented fixture with a recorded one is the most useful contribution there is.

## Development

```bash
make server-test     # run the tests
make server-test-live # run only those that call Steam, which need a key
make server-lint     # check formatting
make server-format   # fix formatting
make server-docs     # regenerate the API reference into docs/
```

### Live tests

`SteamPoweredLiveTest` calls the real API and is skipped unless there is a key. Put yours in a `.env` file at the root of
the repository, which git ignores, or in the environment, which wins where both are set:

```bash
STEAM_API_KEY=your-key
```

They decode strictly, so they fail on any field Steam sends that the models lack.

## Disclaimer

**The majority of this client was generated using [Claude Code](https://claude.com/claude-code)** and has not been
exhaustively reviewed by hand. This project is not affiliated with, endorsed by or supported by Valve Corporation.
Steam and Dota 2 are registered trademarks of Valve Corporation, and use of the API is subject to
[Valve's terms](https://steamcommunity.com/dev/apiterms).

## Licence

[GNU General Public License v3.0](LICENSE.md) © Kevin Woodland

## Contributing

Bug reports and pull requests are welcome. [CONTRIBUTING.md](CONTRIBUTING.md) has the rules.
