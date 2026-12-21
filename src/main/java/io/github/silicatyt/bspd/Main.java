package io.github.silicatyt.bspd;

public class Main {
    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: ./gradlew run --args=\"<minecraft-version>\" (i.e., 26.4.1-rc-2)");
            System.exit(1);
        }

        String version = args[0];
        System.out.println("Looking up Minecraft " + version);
    }
}