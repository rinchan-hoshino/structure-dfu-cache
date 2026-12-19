package dev.rinchan.structuredfucache.e2e.mixin;

import com.mojang.datafixers.DataFixer;
import dev.rinchan.structuredfucache.e2e.E2eDataFixTypesTracker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DataFixTypes.class)
abstract class E2eDataFixTypesMixin {
    @Inject(
        method = "update(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;",
        at = @At("RETURN"),
        cancellable = true
    )
    private void e2e$simulateThirdPartyModFixer(
        DataFixer fixer,
        CompoundTag tag,
        int version,
        int newVersion,
        CallbackInfoReturnable<CompoundTag> cir
    ) {
        CompoundTag original = cir.getReturnValue();
        CompoundTag updated = E2eDataFixTypesTracker.onUpdate((DataFixTypes) (Object) this, original);
        if (updated != original) {
            cir.setReturnValue(updated);
        }
    }
}
