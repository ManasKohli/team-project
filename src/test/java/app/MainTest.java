package app;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MainTest {

    @Test
    void appOpensOnTheTownScene() {
        assertEquals("Town", Main.sampleScenes().keySet().iterator().next());
        assertEquals("Town", Main.sampleScenes().get("Town").get().getTerrain().getName());
    }
}
