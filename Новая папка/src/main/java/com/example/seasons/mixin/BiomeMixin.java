package com.example.seasons.mixin;

import com.example.seasons.SeasonState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Biome.class)
public abstract class BiomeMixin {
    @Inject(method = "warmEnoughToRain", at = @At("HEAD"), cancellable = true)
    private void seasons$winter(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        Biome self = (Biome) (Object) this;
        // Зимой в умеренных биомах идёт снег; пустыни и саванны не меняются.
        if (SeasonState.winter && self.hasPrecipitation() && self.getBaseTemperature() <= 1.0f) {
            cir.setReturnValue(false);
        }
    }
}
