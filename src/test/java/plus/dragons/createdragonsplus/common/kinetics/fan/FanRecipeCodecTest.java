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

package plus.dragons.createdragonsplus.common.kinetics.fan;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.serialization.JsonOps;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import plus.dragons.createdragonsplus.common.kinetics.fan.coloring.ColoringRecipe;
import plus.dragons.createdragonsplus.common.kinetics.fan.freezing.FreezingRecipe;

/**
 * DESACTIVADO EN 26.2. Los dos tests construyen ItemStacks ({@code Items.PACKED_ICE.getDefaultInstance()})
 * y en 26.2 eso falla con {@code NullPointerException: Components not bound yet}: {@code Bootstrap.bootStrap()}
 * ya no deja ligados los componentes de item.
 *
 * <p>Ligarlos a mano no alcanza. {@code BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(access)}
 * seguido de {@code PendingComponents.apply()} es lo que hace el juego en
 * {@code ReloadableServerResources.updateComponentsAndStaticRegistryTags()}, pero exige que las tags
 * ya esten cargadas: {@code Item.Properties.fireResistant()} busca {@code damage_type/is_fire} y si no
 * esta revienta con "Missing tag". Y todos los helpers de {@link net.minecraft.tags.TagLoader} piden un
 * {@code ResourceManager}, o sea cargar datapacks de verdad — demasiado para un test unitario.
 *
 * <p>Para reactivarlos hace falta un harness que cargue datapacks (game test de Fabric, por ejemplo),
 * o reescribir los tests para no construir ItemStacks. Lo que verifican — el contrato JSON de los
 * codecs de receta — sigue sin cubrir mientras tanto.
 */
@Disabled("26.2: requiere componentes de item ligados, que necesitan tags cargadas desde datapacks")
class FanRecipeCodecTest {
    private static RegistryOps<com.google.gson.JsonElement> registryOps;

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registryOps = RegistryOps.create(
                JsonOps.INSTANCE, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
    }

    @Test
    void simpleFanRecipeCodecRoundTrips() {
        var expected = new FreezingRecipe(
                List.of(new ProcessingOutput(Items.PACKED_ICE.getDefaultInstance())),
                List.of(Ingredient.of(Items.ICE)));
        var codec = FreezingRecipe.serializer().codec().codec();
        var json = codec
                .encodeStart(registryOps, expected)
                .getOrThrow();
        var decoded = codec.parse(registryOps, json).getOrThrow();

        assertEquals(expected.results(), decoded.results());
        assertEquals(expected.ingredient(), decoded.ingredient());
    }

    @Test
    void coloringCodecPreservesJsonContract() {
        var expected = new ColoringRecipe(
                List.of(new ProcessingOutput(Items.WOOL.lime().getDefaultInstance())),
                List.of(Ingredient.of(Items.WOOL.white())),
                Identifier.withDefaultNamespace("lime"),
                ColoringRecipe.DEFAULT_DYE_FLUID_AMOUNT);
        var json = ColoringRecipe.Serializer.CODEC
                .codec()
                .encodeStart(registryOps, expected)
                .getOrThrow();
        var decoded = ColoringRecipe.Serializer.CODEC
                .codec()
                .parse(registryOps, json)
                .getOrThrow();

        assertEquals(expected, decoded);
    }
}
