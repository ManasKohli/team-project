package interface_adapter.remove_object;

/** The outcome of the last removal, for the drop panel to show. */
public final class RemoveObjectViewModel {

    private boolean hasResult;
    private int lastRemovedCount;

    /** Returns whether a removal has been tried yet. */
    public boolean hasResult() {
        return hasResult;
    }

    public int getLastRemovedCount() {
        return lastRemovedCount;
    }

    /** Returns the message for the last removal, or "" before the first one. */
    public String getStatusMessage() {
        if (!hasResult) {
            return "";
        }
        if (lastRemovedCount == 0) {
            return "No ball there";
        }
        return lastRemovedCount == 1 ? "Ball removed" : lastRemovedCount + " balls removed";
    }

    void setLastRemovedCount(int count) {
        this.hasResult = true;
        this.lastRemovedCount = count;
    }
}
