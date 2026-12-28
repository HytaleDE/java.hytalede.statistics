package de.hytalede.statistics.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatisticsConfigTest {
    @Test
    void newInstallationsUseTheCommunityApi(@TempDir Path directory) throws IOException {
        var path = directory.resolve("statistics.json");
        assertTrue(StatisticsConfigBootstrap.ensureExists(path, null));
        assertTrue(Files.readString(path).contains("https://hyrp.de/api/v1/"));
        assertCommunityRoutes(new JsonStatisticsConfigLoader(path).load());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://api.hytl.de/api/v1/",
            "https://API.HYTL.DE/api/v1",
            "https://api.hytl.de.:443/api/v1/",
            "https://hytl.de/api/v1/",
            "https://hyrp.de/api/v1"
    })
    void existingConfigsUseTheCommunityApiWithoutRewritingFiles(String endpoint, @TempDir Path directory) throws IOException {
        var path = directory.resolve("statistics.json");
        var json = """
                {
                  "endpoint": "%s",
                  "pingEndpoint": "https://api.hytl.de/api/v1/ping",
                  "bearerToken": "test-token",
                  "vanityUrl": "testserver",
                  "sendPlayerList": true,
                  "sendPluginList": true
                }
                """.formatted(endpoint);
        Files.writeString(path, json);

        var config = new JsonStatisticsConfigLoader(path).load();
        assertCommunityRoutes(config);
        assertEquals("test-token", config.bearerToken());
        assertEquals("testserver", config.vanityUrl());
        assertTrue(config.sendPlayerList());
        assertTrue(config.sendPluginList());
        assertEquals(json, Files.readString(path));
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://api.hytl.de.example.org/api/v1", "https://example.org:8443/stats/api/v1"})
    void customEndpointsKeepTheirHostAndRoutes(String base) {
        var config = new StatisticsConfig(URI.create(base), "test-token", "testserver");
        assertEquals(URI.create(base + "/ping"), config.pingEndpoint());
        assertEquals(URI.create(base + "/server-api/telemetry"), config.telemetryEndpoint());
    }

    private static void assertCommunityRoutes(StatisticsConfig config) {
        assertEquals(URI.create("https://hyrp.de/api/v1/"), config.endpoint());
        assertEquals(URI.create("https://hyrp.de/api/v1/server/ping"), config.pingEndpoint());
        assertEquals(URI.create("https://hyrp.de/api/v1/server/telemetry"), config.telemetryEndpoint());
    }
}
