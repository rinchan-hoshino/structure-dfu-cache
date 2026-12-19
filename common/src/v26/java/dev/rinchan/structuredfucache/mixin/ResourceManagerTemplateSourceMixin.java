package dev.rinchan.structuredfucache.mixin;

import dev.rinchan.structuredfucache.cache.StructureDfuSkipScope;
import dev.rinchan.structuredfucache.cache.StructureOverlayResourceManager;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.loader.ResourceManagerTemplateSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Minecraft 26.x: Scopes ResourceManagerTemplateSource.load calls that read from a mounted
 * StructureOverlayResourceManager so TemplateSourceMixin can skip redundant DFU work.
 */
@Mixin(ResourceManagerTemplateSource.class)
abstract class ResourceManagerTemplateSourceMixin {
    @Shadow
    private ResourceManager resourceManager;

    @Inject(method = "load(Lnet/minecraft/resources/Identifier;)Ljava/util/Optional;", at = @At("HEAD"))
    private void structureDfuCache$enterResourceLoad(
        Identifier id,
        CallbackInfoReturnable<Optional<StructureTemplate>> cir
    ) {
        if (id != null) {
            StructureDfuSkipScope.push(this.resourceManager instanceof StructureOverlayResourceManager);
        }
    }

    @Inject(method = "load(Lnet/minecraft/resources/Identifier;)Ljava/util/Optional;", at = @At("RETURN"))
    private void structureDfuCache$exitResourceLoad(
        Identifier id,
        CallbackInfoReturnable<Optional<StructureTemplate>> cir
    ) {
        if (id != null) {
            StructureDfuSkipScope.pop();
        }
    }
}
