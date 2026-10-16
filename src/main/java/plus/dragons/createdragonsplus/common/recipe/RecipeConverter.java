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

package plus.dragons.createdragonsplus.common.recipe;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.resource.v1.DataResourceLoader;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import plus.dragons.createdragonsplus.CreateDragonsPlus;

/**
 * Converts one recipe into another and remembers the result until the next data-pack reload.
 * <p>
 * Restored from the NeoForge release of Create: Dragons Plus. The NeoForge build subscribed to
 * {@code AddReloadListenerEvent} from a static event-bus subscriber; on Fabric the listener is
 * installed once by {@link #register()}, which Dragons Plus calls during its own initialization.
 * Add-ons only call {@link #cached}.
 */
public interface RecipeConverter<K extends Recipe<?>, V extends Recipe<?>> extends Function<RecipeHolder<K>, RecipeHolder<V>> {
    /** Cache invalidators of every converter created through {@link #cached}, keyed by identity. */
    Map<RecipeConverter<?, ?>, Runnable> CACHE_INVALIDATORS = Collections.synchronizedMap(new IdentityHashMap<>());

    /** Installs the reload listener that empties every converter cache. Called once by Dragons Plus. */
    static void register() {
        DataResourceLoader.get().registerReloadListener(
                CreateDragonsPlus.id("recipe_converter_caches"),
                provider -> (ResourceManagerReloadListener) resourceManager -> invalidateAll());
    }

    /** Empties every converter cache now. */
    static void invalidateAll() {
        ArrayList<Runnable> invalidators;
        synchronized (CACHE_INVALIDATORS) {
            invalidators = new ArrayList<>(CACHE_INVALIDATORS.values());
        }
        invalidators.forEach(Runnable::run);
    }

    static <K extends Recipe<?>, V extends Recipe<?>> RecipeConverter<K, V> cached(CacheBuilder<Object, Object> cacheBuilder, RecipeConverter<K, V> converter) {
        var cache = cacheBuilder.build(new CacheLoader<RecipeHolder<K>, RecipeHolder<V>>() {
            @Override
            public RecipeHolder<V> load(RecipeHolder<K> key) {
                return converter.apply(key);
            }
        });
        RecipeConverter<K, V> result = cache::getUnchecked;
        CACHE_INVALIDATORS.put(result, cache::invalidateAll);
        return result;
    }
}
