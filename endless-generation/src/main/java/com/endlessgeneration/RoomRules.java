package com.endlessgeneration;

/**
 * Which room goes where: plain rules with no Minecraft types, so they can be tested on their own.
 */
public final class RoomRules {
    private RoomRules() {}

    /**
     * The first floor a room can appear on, from its file name (without .nbt): a part {@code f<N>} after the type,
     * e.g. {@code room_f3_forge} = floor 3 and deeper. No such part (or f0) = every floor.
     */
    public static int minFloor(String name) {
        String[] parts = name.split("_");
        for (int i = 1; i < parts.length; i++) {
            String p = parts[i];
            if (p.length() >= 2 && p.charAt(0) == 'f' && p.substring(1).chars().allMatch(Character::isDigit)) {
                try {
                    int floor = Integer.parseInt(p.substring(1));
                    if (floor >= 1) return floor;
                } catch (NumberFormatException ignored) {
                    // too many digits: not a floor tag
                }
            }
        }
        return 1;
    }

    /**
     * The last floor a room can appear on, from its file name: a part {@code to<N>} after the type,
     * e.g. {@code room_to8_crypt} = floors up to 8. No such part (or to0) = no last floor.
     */
    public static int maxFloor(String name) {
        String[] parts = name.split("_");
        for (int i = 1; i < parts.length; i++) {
            String p = parts[i];
            if (p.length() >= 3 && p.startsWith("to") && p.substring(2).chars().allMatch(Character::isDigit)) {
                try {
                    int floor = Integer.parseInt(p.substring(2));
                    if (floor >= 1) return floor;
                } catch (NumberFormatException ignored) {
                    // too many digits: not a floor tag
                }
            }
        }
        return Integer.MAX_VALUE;
    }

    /** Whether a room whose first floor is {@code minFloor} may be used on {@code floor}. */
    public static boolean allowedOn(int minFloor, int floor) {
        return allowedOn(minFloor, Integer.MAX_VALUE, floor);
    }

    /** Whether a room for floors {@code minFloor} to {@code maxFloor} may be used on {@code floor}. */
    public static boolean allowedOn(int minFloor, int maxFloor, int floor) {
        return floor >= minFloor && floor <= maxFloor;
    }

    /**
     * How likely a room is to be picked for the next spot. 0 = never.
     * depth = how many rooms away from the floor's start this room is; floor = the run's current floor.
     */
    public static int weight(String type, int minFloor, int depth, int floor, int roomsSinceRest,
                             boolean deadEndAllowed, boolean isDeadEnd) {
        return weight(type, minFloor, Integer.MAX_VALUE, depth, floor, roomsSinceRest, deadEndAllowed, isDeadEnd);
    }

    /** As above, for a room that stops appearing after {@code maxFloor}. */
    public static int weight(String type, int minFloor, int maxFloor, int depth, int floor, int roomsSinceRest,
                             boolean deadEndAllowed, boolean isDeadEnd) {
        if (isDeadEnd && !deadEndAllowed) return 0;
        if (!allowedOn(minFloor, maxFloor, floor)) return 0;                   // a deeper floor's room
        return switch (type) {
            case "start" -> 0;                                       // only ever used for the first room
            case "corridor" -> 50;
            case "room" -> 30;
            case "loot" -> depth >= 3 ? 8 : 0;                       // no loot right next to the start
            case "rest" -> roomsSinceRest >= 12 ? 40 : 0;            // a rest room roughly every 12+ rooms
            case "boss" -> 0;                                        // placed separately, at the floor's edge (placeBoss)
            case "exit" -> 0;                                        // built behind the boss room once the boss is dead
            default -> 10;
        };
    }

    /**
     * The boss room's doors to try for the exit room, best first: the one across the room from the entrance, then
     * the side ones. Doors face out of the room; the entrance itself is left out.
     */
    public static java.util.List<net.minecraft.core.Direction> exitDoorOrder(java.util.List<net.minecraft.core.Direction> doors,
                                                                          net.minecraft.core.Direction entrance) {
        java.util.List<net.minecraft.core.Direction> out = new java.util.ArrayList<>();
        for (net.minecraft.core.Direction d : doors) if (d == entrance.getOpposite()) out.add(d);
        for (net.minecraft.core.Direction d : doors) if (d != entrance && d != entrance.getOpposite()) out.add(d);
        return out;
    }

    /** Extra luck in the dungeon on this floor: better loot (entries with a "quality") gets more common deeper down. */
    public static double luck(int floor, double perFloor) {
        return Math.max(0, floor - 1) * perFloor;
    }

    /** What a pad (the boss room's way in, or the way down) does this moment. */
    public enum Pad { IDLE, COUNTING, GO }

    /**
     * A pad works at once when every member still playing stands on it. With half or more on it, it counts down and
     * works after {@code need} ticks of that; with fewer it does nothing.
     */
    public static Pad pad(int standing, int playing, int waited, int need) {
        if (playing <= 0 || standing <= 0) return Pad.IDLE;
        if (standing >= playing) return Pad.GO;
        if (standing * 2 < playing) return Pad.IDLE;
        return waited >= need ? Pad.GO : Pad.COUNTING;
    }
}
