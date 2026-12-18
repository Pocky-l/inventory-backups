package com.pockyl.inventorybackups.gametest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.neoforged.neoforge.server.permission.PermissionAPI;

import com.pockyl.inventorybackups.Config;
import com.pockyl.inventorybackups.InventoryBackups;
import com.pockyl.inventorybackups.event.CommonEvents;
import com.pockyl.inventorybackups.permission.NodeCheck;
import com.pockyl.inventorybackups.permission.Permissions;

/**
 * Permission nodes: registered with the PermissionAPI and falling back to the operator level without a permission mod.
 */
public final class PermissionTests {
    private PermissionTests() {
    }

    @ModTest
    public static void nodesFallBackToOperatorLevel(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = TestPlayers.join(helper);
        try {
            for (Permissions.Node node : Permissions.ALL) {
                helper.assertTrue(PermissionAPI.getRegisteredNodes().stream().anyMatch(registered -> registered.getNodeName().equals(node.nodeName())),
                        "Node not registered: " + node.nodeName());
                helper.assertTrue(node.nodeName().startsWith("inventorybackups."), "Unexpected node name " + node.nodeName());
                helper.assertFalse(Permissions.has(player, node), "Non-operator granted " + node.nodeName());
            }
            helper.assertFalse(Permissions.hasAny(player.createCommandSourceStack()), "Non-operator can use the commands");

            // The test server grants operators no level, so lower the required level instead of making the player an op.
            Config.PERMISSION_LEVEL.set(0);
            for (Permissions.Node node : Permissions.ALL) {
                helper.assertTrue(Permissions.has(player, node), "Configured level ignored for " + node.nodeName());
            }
            Config.PERMISSION_LEVEL.set(2);
            helper.assertFalse(Permissions.has(player, Permissions.RESTORE), "Raised level still granted");

            helper.assertTrue(Permissions.has(server.createCommandSourceStack(), Permissions.EDIT), "Console denied");
            helper.succeed();
        } finally {
            Config.PERMISSION_LEVEL.set(2);
            TestPlayers.leave(helper, player);
        }
    }

    /**
     * Since 26.4 commands may only require a vanilla permission check: the nodes still decide who may use the commands,
     * through the mixin that hands {@code NodeCheck} the whole source.
     */
    @ModTest
    public static void commandsFollowTheNodes(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer player = TestPlayers.join(helper);
        try {
            // The server's dispatcher is no longer reachable since 26.4: the same commands in a dispatcher of the test.
            CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
            CommonEvents.registerCommands(dispatcher);
            CommandNode<CommandSourceStack> root = dispatcher.getRoot();
            CommandNode<CommandSourceStack> inventory = root.getChild("inventory");
            CommandNode<CommandSourceStack> search = root.getChild("invsearch");
            helper.assertTrue(inventory != null && search != null, "Commands not registered");
            CommandNode<CommandSourceStack> restore = inventory.getChild("set");

            helper.assertFalse(inventory.canUse(player.createCommandSourceStack()), "Non-operator sees /inventory");
            helper.assertFalse(search.canUse(player.createCommandSourceStack()), "Non-operator sees /invsearch");
            helper.assertTrue(inventory.canUse(server.createCommandSourceStack()), "Console denied /inventory");
            helper.assertTrue(restore.canUse(server.createCommandSourceStack()), "Console denied /inventory set");

            Config.PERMISSION_LEVEL.set(0);
            helper.assertTrue(inventory.canUse(player.createCommandSourceStack()), "Granted player denied /inventory");
            helper.assertTrue(restore.canUse(player.createCommandSourceStack()), "Granted player denied /inventory set");
            Config.PERMISSION_LEVEL.set(2);

            // What the client is told: not restricted, so the chat buttons run without a confirmation screen. Without
            // the mixin the check would only see the empty permission set and fail.
            PermissionSetSupplier noPermissions = () -> PermissionSet.NO_PERMISSIONS;
            helper.assertTrue(NodeCheck.requires(Permissions.RESTORE).test(noPermissions), "Mixin not applied: command marked restricted");
            helper.succeed();
        } finally {
            Config.PERMISSION_LEVEL.set(2);
            TestPlayers.leave(helper, player);
        }
    }
}
