package use_case.drop_object;

/** Output boundary for dropping a ball. */
public interface DropObjectOutputBoundary {

    /** Shows whether the ball was dropped and the scene that results. */
    void presentDropResult(DropObjectOutputData outputData);
}
