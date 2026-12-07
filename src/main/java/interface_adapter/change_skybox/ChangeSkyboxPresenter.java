package interface_adapter.change_skybox;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import use_case.change_skybox.ChangeSkyboxOutputBoundary;
import use_case.change_skybox.ChangeSkyboxOutputData;
import use_case.change_skybox.SkyboxOption;

/** Turns change-skybox results into the state the sky controls show. */
public final class ChangeSkyboxPresenter implements ChangeSkyboxOutputBoundary {

    private final SkyboxViewModel viewModel;

    /** Creates a presenter that updates this view model. */
    public ChangeSkyboxPresenter(SkyboxViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
    }

    @Override
    public void prepareSuccessView(ChangeSkyboxOutputData outputData) {
        List<String> ids = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (SkyboxOption option : outputData.getOptions()) {
            ids.add(option.id());
            names.add(option.name());
        }
        viewModel.setState(new SkyboxState(ids, names, outputData.getSelected().id(), ""));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setState(viewModel.getState().withError(errorMessage));
    }
}
