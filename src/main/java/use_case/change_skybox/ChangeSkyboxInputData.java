package use_case.change_skybox;

import java.util.Objects;

/** Which sky to show: a named one, a random one, or the one for the app starting up. */
public final class ChangeSkyboxInputData {

    /** How the sky to show is picked. */
    public enum Mode {
        /** Show the sky with the given id. */
        CHOOSE,
        /** Show a random sky, different from the current one when there is a choice. */
        RANDOM,
        /**
         * Keep the sky already chosen while the app has been running, or pick a random one on first
         * start.
         */
        START_UP
    }

    private final Mode mode;
    private final String skyboxId;

    private ChangeSkyboxInputData(Mode mode, String skyboxId) {
        this.mode = mode;
        this.skyboxId = skyboxId;
    }

    /** Asks for the sky with this id. */
    public static ChangeSkyboxInputData choose(String skyboxId) {
        return new ChangeSkyboxInputData(Mode.CHOOSE, Objects.requireNonNull(skyboxId, "skyboxId"));
    }

    /** Asks for a random sky, different from the current one when there is a choice. */
    public static ChangeSkyboxInputData random() {
        return new ChangeSkyboxInputData(Mode.RANDOM, null);
    }

    /**
     * Asks for the sky to show when a scene opens: the one already chosen in this run, or a random
     * one.
     */
    public static ChangeSkyboxInputData startUp() {
        return new ChangeSkyboxInputData(Mode.START_UP, null);
    }

    public Mode getMode() {
        return mode;
    }

    /** The requested id for {@link Mode#CHOOSE}; null otherwise. */
    public String getSkyboxId() {
        return skyboxId;
    }
}
