package use_case.drop_object;

/** Input boundary for dropping a ball onto the terrain. */
public interface DropObjectInputBoundary {

    /** Drops a ball at the requested position, if that position is on the terrain. */
    void execute(DropObjectInputData inputData);

}
