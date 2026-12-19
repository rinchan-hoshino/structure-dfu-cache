package dev.rinchan.structuredfucache.mixin;

import com.mojang.datafixers.DataFixer;
import dev.rinchan.structuredfucache.cache.StructureCacheBootstrap;
import dev.rinchan.structuredfucache.cache.StructureDfuSkipScope;
import dev.rinchan.structuredfucache.cache.StructureOverlayResourceManager;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Minecraft 1.21.1:
 * 1. Injects at RETURN of StructureTemplateManager.<init> and onResourceManagerReload to mount
 *    StructureOverlayResourceManager.
 * 2. Scopes loadFromResource reads from the mounted overlay and skips redundant
 *    DataFixTypes.STRUCTURE.updateToCurrentVersion calls (including third-party MixinDataFixTypes).
 */
@Mixin(StructureTemplateManager.class)
abstract class StructureTemplateManagerMixin {
    @Shadow
    private ResourceManager resourceManager;

    @Shadow
    @Final
    private DataFixer fixerUpper;

    @Inject(method = {"<init>", "onResourceManagerReload"}, at = @At("RETURN"))
    private void structureDfuCache$prepareResources(CallbackInfo callback) {
        this.resourceManager = StructureCacheBootstrap.prepare(this.resourceManager, this.fixerUpper);
    }

    @Inject(method = "loadFromResource", at = @At("HEAD"))
    private void structureDfuCache$enterResourceLoad(
        ResourceLocation id,
        CallbackInfoReturnable<Optional<StructureTemplate>> cir
    ) {
        if (id != null) {
            StructureDfuSkipScope.push(this.resourceManager instanceof StructureOverlayResourceManager);
        }
    }

    @Inject(method = "loadFromResource", at = @At("RETURN"))
    private void structureDfuCache$exitResourceLoad(
        ResourceLocation id,
        CallbackInfoReturnable<Optional<StructureTemplate>> cir
    ) {
        if (id != null) {
            StructureDfuSkipScope.pop();
        }
    }

    @Redirect(
        method = "readStructure(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/datafix/DataFixTypes;updateToCurrentVersion(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;I)Lnet/minecraft/nbt/CompoundTag;"
        )
    )
    private CompoundTag structureDfuCache$skipVerifiedResourceDfu(
        DataFixTypes type,
        DataFixer fixer,
        CompoundTag tag,
        int dataVersion
    ) {
        if (StructureDfuSkipScope.shouldSkipDfu(dataVersion)) {
            return tag;
        }
        return type.updateToCurrentVersion(fixer, tag, dataVersion);
    }
}
