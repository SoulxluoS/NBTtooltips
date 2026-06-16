package net.mision_thi.nbttooltips.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.mision_thi.nbttooltips.NBTtooltipsMod;
import net.mision_thi.nbttooltips.tooltips.TooltipChanger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

import static net.mision_thi.nbttooltips.NBTtooltipsMod.client;

@Mixin(ItemStack.class)
public abstract class mision_thi_TooltipChanger {

	@Shadow public abstract boolean isEmpty();

	@Unique private boolean shouldShow = false;

	@Redirect(method = "getTooltipLines", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/TooltipFlag;isCreative()Z"))
	protected boolean forceVisible(TooltipFlag instance) {
		int code = InputConstants.getKey(NBTtooltipsMod.KEYBIND.saveString()).getValue();
		shouldShow = InputConstants.isKeyDown(client.getWindow(), code);
		return shouldShow || instance.isCreative();
	}

	@Inject(method = "getTooltipLines", at = @At("RETURN"))
	protected void injectEditTooltipmethod(Item.TooltipContext context, Player player, TooltipFlag type, CallbackInfoReturnable<List<Component>> info) {

		// If the advanced tooltips are on and the shift key is pressed the method is run.
		if (shouldShow && !isEmpty()) {
			ItemStack itemStack = (ItemStack) (Object) this;

			/*
				Before calling the main method from the `tooltip changer` class.
				We check if the item even has custom NBT.
			 */
			if (!itemStack.getComponentsPatch().isEmpty()) {
				var list = info.getReturnValue();
                if (!type.isAdvanced()) {
                    list.add(Component.literal(BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString()).withStyle(ChatFormatting.DARK_GRAY));
                }
				TooltipChanger.Main(itemStack, list);
			}

		}
	}
}