package use_case.remove_object;

public interface RemoveObjectInputBoundary {

    /** Removes the top-most ball under the given world position, if there is one. */
    void removeAt(RemoveObjectInputData inputData);

    /** Removes every ball from the current scene. */
    void removeAll();
}
