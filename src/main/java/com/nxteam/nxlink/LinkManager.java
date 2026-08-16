package com.nxteam.nxlink;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.GameMode;

import java.util.Locale;

public final class LinkManager {

    private static String targetName;
    private static boolean wasSwinging;
    private static boolean wasOnGround = true;
    private static double lastX;
    private static double lastY;
    private static double lastZ;
    private static int attackWindow;
    private static int useWindow;
    private static boolean targetVisible;

    private LinkManager() {
    }

    public static void link(String name) {
        targetName = name;
        wasSwinging = false;
        wasOnGround = true;
        attackWindow = 0;
        useWindow = 0;
        targetVisible = false;
    }

    public static void unlink() {
        targetName = null;
        releaseKeys();
    }

    public static boolean isLinked() {
        return targetName != null;
    }

    public static String getTargetName() {
        return targetName;
    }

    public static boolean isTargetVisible() {
        return targetVisible;
    }

    public static boolean matchesTarget(String name) {
        return targetName != null && name != null && targetName.equalsIgnoreCase(name.trim());
    }

    public static void onClientTick(MinecraftClient client) {
        if (targetName == null) {
            return;
        }

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) {
            return;
        }

        AbstractClientPlayerEntity target = findTarget(client);
        targetVisible = target != null;

        if (target == null || target == player) {
            releaseKeys();
            return;
        }

        if (LinkConfig.mirrorLook) {
            player.setYaw(target.getYaw());
            player.setPitch(target.getPitch());
            player.headYaw = target.getYaw();
        }

        if (LinkConfig.mirrorItems) {
            mirrorHeldItem(client, player, target);
        }

        if (LinkConfig.mirrorActions) {
            mirrorActions(client, target);
        }

        if (LinkConfig.mirrorMovement) {
            mirrorMovement(client, target);
        }

        wasSwinging = target.handSwinging;
        wasOnGround = target.isOnGround();
        lastX = target.getX();
        lastY = target.getY();
        lastZ = target.getZ();
    }

    private static AbstractClientPlayerEntity findTarget(MinecraftClient client) {
        for (AbstractClientPlayerEntity candidate : client.world.getPlayers()) {
            if (candidate.getGameProfile().getName().equalsIgnoreCase(targetName)) {
                return candidate;
            }
        }
        return null;
    }

    private static void mirrorActions(MinecraftClient client, AbstractClientPlayerEntity target) {
        GameOptions options = client.options;

        options.sneakKey.setPressed(target.isSneaking());
        options.sprintKey.setPressed(target.isSprinting());

        boolean jumped = wasOnGround && !target.isOnGround() && target.getY() - lastY > 0.04D;
        options.jumpKey.setPressed(jumped);

        boolean usingItem = target.isUsingItem();
        boolean startedSwing = !wasSwinging && target.handSwinging;

        if (startedSwing && !usingItem) {
            if (resolveSwingAsUse(target)) {
                useWindow = LinkConfig.SWING_WINDOW_TICKS;
                pressOnce(options.useKey);
            } else {
                attackWindow = LinkConfig.SWING_WINDOW_TICKS;
                pressOnce(options.attackKey);
            }
        }

        if (attackWindow > 0) {
            attackWindow--;
        }
        if (useWindow > 0) {
            useWindow--;
        }

        options.attackKey.setPressed(attackWindow > 0);
        options.useKey.setPressed(usingItem || useWindow > 0);
    }

    private static boolean resolveSwingAsUse(AbstractClientPlayerEntity target) {
        switch (LinkConfig.swingMode) {
            case ATTACK:
                return false;
            case USE:
                return true;
            default:
                return target.getMainHandStack().getItem() instanceof BlockItem;
        }
    }

    private static void pressOnce(KeyBinding binding) {
        String translationKey = binding.getBoundKeyTranslationKey();
        if (translationKey == null || translationKey.isEmpty()) {
            return;
        }
        InputUtil.Key key = InputUtil.fromTranslationKey(translationKey);
        if (key != InputUtil.UNKNOWN_KEY) {
            KeyBinding.onKeyPressed(key);
        }
    }

    private static void mirrorHeldItem(MinecraftClient client, ClientPlayerEntity player, AbstractClientPlayerEntity target) {
        ItemStack targetStack = target.getMainHandStack();
        PlayerInventory inventory = player.getInventory();

        if (targetStack.isEmpty()) {
            return;
        }

        if (inventory.getStack(inventory.selectedSlot).getItem() == targetStack.getItem()) {
            return;
        }

        for (int slot = 0; slot < 9; slot++) {
            if (inventory.getStack(slot).getItem() == targetStack.getItem()) {
                inventory.selectedSlot = slot;
                return;
            }
        }

        if (client.interactionManager != null && client.interactionManager.getCurrentGameMode() == GameMode.CREATIVE) {
            ItemStack copy = targetStack.copy();
            inventory.setStack(inventory.selectedSlot, copy);
            client.interactionManager.clickCreativeStack(copy, 36 + inventory.selectedSlot);
        }
    }

    private static void mirrorMovement(MinecraftClient client, AbstractClientPlayerEntity target) {
        GameOptions options = client.options;

        double deltaX = target.getX() - lastX;
        double deltaZ = target.getZ() - lastZ;

        double yaw = Math.toRadians(target.getYaw());
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double rightX = Math.cos(yaw);
        double rightZ = Math.sin(yaw);

        double forwardAmount = deltaX * forwardX + deltaZ * forwardZ;
        double rightAmount = deltaX * rightX + deltaZ * rightZ;

        options.forwardKey.setPressed(forwardAmount > LinkConfig.MOVEMENT_THRESHOLD);
        options.backKey.setPressed(forwardAmount < -LinkConfig.MOVEMENT_THRESHOLD);
        options.rightKey.setPressed(rightAmount > LinkConfig.MOVEMENT_THRESHOLD);
        options.leftKey.setPressed(rightAmount < -LinkConfig.MOVEMENT_THRESHOLD);
    }

    private static void releaseKeys() {
        MinecraftClient client = MinecraftClient.getInstance();
        GameOptions options = client.options;
        if (options == null) {
            return;
        }
        options.sneakKey.setPressed(false);
        options.sprintKey.setPressed(false);
        options.jumpKey.setPressed(false);
        options.attackKey.setPressed(false);
        options.useKey.setPressed(false);
        options.forwardKey.setPressed(false);
        options.backKey.setPressed(false);
        options.leftKey.setPressed(false);
        options.rightKey.setPressed(false);
    }

    public static String normalize(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }
}
