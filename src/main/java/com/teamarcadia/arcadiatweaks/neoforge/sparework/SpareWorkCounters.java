package com.teamarcadia.arcadiatweaks.neoforge.sparework;

/**
 * How many times each spare work shortcut was taken. Read by the GameTests, to prove a shortcut really runs, and
 * by the log line of a stopping server. Plain counters: a lost increment on another thread changes nothing.
 *
 * @author vyrriox
 */
public final class SpareWorkCounters {

    public static long fastSuiteLookupsSkipped;
    public static long structureLookupsOnLoadedChunk;
    public static long tackleBoxSearchesSkipped;
    public static long veinSaves;
    /** Longest time a vein save kept the server thread. */
    public static long veinSaveServerNanos;
    public static long veinSearchesIndexed;
    public static long questFilesQueued;

    private SpareWorkCounters() {}
}
