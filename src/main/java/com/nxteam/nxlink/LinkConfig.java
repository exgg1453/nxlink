package com.nxteam.nxlink;

public final class LinkConfig {

    public static boolean mirrorActions = true;
    public static boolean mirrorItems = true;
    public static boolean mirrorChat = true;
    public static boolean mirrorMovement = false;
    public static boolean mirrorLook = false;

    public static SwingMode swingMode = SwingMode.AUTO;

    public static final int CHAT_COOLDOWN_TICKS = 40;
    public static final int CHAT_QUEUE_LIMIT = 3;
    public static final int SWING_WINDOW_TICKS = 6;
    public static final double MOVEMENT_THRESHOLD = 0.015D;

    private LinkConfig() {
    }

    public enum SwingMode {
        AUTO,
        ATTACK,
        USE
    }

    public static boolean toggle(String option) {
        switch (option.toLowerCase()) {
            case "actions":
                mirrorActions = !mirrorActions;
                return mirrorActions;
            case "items":
                mirrorItems = !mirrorItems;
                return mirrorItems;
            case "chat":
                mirrorChat = !mirrorChat;
                return mirrorChat;
            case "movement":
                mirrorMovement = !mirrorMovement;
                return mirrorMovement;
            case "look":
                mirrorLook = !mirrorLook;
                return mirrorLook;
            default:
                throw new IllegalArgumentException(option);
        }
    }

    public static void enableAll() {
        mirrorActions = true;
        mirrorItems = true;
        mirrorChat = true;
        mirrorMovement = true;
        mirrorLook = true;
        swingMode = SwingMode.AUTO;
    }

    public static String describe() {
        return "actions=" + mirrorActions
                + " items=" + mirrorItems
                + " chat=" + mirrorChat
                + " movement=" + mirrorMovement
                + " look=" + mirrorLook
                + " swing=" + swingMode.name().toLowerCase();
    }
}
