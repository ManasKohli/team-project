package interface_adapter.remove_object;

import use_case.remove_object.RemoveObjectInputBoundary;
import use_case.remove_object.RemoveObjectInputData;

public class RemoveObjectController {

    private final RemoveObjectInputBoundary removeObjectUseCase;

    public RemoveObjectController(RemoveObjectInputBoundary removeObjectUseCase) {
        this.removeObjectUseCase = removeObjectUseCase;
    }

    /** Removes the ball at a world position, as seen from above. Tolerance is in metres. */
    public void removeAt(double x, double y, double tolerance) {
        removeObjectUseCase.removeAt(new RemoveObjectInputData(x, y, tolerance));
    }

    public void removeAll() {
        removeObjectUseCase.removeAll();
    }
}
