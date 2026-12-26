package cn.hkim.addon.mixins.accessors;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {

    @Accessor("destroyProgress")
    float getDestroyProgress();

    @NotNull
    @Accessor("destroyBlockPos")
    BlockPos getDestroyBlockPos();

    @Accessor("destroyBlockPos")
    void setDestroyBlockPos(@NotNull BlockPos pos);
}
