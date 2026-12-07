package interface_adapter.remove_object;

public final class RemoveObjectViewModel {

    private boolean hasResult;
    private int lastRemovedCount;

    public boolean hasResult() {
        return hasResult;
    }

    public int getLastRemovedCount() {
        return lastRemovedCount;
    }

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
