# BlockStatePropertyData
A small Java program to extract Block State Properties from Minecraft: Java Edition. \
It reads the data from the official server jar (https://piston-meta.mojang.com/mc/game/version_manifest_v2.json).

**Supported versions**: 26.1+

## How to use
Open the terminal in the project folder and run:
```
./gradlew run -P mc-version="<version>"
```
Replace `<version>` with the version whose data you want to get (e.g., `26.3-snapshot-10` or `26.4.1`).

## Output
Two files are created in the `out/` folder:

<details>
  <summary>block_state_properties.json</summary>
  It contains every property with its possible values.

```json
{
  "attachment": [
    [
      "floor",
      "ceiling",
      "single_wall",
      "double_wall"
    ]
  ]
}
```

  If multiple lists of values (= value classes) are present for any given property, that means multiple blocks use the same property name with entirely disjointed values. For example:

```json
{
  "shape": [
    [
      "north_south",
      "east_west",
      "ascending_east",
      "ascending_west",
      "ascending_north",
      "ascending_south",
      "south_east",
      "south_west",
      "north_west",
      "north_east"
    ],
    [
      "straight",
      "inner_left",
      "inner_right",
      "outer_left",
      "outer_right"
    ]
  ]
}
```

  Here, the 1st list of values is used for rails, whereas stairs use the 2nd.

  The values within a value class are sorted by their ingame order. For example, running a predicate check with `min: "straight"` will succeed for all values below it in the same value class.
</details>

<details>
  <summary>block_value_classes.json</summary>
  It contains every block with its block state properties. The property lists the value class index as well as all possible values' indices of that class (from `block_state_properties.json`) for that block.

```json
{
  "minecraft:acacia_button": {
    "face": {
      "value_class_index": 0,
      "value_indices": [
        0,
        1,
        2
      ]
    },
    "facing": {
      "value_class_index": 0,
      "value_indices": [
        2,
        3,
        4,
        5
      ]
    },
    "powered": {
      "value_class_index": 0,
      "value_indices": [
        0,
        1
      ]
    }
  }
}
```
</details>
