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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.cache.CacheBuilder;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.junit.jupiter.api.Test;

class RecipeConverterTest {
    private static RecipeHolder<Recipe<?>> holder(String path) {
        Recipe<?> recipe = (Recipe<?>) Proxy.newProxyInstance(
                RecipeConverterTest.class.getClassLoader(), new Class<?>[] { Recipe.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> "recipe " + path;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        return new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("test", path)), recipe);
    }

    @Test
    void cachedConversionRunsOncePerRecipeUntilInvalidated() {
        var calls = new AtomicInteger();
        RecipeConverter<Recipe<?>, Recipe<?>> converter = RecipeConverter.cached(CacheBuilder.newBuilder(), source -> {
            calls.incrementAndGet();
            return new RecipeHolder<>(source.id(), source.value());
        });
        var first = holder("first");
        var second = holder("second");

        var converted = converter.apply(first);
        assertSame(converted, converter.apply(first));
        converter.apply(second);
        assertEquals(2, calls.get());

        RecipeConverter.invalidateAll();
        assertNotNull(converter.apply(first));
        assertEquals(3, calls.get());
    }

    @Test
    void everyCachedConverterIsRegisteredForInvalidation() {
        RecipeConverter<Recipe<?>, Recipe<?>> converter = RecipeConverter.cached(
                CacheBuilder.newBuilder(), source -> new RecipeHolder<>(source.id(), source.value()));
        assertTrue(RecipeConverter.CACHE_INVALIDATORS.containsKey(converter));
    }
}
