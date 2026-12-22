package com.splitwise.observer;

/** Observer pattern: anything that wants to be told about group events. */
public interface Observer {
    void update(String message);
}
