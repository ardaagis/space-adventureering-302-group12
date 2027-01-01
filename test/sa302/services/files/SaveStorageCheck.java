package sa302.services.files;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Checks the JsonCodec adapter and the save repository. Run with
 * java -cp "out;lib/*" sa302.services.files.SaveStorageCheck (":" instead of ";" on macOS/Linux).
 */
public final class SaveStorageCheck {
    /** Stand-in for the game state until the team fixes its contents. */
    public record SampleState(String map, int hp, int elapsedMillis, List<String> inventory,
                              List<int[]> enemies) {}

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        System.out.println("PASS  " + description);
    }

    private static Clock at(String time) {
        return Clock.fixed(LocalDateTime.parse(time).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    }

    private static boolean fails(ThrowingRunnable action) {
        try {
            action.run();
            return false;
        } catch (StorageException e) {
            return true;
        } catch (Exception e) {
            throw new AssertionError("Unexpected error type", e);
        }
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("sa302-saves-");
        try {
            run(dir);
            System.out.println("ALL SAVE STORAGE CHECKS PASSED");
        } finally {
            try (Stream<Path> files = Files.walk(dir)) {
                files.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
        }
    }

    private static void checkAdapter(JsonCodec codec) {
        SampleState state = new SampleState("Lab", 80, 5000, List.of("Key"), List.of(new int[] {1, 2, 3}));
        SampleState back = codec.fromJson(codec.toJson(state), SampleState.class);
        check(back.map().equals("Lab") && back.hp() == 80 && back.inventory().equals(List.of("Key"))
                && back.enemies().get(0)[1] == 2, "Adapter: an object survives toJson and fromJson");
        boolean translated;
        try {
            codec.fromJson("{ not json", SampleState.class);
            translated = false;
        } catch (JsonException e) {
            translated = true;
        }
        check(translated, "Adapter: a Gson error arrives as our own JsonException");
    }

    private static void run(Path dir) throws Exception {
        JsonCodec codec = new GsonJsonCodec();
        checkAdapter(codec);
        Path folder = dir.resolve("saves");
        SampleState first = new SampleState("Random level", 97, 42_500,
                List.of("Rusty Knife", "Space Armor"), List.of(new int[] {3, 4, 25}));
        SaveGameRepository<SampleState> morning =
                new SaveGameRepository<>(folder, codec, SampleState.class, at("2027-01-01T09:30:05"));
        SaveGameRepository<SampleState> evening =
                new SaveGameRepository<>(folder, codec, SampleState.class, at("2027-01-01T21:15:40"));

        check(morning.listSaves().isEmpty(), "No saves before the folder exists");

        morning.save("Before boss", first);
        SampleState loaded = morning.load("Before boss");
        check(loaded.map().equals("Random level") && loaded.hp() == 97
                && loaded.elapsedMillis() == 42_500 && loaded.inventory().equals(first.inventory())
                && loaded.enemies().get(0)[2] == 25, "Saved state loads back unchanged");

        evening.save("Second try", new SampleState("Lab", 50, 1000, List.of(), List.of()));
        try (Stream<Path> files = Files.list(folder)) {
            check(files.count() == 2, "Each save is its own file");
        }
        List<SaveInfo> list = morning.listSaves();
        check(list.size() == 2 && list.get(0).name().equals("Second try")
                && list.get(0).savedAt().equals(LocalDateTime.parse("2027-01-01T21:15:40"))
                && list.get(1).name().equals("Before boss"),
                "The list shows names with date and time, newest first");

        check(morning.exists("Before boss") && morning.exists("BEFORE BOSS") && !morning.exists("Other"),
                "exists() ignores letter case");
        evening.save("before BOSS", new SampleState("Random level", 10, 90_000, List.of(), List.of()));
        list = morning.listSaves();
        check(list.size() == 2 && morning.load("Before boss").hp() == 10
                && list.get(0).name().equals("before BOSS"),
                "Saving under an existing name replaces that save");

        for (String bad : new String[] {"", " lead", "trail ", "a/b", "..\\up", "x.json", "CON", "com1",
                "this name is far too long to be used", null}) {
            check(!SaveGameRepository.isValidName(bad) && fails(() -> morning.save(bad, first)),
                    "Rejects name " + (bad == null ? "null" : "\"" + bad + "\""));
        }
        check(SaveGameRepository.isValidName("Kaydet_2 \u011f\u00fc\u015f\u0131\u00f6\u00e7"), "Accepts Turkish letters, digits and _");

        check(fails(() -> morning.load("Missing")), "Loading a missing save reports an error");
        check(fails(() -> morning.save("Empty", null)) && !morning.exists("Empty"),
                "Saving without a game state is refused and writes nothing");

        Files.writeString(folder.resolve("broken.json"), "{ not json");
        Files.writeString(folder.resolve("notes.json"), "{\"hello\": 1}");
        check(morning.listSaves().size() == 2, "Damaged or foreign files are not listed");
        check(fails(() -> morning.load("broken")), "Loading a damaged save reports an error");

        // A directory in place of the target file makes the final move fail.
        Files.createDirectories(folder.resolve("blocked.json").resolve("inside"));
        check(fails(() -> morning.save("blocked", first)), "A failed write reports an error");
        check(morning.load("Second try").map().equals("Lab"), "Other saves survive a failed write");
        try (Stream<Path> files = Files.list(folder)) {
            check(files.noneMatch(p -> p.getFileName().toString().endsWith(".tmp")),
                    "No temporary file is left behind");
        }

        Instant now = Instant.now();
        SaveGameRepository<SampleState> real = new SaveGameRepository<>(folder, codec, SampleState.class);
        real.save("Now", first);
        SaveInfo entry = real.listSaves().stream().filter(s -> s.name().equals("Now"))
                .findFirst().orElseThrow();
        LocalDateTime saved = entry.savedAt();
        check(Math.abs(saved.atZone(java.time.ZoneId.systemDefault()).toInstant().getEpochSecond()
                - now.getEpochSecond()) <= 2, "The real clock stamps the current local time");
        String text = Files.readString(folder.resolve("now.json"));
        check(text.contains("\"name\": \"Now\"") && text.contains("\"state\": {"),
                "The file is readable JSON with name, date and state");
    }
}
