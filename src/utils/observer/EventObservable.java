package utils.observer;
import utils.events.Event;

/**
 * Publishes typed events to registered observers.
 */
public interface EventObservable<E extends Event> {
    /**Registers an observer.*/
    void addObserver(EventObserver<E> observer);
    /**Removes an observer.*/
    void removeObserver(EventObserver<E> observer);
    /**Publishes an event.*/
    void notifyObservers(E event);
}
