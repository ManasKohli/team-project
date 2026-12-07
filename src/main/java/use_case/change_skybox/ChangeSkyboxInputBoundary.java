package use_case.change_skybox;

/** Input boundary for changing the sky behind the terrain. */
public interface ChangeSkyboxInputBoundary {

    /** Shows the sky the input asks for: a named one, a random one, or the start-up one. */
    void execute(ChangeSkyboxInputData inputData);
}
