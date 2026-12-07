package use_case.remove_object;

/** Input boundary for removing balls from the scene. */
public interface RemoveObjectInputBoundary {

    /** Removes the top-most ball under the given world position, if there is one. */
    void removeAt(RemoveObjectInputData inputData);

    /** Removes every ball from the current scene. */
    void removeAll();
}
