package utils.observer;

/**
 * Receives notifications when application data changes.
 */
public interface Observer {
    /**
     * Updates the observer after a data change.
     */
    void update();
}
