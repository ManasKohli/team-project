package interface_adapter.remove_object;

import interface_adapter.simulation.SimulationViewModel;
import use_case.remove_object.RemoveObjectOutputBoundary;
import use_case.remove_object.RemoveObjectOutputData;

import java.util.Objects;

public final class RemoveObjectPresenter implements RemoveObjectOutputBoundary {

    private final RemoveObjectViewModel viewModel;
    private final SimulationViewModel simulationViewModel;

    public RemoveObjectPresenter(RemoveObjectViewModel viewModel, SimulationViewModel simulationViewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.simulationViewModel = Objects.requireNonNull(simulationViewModel, "simulationViewModel");
    }

    @Override
    public void presentRemoveResult(RemoveObjectOutputData outputData) {
        Objects.requireNonNull(outputData, "outputData");
        viewModel.setLastRemovedCount(outputData.getRemovedCount());
        if (outputData.getRemovedCount() > 0) {
            int historyLength = outputData.getHistoryLength();
            simulationViewModel.setState(simulationViewModel.getState()
                    .withHistory(outputData.getScene().getBalls(), viewModel.getStatusMessage(),
                            historyLength - 1, historyLength));
        }
    }
}
