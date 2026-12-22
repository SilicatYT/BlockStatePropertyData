package io.github.silicatyt.bspd;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.*;

public class Main {
    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap(); // Register the game's content

        SortedMap<String, LinkedHashSet<ValueClassKey>> properties = new TreeMap<>(); // The LinkedHashSet keeps insertion order, making it easier to get the indices later. All information is already present in 'valueClasses', but this variable makes it more readable and easier to iterate over.
        Map<ValueClassKey, SortedMap<Comparable<?>, String>> valueClasses = new HashMap<>(); // The keys of the SortedMap are the real in-game values, so they're sorted correctly.

        collectProperties(properties, valueClasses);
        // TODO: Write output files
    }


    private static void collectProperties(
            SortedMap<String, LinkedHashSet<ValueClassKey>> properties,
            Map<ValueClassKey, SortedMap<Comparable<?>, String>> valueClasses
    ) {
        for (Block block : BuiltInRegistries.BLOCK) {
            for (Property<?> property : block.getStateDefinition().getProperties()) {
                ValueClassKey key = new ValueClassKey(property.getName(), property.getValueClass());

                properties
                        .computeIfAbsent(property.getName(), _ -> new LinkedHashSet<>())
                        .add(key);

                SortedMap<Comparable<?>, String> values = valueClasses.computeIfAbsent(key, _ -> new TreeMap<>());
                addValues(property, values);
            }
        }
    }


    private static <T extends Comparable<T>> void addValues(Property<T> property, SortedMap<Comparable<?>, String> dest) { // This helper is necessary for wildcard capturing, so the '?' in getPossibleValues() and getName() refers to the same type
        property.getPossibleValues().forEach(value -> dest.put(value, property.getName(value)));
    }

}
