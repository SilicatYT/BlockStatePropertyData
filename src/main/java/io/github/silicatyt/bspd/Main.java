package io.github.silicatyt.bspd;

import com.google.gson.*;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/*
Block state properties can have multiple value sets (value classes). For example, rails and stairs have completely different available values, despite using the same property name.
Some value classes may share the same values, but they have a different meaning, e.g., "none" for east exists in two separate value classes and therefore represents a different state.

Blocks that use the same value class have the property represent the same thing, but some blocks only know a subset of the values (e.g., carrots have a max "age" of 7, despite the value class going up to 25).
In-game predicate checks (as of 26.4.1) can't take out-of-range values into account (e.g., checking if a carrot's "age" is less than 8 always returns "false", because the value is not found).
 */

public class Main {
    private static final Path OUTPUT_FOLDER = Path.of("out");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();


    public static void main(String[] args) throws IOException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap(); // Register the game's content

        // Collect data
        SortedMap<String, LinkedHashSet<ValueClassKey>> properties = new TreeMap<>(); // The LinkedHashSet keeps insertion order, making it easier to get the indices later. All information is already present in 'valueClasses', but this variable makes it more readable and easier to iterate over.
        Map<ValueClassKey, SortedMap<Comparable<?>, String>> valueClasses = new HashMap<>(); // The keys of the SortedMap are the real in-game values, so they're sorted correctly.

        collectProperties(properties, valueClasses);

        // Write output files
        writeBlockStateProperties(OUTPUT_FOLDER.resolve("block_state_properties.json"), properties, valueClasses);
        writeBlockValueClasses(OUTPUT_FOLDER.resolve("block_value_classes.json"), properties, valueClasses);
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


    private static void writeBlockStateProperties(
            Path dest,
            SortedMap<String, LinkedHashSet<ValueClassKey>> allProperties,
            Map<ValueClassKey, SortedMap<Comparable<?>, String>> allValueClasses
    ) throws IOException {
        JsonObject obj = new JsonObject();

        allProperties.forEach((prop, propValueClasses) -> {
            JsonArray valueClassesOfProperty = new JsonArray();

            propValueClasses.forEach(key -> {
                JsonArray valuesOfValueClass = new JsonArray();
                allValueClasses.get(key).values().forEach(valuesOfValueClass::add);
                valueClassesOfProperty.add(valuesOfValueClass);
            });

            obj.add(prop, valueClassesOfProperty);
        });

        writeJsonFile(dest, obj);
    }


    private static void writeBlockValueClasses(
            Path dest,
            SortedMap<String, LinkedHashSet<ValueClassKey>> allProperties,
            Map<ValueClassKey, SortedMap<Comparable<?>, String>> allValueClasses
    ) throws IOException {
        JsonObject obj = new JsonObject();

        Map<ValueClassKey, Integer> valueClassIndices = collectValueClassIndices(allProperties);

        for (Block block : sortedBlocks()) {
            JsonObject blockObj = new JsonObject();
            obj.add(BuiltInRegistries.BLOCK.getKey(block).toString(), blockObj);

            for (Property<?> property : block.getStateDefinition().getProperties().stream().sorted(Comparator.comparing(Property::getName)).toList()) {
                JsonObject propertyObj = new JsonObject();
                blockObj.add(property.getName(), propertyObj);
                ValueClassKey key = new ValueClassKey(property.getName(), property.getValueClass());

                propertyObj.addProperty("value_class_index", valueClassIndices.get(key));

                JsonArray valueIndices = new JsonArray();
                SortedMap<Comparable<?>, String> valuesOfClass = allValueClasses.get(key);
                property.getPossibleValues().stream()
                        .sorted()
                        .forEach(
                                value -> valueIndices.add(valuesOfClass.headMap(value).size()) // headMap().size() is the value's index for the value class (number of elements before the current)
                        );
                propertyObj.add("value_indices", valueIndices);
            }
        }

        writeJsonFile(dest, obj);
    }


    private static List<Block> sortedBlocks() {
        return BuiltInRegistries.BLOCK.stream().sorted(Comparator.comparing(b -> BuiltInRegistries.BLOCK.getKey(b).toString())).toList();
    }


    private static Map<ValueClassKey, Integer> collectValueClassIndices(
            SortedMap<String, LinkedHashSet<ValueClassKey>> properties
    ) {
        Map<ValueClassKey, Integer> indices = new HashMap<>();
        for (var entry : properties.entrySet()) {
            int count = 0;
            for (ValueClassKey key : entry.getValue()) {
                indices.put(key, count++);
            }
        }
        return indices;
    }


    private static void writeJsonFile(Path path, JsonElement json) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(
                path,
                GSON.toJson(json)
        );
    }

}
