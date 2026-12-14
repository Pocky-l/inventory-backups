package com.pockyl.inventorybackups.permission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.PermissionSetSupplier;
import org.jetbrains.annotations.Nullable;

import com.pockyl.inventorybackups.Config;

/**
 * The requirement of a command node: one permission node, or any of them for the command roots. Since 26.4 a command
 * may only require a {@link PermissionProviderCheck}, which hands its check nothing but a {@link PermissionSet}; the
 * mixin {@code PermissionProviderCheckMixin} passes the whole source to {@link #test} instead, so players are checked
 * through the permission system (LuckPerms and others) as before.
 * <p>
 * Unlike vanilla's {@link PermissionCheck.Require}, the client is not told that these commands need permissions, so the
 * buttons in the chat interface run without a confirmation screen; the server checks each command when it runs.
 *
 * @param node the node needed, {@code null} for any node
 */
public record NodeCheck(@Nullable Permissions.Node node) implements PermissionCheck {
    private static final String ANY = "*";

    public static final MapCodec<NodeCheck> MAP_CODEC = Codec.STRING.comapFlatMap(NodeCheck::byName,
            check -> check.node == null ? ANY : check.node.name()).fieldOf("node");

    /** Needs {@code node}. */
    public static PermissionProviderCheck<CommandSourceStack> requires(Permissions.Node node) {
        return new PermissionProviderCheck<>(new NodeCheck(node));
    }

    /** Needs any node: for the command roots. */
    public static PermissionProviderCheck<CommandSourceStack> requiresAny() {
        return new PermissionProviderCheck<>(new NodeCheck(null));
    }

    /**
     * Whether {@code supplier} may use the node. Commands always run with a {@link CommandSourceStack}; any other
     * supplier only asks which commands the client should mark as restricted, which these are not.
     */
    public boolean test(PermissionSetSupplier supplier) {
        if (supplier instanceof CommandSourceStack source) {
            return node == null ? Permissions.hasAny(source) : Permissions.has(source, node);
        }
        if (supplier instanceof ServerPlayer player) {
            return node == null ? Permissions.hasAny(player.createCommandSourceStack()) : Permissions.has(player, node);
        }
        return true;
    }

    /** Only reached without the source (the mixin did not apply): the operator level from the config. */
    @Override
    public boolean check(PermissionSet permissions) {
        return Permissions.atLevel(permissions, Config.PERMISSION_LEVEL.get());
    }

    @Override
    public MapCodec<NodeCheck> codec() {
        return MAP_CODEC;
    }

    private static DataResult<NodeCheck> byName(String name) {
        if (ANY.equals(name)) {
            return DataResult.success(new NodeCheck(null));
        }
        for (Permissions.Node node : Permissions.ALL) {
            if (node.name().equals(name)) {
                return DataResult.success(new NodeCheck(node));
            }
        }
        return DataResult.error(() -> "Unknown permission node: " + name);
    }
}
