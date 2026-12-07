package interface_adapter.drop_object;

import interface_adapter.simulation.SimulationViewModel;
import java.util.Objects;
import use_case.drop_object.DropObjectOutputBoundary;
import use_case.drop_object.DropObjectOutputData;

/** Shows drop results in the drop panel and the simulation view. */
public final class DropObjectPresenter implements DropObjectOutputBoundary {

    private final DropObjectViewModel viewModel;
    private final SimulationViewModel simulationViewModel;

    /** Creates a presenter that updates these view models. */
    public DropObjectPresenter(DropObjectViewModel viewModel,
            SimulationViewModel simulationViewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.simulationViewModel =
                Objects.requireNonNull(simulationViewModel, "simulationViewModel");
    }

    @Override
    public void presentDropResult(DropObjectOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel.setLastDropSuccessful(outputData.wasDropped());
        if (outputData.wasDropped()) {
            int historyLength = outputData.getHistoryLength();
            simulationViewModel.setState(simulationViewModel.getState()
                    .withHistory(outputData.getScene().getBalls(), "Ball dropped",
                            historyLength - 1, historyLength));
        }
    }
}
