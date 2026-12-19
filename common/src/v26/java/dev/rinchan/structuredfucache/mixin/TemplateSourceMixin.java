package dev.rinchan.structuredfucache.mixin;

import com.mojang.datafixers.DataFixer;
import dev.rinchan.structuredfucache.cache.StructureDfuSkipScope;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.levelgen.structure.templatesystem.loader.TemplateSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Minecraft 26.x: Skips redundant DataFixTypes.STRUCTURE.updateToCurrentVersion calls (including
 * third-party MixinDataFixTypes fixers) when loading a verified structure from the mounted overlay.
 */
@Mixin(TemplateSource.class)
abstract class TemplateSourceMixin {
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
