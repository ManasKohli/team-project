package use_case.change_skybox;

/** Output boundary for changing the sky. */
public interface ChangeSkyboxOutputBoundary {

    /** Shows the selected sky and the list of skies to choose from. */
    void prepareSuccessView(ChangeSkyboxOutputData outputData);

    /** Reports why no sky could be shown. */
    void prepareFailView(String errorMessage);
}
