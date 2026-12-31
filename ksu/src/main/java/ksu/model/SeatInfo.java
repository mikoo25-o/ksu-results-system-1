package ksu.model;

import java.util.Map;

/** Everything needed to draw one room: its capacity, who is where, and (for a student) which seat is theirs. */
public record SeatInfo(String room, int capacity, Integer mySeat, Map<Integer, String> seats) {}
