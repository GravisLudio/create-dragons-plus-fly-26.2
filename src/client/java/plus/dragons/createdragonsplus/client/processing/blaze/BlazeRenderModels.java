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

package plus.dragons.createdragonsplus.client.processing.blaze;

import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.content.processing.burner.BlazeBurnerRenderer.BlazeBurnerRenderData;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import plus.dragons.createdragonsplus.api.registry.CDPRegistryEntry;

/** Client registry for addon-owned Blaze head models. */
public final class BlazeRenderModels {
    private static final Map<Block, BlazeRenderModelProvider> PROVIDERS = new IdentityHashMap<>();

    private BlazeRenderModels() {}

    public static synchronized void register(Block block, BlazeRenderModelProvider provider) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(provider, "provider");
        if (PROVIDERS.putIfAbsent(block, provider) != null) {
            throw new IllegalArgumentException("A Blaze render model provider is already registered for " + block);
        }
    }

    public static void register(
            CDPRegistryEntry<? extends Block> block, BlazeRenderModelProvider provider) {
        register(block.get(), provider);
    }

    public static synchronized @Nullable PartialModel goggles(BlazeRenderContext context) {
        BlazeRenderModelProvider provider = PROVIDERS.get(context.state().getBlock());
        return provider == null ? null : provider.goggles(context);
    }

    public static synchronized @Nullable PartialModel hat(BlazeRenderContext context) {
        BlazeRenderModelProvider provider = PROVIDERS.get(context.state().getBlock());
        return provider == null ? null : provider.hat(context);
    }

    /**
     * En 26.2 los offsets no se pasan por campos: los aplica {@code BlazeBurnerRenderData.submit()}.
     * Para goggles hace {@code translate(0, headY, 0)} y despues {@code translate(0, 0.5f, 0)}, o sea
     * el mismo {@code headY + 0.5} que antes se escribia en {@code gogglesHeadY}. Para el sombrero, la
     * rama sin escala hace {@code headY + 0.75}, identico al viejo {@code hat.offset}. Por eso aca se
     * dejan de pasar en vez de recalcularlos: duplicarlos desplazaria el modelo al doble.
     *
     * <p>El {@code horizontalAngle} viene por parametro porque el campo homonimo del data object paso
     * de {@code float} a {@code Quaternionf} y ya no sirve para hacer aritmetica. Los dos llamadores
     * lo tienen en scope.
     */
    public static void apply(BlazeBurnerRenderData data, BlazeRenderContext context, float horizontalAngle) {
        PartialModel goggles = goggles(context);
        if (goggles != null) {
            data.goggles = CachedBuffers.partial(goggles, context.state())
                    .light(LightCoordsUtil.FULL_BRIGHT)
                    .extractRenderState();
        }

        PartialModel hat = hat(context);
        if (hat != null) {
            // HatRenderState se elimino: data.hat es directamente el render state, y el layer que
            // antes se fijaba a mano (cutoutMovingBlock) ahora lo elige el propio render state, igual
            // que para el sombrero de Create.
            data.hat = CachedBuffers.partial(hat, context.state())
                    .light(LightCoordsUtil.FULL_BRIGHT)
                    .extractRenderState();
            // false = la rama de submit() que aplica headY + 0.75, que es el offset original de DP.
            data.hatScale = false;
            data.hatAngle = new Quaternionf().setAngleAxis(horizontalAngle + Mth.PI, 0, 1, 0);
        }
    }
}
