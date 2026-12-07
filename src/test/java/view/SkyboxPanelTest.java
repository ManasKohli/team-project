package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import interface_adapter.change_skybox.ChangeSkyboxController;
import interface_adapter.change_skybox.ChangeSkyboxPresenter;
import interface_adapter.change_skybox.SkyboxViewModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;
import use_case.change_skybox.ChangeSkyboxDataAccessInterface;
import use_case.change_skybox.ChangeSkyboxInteractor;
import use_case.change_skybox.SkyboxOption;

class SkyboxPanelTest {
    private final List<SkyboxOption> options = List.of(
            new SkyboxOption("a", "Sky A"), new SkyboxOption("b", "Sky B"),
            new SkyboxOption("broken", "Broken"));
    private final List<String> loaded = new ArrayList<>();
    private final List<Skybox> shown = new ArrayList<>();
    private String current;

    private SkyboxPanel build() {
        ChangeSkyboxDataAccessInterface skies = new ChangeSkyboxDataAccessInterface() {
            @Override
            public List<SkyboxOption> availableSkyboxes() {
                return options;
            }

            @Override
            public String getCurrentSkyboxId() {
                return current;
            }

            @Override
            public void setCurrentSkyboxId(String skyboxId) {
                current = skyboxId;
            }
        };
        SkyboxViewModel viewModel = new SkyboxViewModel();
        ChangeSkyboxController controller = new ChangeSkyboxController(
                new ChangeSkyboxInteractor(skies, new ChangeSkyboxPresenter(viewModel),
                        new Random(4)));
        SkyTextureSource textures = id -> {
            loaded.add(id);
            return id.equals("broken") ? Optional.empty() : Optional.of((x, y, z) -> 0);
        };
        SkyboxPanel panel = new SkyboxPanel(controller, viewModel, textures, shown::add);
        current = "a";
        controller.startUp();
        return panel;
    }

    @Test
    void showsTheStartUpSky() {
        SkyboxPanel panel = build();
        assertEquals("Sky A", panel.selectedName());
        assertEquals(List.of("a"), loaded);
        assertNotNull(shown.get(0));
    }

    @Test
    void pickingSkyShowsIt() {
        SkyboxPanel panel = build();
        panel.choose(1);
        assertEquals("b", current);
        assertEquals("Sky B", panel.selectedName());
        assertEquals(List.of("a", "b"), loaded);
        assertEquals(2, shown.size());
    }

    @Test
    void randomChangesTheSky() {
        SkyboxPanel panel = build();
        panel.clickRandom();
        assertNotEquals("a", current);
        assertEquals(options.stream().filter(o -> o.id().equals(current))
                        .findFirst().orElseThrow().name(),
                panel.selectedName());
    }

    @Test
    void skyWhosePicturesAreMissingFallsBackToThePlainBackground() {
        SkyboxPanel panel = build();
        panel.choose(2);
        assertNull(shown.get(shown.size() - 1));
    }
}
