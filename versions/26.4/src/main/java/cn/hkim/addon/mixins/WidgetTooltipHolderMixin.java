package cn.hkim.addon.mixins;

import cn.hkim.addon.Hkim;
import cn.hkim.addon.features.impl.skyblock.ItemFeatures;
import cn.hkim.addon.mixins.accessors.AbstractContainerScreenAccessor;
import cn.hkim.addon.utils.skyblock.LocationUtils;
import cn.hkim.addon.utils.skyblock.inventory.ItemRarity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.components.WidgetTooltipHolder;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import static cn.hkim.addon.utils.ItemUtilsKt.getItemRarity;
import static cn.hkim.addon.utils.ItemUtilsKt.isSkyBlockItem;

@Mixin(WidgetTooltipHolder.class)
public class WidgetTooltipHolderMixin {

    @ModifyExpressionValue(method = "refreshTooltipForNextRenderPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/Tooltip;style()Lnet/minecraft/resources/Identifier;"))
    private Identifier hkim$rarityTooltipStyle(Identifier originalStyle) {
        if (!ItemFeatures.INSTANCE.isRarityTooltipEnabled() || !LocationUtils.INSTANCE.getInSkyBlock()) return originalStyle;
        if (!(Hkim.mc.gui.screen() instanceof AbstractContainerScreen<?> screen)) return originalStyle;
        SlotWidget widget = ((AbstractContainerScreenAccessor) screen).getHoveredSlotWidget();
        if (widget == null) return originalStyle;
        Slot slot = widget.slot();
        if (!slot.hasItem()) return originalStyle;
        ItemStack item = slot.getItem();
        if (!isSkyBlockItem(item)) return originalStyle;
        ItemRarity rarity = getItemRarity(item);
        if (rarity == null) return originalStyle;
        return rarity.getTooltipStyle();
    }
}
