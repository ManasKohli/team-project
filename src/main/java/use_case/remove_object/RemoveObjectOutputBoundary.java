package use_case.remove_object;

/** Output boundary for removing balls. */
public interface RemoveObjectOutputBoundary {

    /** Shows how many balls were removed and the scene that results. */
    void presentRemoveResult(RemoveObjectOutputData outputData);
}
