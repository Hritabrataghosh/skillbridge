package com.skillbridge.repository;

/**
 * Optional mirror of the three collections into a real database.
 *
 * <p>The flat files in /data stay the local truth (the app must run offline),
 * but when a database is available every save() is pushed to it and the next
 * start-up reads from it instead. That is what makes the data visible in
 * MongoDB Compass while the console app keeps working without a server.</p>
 */
public interface DataSync {

    /** @return true if the in-memory store was replaced with database documents. */
    boolean pull(DataStore store);

    /** Overwrites the database copy with what is currently in memory. */
    void push(DataStore store);

    /** One line for the start-up banner. */
    String describe();
}
