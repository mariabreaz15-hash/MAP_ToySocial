package utils.observer;
import utils.events.Event;

/**
 * Receives events of a specific type.
 *
 * @param <E> the event type
 */
public interface EventObserver<E extends Event> {
    /**
     * Handles a published event.
     */
    void update(E event);
}
