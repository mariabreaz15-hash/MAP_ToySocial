package utils.observer;

/**
 * Represents an object that notifies registered observers.
 */
public interface Observable {
    /**Registers an observer.*/
    void addObserver(Observer observer);
    /**Removes a registered observer.*/
    void removeObserver(Observer observer);
    /**Notifies all registered observers.*/
    void notifyObservers();
}
