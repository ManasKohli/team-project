package interface_adapter.drop_object;

/** The outcome of the last drop, for the drop panel to show. */
public final class DropObjectViewModel {

    private boolean hasDropResult;
    private boolean lastDropSuccessful;

    /** Returns whether a drop has been tried yet. */
    public boolean hasDropResult() {
        return hasDropResult;
    }

    /** Returns whether the last drop added a ball. */
    public boolean wasLastDropSuccessful() {
        return lastDropSuccessful;
    }

    /** Returns the message for the last drop, or "" before the first one. */
    public String getStatusMessage() {
        if (!hasDropResult) {
            return "";
        }
        return lastDropSuccessful ? "Ball dropped" : "Click inside the terrain to drop a ball";
    }

    void setLastDropSuccessful(boolean successful) {
        this.hasDropResult = true;
        this.lastDropSuccessful = successful;
    }
}
