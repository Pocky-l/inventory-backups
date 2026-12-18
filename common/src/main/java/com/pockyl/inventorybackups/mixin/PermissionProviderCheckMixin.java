package com.pockyl.inventorybackups.mixin;

import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSetSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.pockyl.inventorybackups.permission.NodeCheck;

/** Hands the whole command source to the mod's {@link NodeCheck}, so it can ask the permission system about players. */
@Mixin(PermissionProviderCheck.class)
public abstract class PermissionProviderCheckMixin {
    @Inject(method = "test(Lnet/minecraft/server/permissions/PermissionSetSupplier;)Z", at = @At("HEAD"), cancellable = true)
    private void inventorybackups$testNode(PermissionSetSupplier supplier, CallbackInfoReturnable<Boolean> cir) {
        if (((PermissionProviderCheck<?>) (Object) this).test() instanceof NodeCheck check) {
            cir.setReturnValue(check.test(supplier));
        }
    }
}
