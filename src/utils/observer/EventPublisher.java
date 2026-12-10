package utils.observer;
import utils.events.Event;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Thread-safe implementation of typed event publishing.
 */
public class EventPublisher<E extends Event> implements EventObservable<E> {
    private final List<EventObserver<E>> observers=new CopyOnWriteArrayList<>();
    /**Registers an observer once.*/
    @Override
    public void addObserver(EventObserver<E> observer){
        if(!observers.contains(observer)){
            observers.add(observer);
        }
    }
    /**Removes a registered observer.*/
    @Override
    public void removeObserver(EventObserver<E> observer){
        observers.remove(observer);
    }
    /**Publishes an event to registered observers.*/
    @Override
    public void notifyObservers(E event){
        observers.forEach(observer->observer.update(event));
    }
}
