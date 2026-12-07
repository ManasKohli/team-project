package use_case.change_skybox;

import java.util.Objects;

/** A sky the user can pick: a stable id and the name shown for it. Plain data, with no pictures. */
public record SkyboxOption(String id, String name) {
    /** Checks that the id and name are present. */
    public SkyboxOption {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
    }
}
