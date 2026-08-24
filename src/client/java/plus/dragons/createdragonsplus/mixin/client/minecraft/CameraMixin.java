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

package plus.dragons.createdragonsplus.mixin.client.minecraft;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import plus.dragons.createdragonsplus.registry.CDPTags;

// Portado desde el commit ed0bcc8 de upstream (migracion a 26.1.2), que este repo se salteo al
// pasar de 1.21.11 directo a 26.2.
//
// Hace que los fluidos con la tag SWIMMABLE_FLUIDS produzcan niebla de camara como el agua cuando
// la cabeza esta sumergida. Sin esto se nada en el fluido (ver EntityMixin) pero se ve el mundo en
// seco desde adentro.
//
// Verificado contra el jar de 26.2: Camera.getFluidInCamera()FogType existe con la misma firma, y
// la llamada a FluidState.is(TagKey)Z sigue siendo ordinal 0 dentro del metodo (pc=27, igual que en
// 26.1.2). El @WrapOperation aplica sin cambios.
@Mixin(Camera.class)
public abstract class CameraMixin {
    @WrapOperation(method = "getFluidInCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z", ordinal = 0))
    private boolean createDragonsPlus$recognizeSwimmableFluid(
            FluidState state, TagKey<Fluid> tag, Operation<Boolean> original) {
        return original.call(state, tag) || state.is(CDPTags.SWIMMABLE_FLUIDS);
    }
}
