package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import data_access.LlmTerrainSource;
import data_access.OfflineTerrainSource;
import data_access.SkyboxRepository;
import java.util.Random;
import org.junit.jupiter.api.Test;

class AppBuilderTest {

    @Test
    void fallsBackToTheOfflineSourceWithNoApiKey() {
        assertInstanceOf(OfflineTerrainSource.class, AppBuilder.terrainSource(null));
        assertInstanceOf(OfflineTerrainSource.class, AppBuilder.terrainSource(""));
        assertInstanceOf(OfflineTerrainSource.class, AppBuilder.terrainSource("   "));
    }

    @Test
    void routesToOpenRouterWhenAnApiKeyIsConfigured() {
        assertInstanceOf(LlmTerrainSource.class, AppBuilder.terrainSource("sk-test-key"));
    }

    @Test
    void appStartPicksSkyAndSwitchingScenesKeepsIt() {
        SkyboxRepository skies = new SkyboxRepository();
        new AppBuilder(Main.townPreviewScene(), new data_access.SceneTerrainMapper())
                .addSkyboxUseCase(skies, new Random(5));
        String first = skies.getCurrentSkyboxId();
        assertNotNull(first);

        new AppBuilder(Main.flatPreviewScene(), new data_access.SceneTerrainMapper())
                .addSkyboxUseCase(skies, new Random(6));
        assertEquals(first, skies.getCurrentSkyboxId());
    }
}
