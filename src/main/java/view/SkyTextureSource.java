package view;

import java.util.Optional;

/** Finds the pictures for a sky id. The view owns this port; {@code app.AppBuilder} plugs in the files. */
@FunctionalInterface
public interface SkyTextureSource {

    Optional<SkyTexture> load(String skyboxId);
}
