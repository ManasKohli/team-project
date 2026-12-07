package use_case.change_skybox;

public interface ChangeSkyboxOutputBoundary {

    void prepareSuccessView(ChangeSkyboxOutputData outputData);

    void prepareFailView(String errorMessage);
}
