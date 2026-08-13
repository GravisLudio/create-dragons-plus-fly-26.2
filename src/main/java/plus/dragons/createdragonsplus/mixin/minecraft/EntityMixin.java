/*
 * Copyright (C) 2025  DragonsPlus
 * SPDX-License-Identifier: LGPL-3.0-or-later
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package plus.dragons.createdragonsplus.mixin.minecraft;

import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import plus.dragons.createdragonsplus.registry.CDPTags;

// DESACTIVADO EN 26.2 — sacado de create_dragons_plus.mixins.json, el codigo se conserva.
//
// Este mixin hacia que los fluidos con la tag SWIMMABLE_FLUIDS se comportaran como agua para nadar:
// llamaba updateFluidHeightAndDoFluidPushing(tag, escala) y despues fusionaba la altura obtenida
// dentro de la entrada de WATER del mapa fluidHeight.
//
// En 26.2 nada de eso existe. La interaccion con fluidos se mudo a net.minecraft.world.entity.
// EntityFluidInteraction, que recibe en su constructor el CONJUNTO de tags que rastrea y guarda las
// alturas en Trackers privados; Entity ya no tiene el campo fluidHeight ni el metodo shadoweado.
// Expone applyCurrentTo(tag, entity, escala), getFluidHeight(tag), isInFluid(tag), isEyeInFluid(tag).
//
// Para reactivarlo hay que resolver dos cosas: (1) que CDPTags.SWIMMABLE_FLUIDS quede dentro del
// conjunto rastreado, que hoy se fija al construir EntityFluidInteraction, y (2) reemplazar la
// fusion de alturas por interceptar getFluidHeight/isInFluid para la tag WATER y devolver el maximo
// entre agua y la tag propia. Create Fly no sirve de plantilla acá: su EntityFluidInteractionMixin
// solo detecta si la entidad esta dentro de un fluido del mod, para niebla, no para nadar.
//
// CONSECUENCIA MIENTRAS ESTE DESACTIVADO: no se puede nadar en los fluidos de Dragons Plus; se
// comportan como cualquier fluido no-agua. No hay error ni aviso en consola.
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Shadow
    protected boolean wasTouchingWater;

    @Shadow
    protected Object2DoubleMap<TagKey<Fluid>> fluidHeight;

    @Shadow
    public abstract boolean updateFluidHeightAndDoFluidPushing(TagKey<Fluid> tag, double motionScale);

    @Inject(method = "updateInWaterStateAndDoFluidPushing", at = @At("RETURN"), cancellable = true)
    private void createDragonsPlus$updateSwimmableFluid(CallbackInfoReturnable<Boolean> callback) {
        if (!updateFluidHeightAndDoFluidPushing(CDPTags.SWIMMABLE_FLUIDS, 0.014)) {
            return;
        }
        fluidHeight.put(
                FluidTags.WATER,
                Math.max(
                        fluidHeight.getDouble(FluidTags.WATER),
                        fluidHeight.getDouble(CDPTags.SWIMMABLE_FLUIDS)));
        wasTouchingWater = true;
        callback.setReturnValue(true);
    }
}
