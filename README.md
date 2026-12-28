# HytaleDE Statistics Plugin

Serverside helper that periodically POSTs the active server state to a remote HTTPS endpoint by reading a simple JSON config. The request body matches the required schema and always includes a bearer token for authentication.

## Features
- Java 25 codebase (recommended: Eclipse Temurin 25) with Maven build.
- JSON-driven configuration (`config/statistics.json`).
- Scheduled HTTPS POST every 5 minutes (configurable, never stops when a call fails).
- Graceful logging whenever the endpoint cannot be reached.
- Pluggable `ServerMetricsProvider` so you can wire real Hytale server data without touching the HTTP layer.

## Hytale server installation

Plugin 1.0.4 supports stable Hytale Server 0.8.x releases.

1. Stop the server.
2. If you upgrade, remove the old plugin JAR. Keep `mods/HytaleDE_Statistics/statistics.json`.
3. Copy `hytalede-statistics-plugin-1.0.4.jar` from [GitHub Releases](https://github.com/HytaleDE/java.hytalede.statistics/releases) or a local build into `mods/`.
4. Start the server.
5. For a new installation, set `bearerToken` and `vanityUrl` in `mods/HytaleDE_Statistics/statistics.json`. Restart the server.

The community API now uses `https://hyrp.de/api/v1/`. If your configuration uses `api.hytl.de` or `hytl.de`, the plugin switches to the new address in memory. It leaves the file and your credentials unchanged.

Check the server log for `Telemetry accepted (204 No Content)` to confirm that the API accepted your report. The [health check](https://hyrp.de/health) only confirms that the API responds.

To build the plugin locally, use `bash ./mvnw -B -Pwith-hytale clean verify` on Linux/macOS or `mvnw.cmd -B -Pwith-hytale clean verify` on Windows. Maven downloads the 0.8.3 server API from the official Hytale repository.

## Standalone getting started
1. **Install dependencies** – Java 25 is required (recommended: Eclipse Temurin 25). Use the included Maven wrapper (`bash ./mvnw` / `mvnw.cmd`) so you don't need Maven installed globally.
   - Make sure `java -version` shows Java 25 (or set `JAVA_HOME` to your Temurin 25 installation).
2. **Configure the plugin** – copy `config/statistics.json` to `config/statistics.local.json`. Set `bearerToken` without the `Bearer ` prefix and enter your `vanityUrl`.
3. **Provide metrics** – implement `HytaleServerAdapter` (or a custom `ServerMetricsProvider`) so the reporter knows how to read live player counts, slot limits, version, and enabled plugins from your server runtime.
4. **Bootstrap the plugin** – instantiate `StatisticsPlugin` with the config path and your adapter, then call `start()` during server startup. Remember to `close()` it when the server stops.

### Quickstart (clone + build)
After cloning, you can build the project via:

```
bash ./mvnw -B test
bash ./mvnw -B package
```

## Configuration Reference
| Key | Description |
| --- | --- |
| `endpoint` | The default base URL is `https://hyrp.de/api/v1/`. The plugin uses `GET server/ping` and `POST server/telemetry`. Custom endpoints keep the previous routes `GET ping` and `POST server-api/telemetry`. |
| `bearerToken` | Token (ohne `Bearer `). Den Token bekommst du hier: `https://hytalecommunity.de/serverliste/meineserver/` |
| `vanityUrl` | Teil nach `/server/` (Beispiel: `https://hytalecommunity.de/server/<vanityUrl>`). Erlaubt: `a-z0-9`, Länge 3–32. Wird `trim().toLowerCase()` gesendet. |

## Build + Run (no IDE required)
### Build
```
bash ./mvnw -B clean verify
```

Artifacts are generated under `target/` (JAR + sources JAR).

### Run (standalone server runner)
The produced JAR has a `Main-Class` and can be started directly:

```
java -jar target/hytalede-statistics-plugin-standalone-1.0.4.jar config/statistics.local.json
```


### Run continuously (scheduler, keep process running)
```
bash ./mvnw -q exec:java@server -Dexec.args="config/statistics.local.json"
```

## Payload Structure
```json
{
  "vanityUrl": "myserver123",
  "version": "1.0.0",
  "playersOnline": 0,
  "maxPlayers": 0,
  "latencyMs": 0
}
```

Optional (enabled via config):
- `sendPlayerList`: sends `"players": [{"uuid": "...", "name": "...", "joined": "2026-01-19T13:45:00Z"}]`
- `sendPluginList`: sends `"plugins": [{"name": "ExamplePlugin", "version": "1.2.3"}]`

The scheduler always keeps running even if previous attempts fail; failures only log a warning when the API host cannot be reached.
