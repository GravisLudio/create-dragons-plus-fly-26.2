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

package plus.dragons.createdragonsplus.common.advancements.criterion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.Set;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.triggers.CriterionTrigger;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.PlayerAdvancements.TriggerInstanceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.ValidationContextSource;

/** A small trigger that can be awarded directly by library consumers. */
public class BuiltinTrigger implements CriterionTrigger<BuiltinTrigger>, CriterionTriggerInstance {
    private final Codec<BuiltinTrigger> codec = MapCodec.unitCodec(this);

    // En 26.2 CriterionTrigger ya no lleva sus propios listeners: addPlayerListener,
    // removePlayerListener y removePlayerListeners salieron de la interfaz. Ahora los mantiene
    // PlayerAdvancements y se consultan con getTriggerMapForType. La copia del keySet conserva
    // la defensa del codigo original: otorgar un criterio puede mutar el mapa mientras se itera.
    public void trigger(ServerPlayer player) {
        PlayerAdvancements advancements = player.getAdvancements();
        Map<TriggerInstanceKey, BuiltinTrigger> listeners = advancements.getTriggerMapForType(this);
        if (listeners != null) {
            for (TriggerInstanceKey key : Set.copyOf(listeners.keySet())) {
                advancements.award(key.advancement(), key.criterion());
            }
        }
    }

    @Override
    public Codec<BuiltinTrigger> codec() {
        return codec;
    }

    @Override
    public void validate(ValidationContextSource validator) {}
}
