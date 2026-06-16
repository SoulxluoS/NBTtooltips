package net.mision_thi.nbttooltips.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.mision_thi.nbttooltips.tooltips.TooltipChanger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Holder.Reference.class)
public class MixinRegistryEntryReference {

    @Inject(method = "canSerializeIn", at = @At("RETURN"), cancellable = true)
    public void overrideOwnerEquals(HolderOwner<?> owner, CallbackInfoReturnable<Boolean> cir) {
        if (owner == TooltipChanger.ALL_EQUALITY_OWNER) {
            cir.setReturnValue(true);
        }
    }

}
