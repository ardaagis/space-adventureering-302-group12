package sa302.services.files;

import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Keeps the named saves of Feature A (Save/Load game): one file per save, listed with the date
 * and time it was saved. It is a client of the {@link JsonCodec} adapter and never uses a JSON
 * library directly.
 *
 * <p>Each save is a file {@code <name in lower case>.json} in the save directory:
 * <pre>{ "name": "Before the boss", "savedAt": "2027-01-01T21:05:10", "state": { ... } }</pre>
 *
 * @param <T> the type that holds the complete game state
 */
public final class SaveGameRepository<T> {
    /** Directory used by the game, relative to where it is started. */
    public static final Path DEFAULT_DIRECTORY = Path.of("saves");
    /** Longest save name the Player may enter. */
    public static final int MAX_NAME_LENGTH = 30;
    private static final String EXTENSION = ".json";
    private static final Pattern ALLOWED = Pattern.compile("[\\p{L}\\p{N} _-]+");
    private static final Pattern RESERVED = Pattern.compile("(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])");

    private final Path directory;
    private final JsonCodec codec;
    private final Type fileType;
    private final Clock clock;

    public SaveGameRepository(Path directory, JsonCodec codec, Class<T> stateType) {
        this(directory, codec, stateType, Clock.systemDefaultZone());
    }

    /** The clock decides the saved date and time; checks pass a fixed clock. */
    public SaveGameRepository(Path directory, JsonCodec codec, Class<T> stateType, Clock clock) {
        this.directory = directory;
        this.codec = codec;
        this.fileType = new SaveFileType(stateType);
        this.clock = clock;
    }

    /** What is written to each file. savedAt is text so any JSON library can read it. */
    private record SaveFile<S>(String name, String savedAt, S state) {}

    /** The first two fields only, enough for the Load list. */
    private record SaveHeader(String name, String savedAt) {}

    /**
     * A valid name has 1 to 30 letters, digits, spaces, hyphens or underscores, does not start
     * or end with a space and is not a name Windows reserves for devices (CON, NUL, COM1...).
     */
    public static boolean isValidName(String name) {
        return name != null && name.length() <= MAX_NAME_LENGTH && name.equals(name.strip())
                && ALLOWED.matcher(name).matches()
                && !RESERVED.matcher(name.toUpperCase(Locale.ROOT)).matches();
    }

    /** All readable saves, newest first. Files that cannot be read are left out. */
    public List<SaveInfo> listSaves() throws StorageException {
        List<SaveInfo> saves = new ArrayList<>();
        if (!Files.isDirectory(directory)) {
            return saves;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory, "*" + EXTENSION)) {
            for (Path file : files) {
                try {
                    SaveHeader header = codec.fromJson(read(file), SaveHeader.class);
                    if (header != null && header.name() != null && header.savedAt() != null) {
                        saves.add(new SaveInfo(header.name(), LocalDateTime.parse(header.savedAt())));
                    }
                } catch (IOException | RuntimeException e) {
                    // A damaged or foreign file is not offered in the Load list.
                }
            }
        } catch (IOException e) {
            throw new StorageException("Could not read the saved games", e);
        }
        saves.sort(Comparator.comparing(SaveInfo::savedAt).reversed()
                .thenComparing(SaveInfo::name, String.CASE_INSENSITIVE_ORDER));
        return saves;
    }

    /** True if a save with this name exists; names differing only in letter case are the same. */
    public boolean exists(String name) {
        return isValidName(name) && Files.isRegularFile(fileFor(name));
    }

    /**
     * Writes the state under the given name, replacing a save with the same name. The user
     * interface asks the Player before overwriting (use case extension 4b). If writing fails,
     * an earlier save with the same name is kept unchanged (extension 6a).
     */
    public void save(String name, T state) throws StorageException {
        requireValidName(name);
        if (state == null) {
            throw new StorageException("There is no game state to save");
        }
        String savedAt = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS).toString();
        Path temporary = null;
        try {
            String text = codec.toJson(new SaveFile<>(name, savedAt, state));
            Files.createDirectories(directory);
            // Write a new file first and then move it over the old one, so a failed write
            // never leaves a half-written save behind.
            temporary = Files.createTempFile(directory, "saving-", ".tmp");
            Files.writeString(temporary, text, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, fileFor(name), StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, fileFor(name), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException e) {
            throw new StorageException("Could not save the game \"" + name + "\"", e);
        } finally {
            deleteQuietly(temporary);
        }
    }

    /** Reads the state saved under the given name. */
    public T load(String name) throws StorageException {
        requireValidName(name);
        Path file = fileFor(name);
        if (!Files.isRegularFile(file)) {
            throw new StorageException("There is no saved game called \"" + name + "\"");
        }
        try {
            SaveFile<T> content = codec.fromJson(read(file), fileType);
            if (content == null || content.state() == null) {
                throw new StorageException("The saved game \"" + name + "\" is damaged");
            }
            return content.state();
        } catch (IOException | RuntimeException e) {
            throw new StorageException("The saved game \"" + name + "\" is damaged", e);
        }
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static void requireValidName(String name) throws StorageException {
        if (!isValidName(name)) {
            throw new StorageException("Use 1 to " + MAX_NAME_LENGTH
                    + " letters, digits, spaces, - or _ for the save name");
        }
    }

    // Lower case so "Level1" and "level1" are the same save on every operating system.
    private Path fileFor(String name) {
        return directory.resolve(name.toLowerCase(Locale.ROOT) + EXTENSION);
    }

    private static void deleteQuietly(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // A leftover .tmp file is not listed as a save.
        }
    }

    /** The type SaveFile<T>, so the codec knows which class the "state" field holds. */
    private record SaveFileType(Type stateType) implements ParameterizedType {
        @Override
        public Type[] getActualTypeArguments() { return new Type[] {stateType}; }

        @Override
        public Type getRawType() { return SaveFile.class; }

        @Override
        public Type getOwnerType() { return SaveGameRepository.class; }
    }
}
