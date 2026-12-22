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

        Map<ValueClassKey, Integer> valueClassIndices = new HashMap<>();
        collectValueClassIndices(allProperties, valueClassIndices);

        for (Block block : BuiltInRegistries.BLOCK.stream().sorted(Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString())).toList()) {
            JsonObject blockObj = new JsonObject();
            obj.add(BuiltInRegistries.BLOCK.getKey(block).toString(), blockObj);

            for (Property<?> property : block.getStateDefinition().getProperties().stream().sorted(Comparator.comparing(Property::getName)).toList()) {
                JsonObject propertyObj = new JsonObject();
                blockObj.add(property.getName(), propertyObj);
                ValueClassKey key = new ValueClassKey(property.getName(), property.getValueClass());

                propertyObj.addProperty("value_class_index", valueClassIndices.get(key));

                JsonArray valueIndices = new JsonArray();
                property.getPossibleValues().forEach(value -> valueIndices.add(allValueClasses.get(key).headMap(value).size())); // headMap().size() is the value's index for the value class (number of elements before the current)
                propertyObj.add("value_indices", valueIndices);
            }
        }

        writeJsonFile(dest, obj);
    }


    private static void collectValueClassIndices(
            SortedMap<String, LinkedHashSet<ValueClassKey>> properties,
            Map<ValueClassKey, Integer> dest
    ) {
        for (var entry : properties.entrySet()) {
            int count = 0;
            for (ValueClassKey key : entry.getValue()) {
                dest.put(key, count++);
            }
        }
    }


    private static void writeJsonFile(Path path, JsonElement json) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(
                path,
                GSON.toJson(json)
        );
    }

}
