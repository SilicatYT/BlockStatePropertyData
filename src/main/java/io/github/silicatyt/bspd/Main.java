package io.github.silicatyt.bspd;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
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
        // TODO: Write block_value_classes.json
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

        allProperties.forEach((prop, propValueClass) -> {
            JsonArray valueClassesOfProperty = new JsonArray();

            propValueClass.forEach(key -> {
                JsonArray valuesOfValueClass = new JsonArray();
                allValueClasses.get(key).values().forEach(valuesOfValueClass::add);
                valueClassesOfProperty.add(valuesOfValueClass);
            });

            obj.add(prop, valueClassesOfProperty);
        });

        writeJsonFile(dest, obj);
    }


    private static void writeJsonFile(Path path, Object contents) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(
                path,
                GSON.toJson(contents)
        );
    }

}
