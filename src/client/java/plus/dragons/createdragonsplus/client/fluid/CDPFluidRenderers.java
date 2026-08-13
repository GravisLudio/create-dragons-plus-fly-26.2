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

package plus.dragons.createdragonsplus.client.fluid;

import com.zurrtum.create.client.AllFluidConfigs;
import com.zurrtum.create.client.infrastructure.fluid.FogDistanceSupplier;
import com.zurrtum.create.infrastructure.fluids.FlowableFluid;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import plus.dragons.createdragonsplus.CreateDragonsPlus;
import plus.dragons.createdragonsplus.api.registry.CDPFluidEntry;
import plus.dragons.createdragonsplus.config.CDPClientConfig;
import plus.dragons.createdragonsplus.fluid.dye.DyeVariant;
import plus.dragons.createdragonsplus.fluid.dye.DyeVariantRegistry;
import plus.dragons.createdragonsplus.registry.CDPFluids;

public final class CDPFluidRenderers {
    private static final Identifier DYE_STILL = CreateDragonsPlus.id("fluid/dye_still");
    private static final Identifier DYE_FLOW = CreateDragonsPlus.id("fluid/dye_flow");
    private static final Identifier DRAGON_STILL = CreateDragonsPlus.id("fluid/dragon_breath_still");
    private static final Identifier DRAGON_FLOW = CreateDragonsPlus.id("fluid/dragon_breath_flow");

    private CDPFluidRenderers() {}

    public static void register() {
        for (DyeVariant variant : DyeVariantRegistry.all()) {
            register(
                    CDPFluids.DYES_BY_VARIANT.get(variant.id()),
                    DYE_STILL,
                    DYE_FLOW,
                    variant.color(),
                    () -> 96.0F * CDPClientConfig.get().dyeVisionMultiplier.getF() / 256.0F);
        }
        register(
                CDPFluids.DRAGON_BREATH,
                DRAGON_STILL,
                DRAGON_FLOW,
                0xDE9DC5,
                () -> 96.0F * CDPClientConfig.get().dragonBreathVisionMultiplier.getF() / 256.0F);
    }

    /**
     * En 26.2 desaparecieron {@code SimpleFluidRenderHandler}, {@code FluidRenderHandlerRegistry} y
     * {@code BlockRenderLayerMap} de Fabric, y el {@code FluidConfig} unico de Create Fly se partio en
     * cuatro mapas de {@code AllFluidConfigs}. El reparto queda asi:
     *
     * <ul>
     * <li>los sprites van en un {@code FluidModel.Unbaked} de vanilla, dentro de {@code MODEL}
     * <li>el tinte pasa a {@code TINT} via {@code tint(..)}
     * <li>color y distancia de niebla pasan a {@code FOG_COLOR} y {@code FOG_DISTANCE} via {@code fog(..)}
     * </ul>
     *
     * <p>La translucencia, que antes se pedia con {@code BlockRenderLayerMap.putFluids(TRANSLUCENT, ..)},
     * ahora se declara por material: {@code Material(Identifier, boolean forceTranslucent)}. Por eso
     * los dos materiales se construyen con {@code true}.
     */
    private static void register(
            CDPFluidEntry<? extends FlowableFluid> entry,
            Identifier stillTexture,
            Identifier flowTexture,
            int fogColor,
            FogDistanceSupplier fogDistance) {
        FlowableFluid source = entry.getSource();
        // El cuarto argumento es el BlockTintSource de vanilla, y NO puede ir null aca. Create Fly lo
        // pasa null en su propio model() porque sus texturas de fluido ya vienen coloreadas (la miel
        // es amarilla en el PNG). Las de dye son escala de grises y dependen del tinte: sin
        // BlockTintSource, las 16 variantes se renderizan identicas y blancas.
        // El tercer argumento sigue siendo null: es el material de overlay, que estos fluidos no usan.
        AllFluidConfigs.MODEL.put(
                source,
                new FluidModel.Unbaked(
                        new Material(stillTexture, true),
                        new Material(flowTexture, true),
                        null,
                        state -> 0xFF000000 | fogColor));
        AllFluidConfigs.tint(source, (fluid, components) -> 0xFF000000 | fogColor);
        // fog() y tint() registran la variante still y la flowing por su cuenta.
        AllFluidConfigs.fog(source, fogColor, fogDistance);
    }
}
