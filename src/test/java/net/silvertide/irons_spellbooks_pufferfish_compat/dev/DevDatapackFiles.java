package net.silvertide.irons_spellbooks_pufferfish_compat.dev;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class DevDatapackFiles {
    private static final String NAMESPACE = "compat_dev";
    private static final String JSON_EXTENSION = ".json";
    private static final Path NAMESPACE_DATA = Path.of("dev/datapack/compat_dev_test/data", NAMESPACE);

    private DevDatapackFiles() {}

    public static Map<ResourceLocation, JsonElement> jsonFilesUnder(String directory) {
        Path root = NAMESPACE_DATA.resolve(directory);
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(file -> file.toString().endsWith(JSON_EXTENSION))
                    .collect(Collectors.toMap(file -> fileIdRelativeTo(root, file), DevDatapackFiles::parseJson));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static ResourceLocation fileIdRelativeTo(Path root, Path file) {
        String relativePath = root.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
        String pathWithoutExtension = relativePath.substring(0, relativePath.length() - JSON_EXTENSION.length());
        return ResourceLocation.fromNamespaceAndPath(NAMESPACE, pathWithoutExtension);
    }

    private static JsonElement parseJson(Path file) {
        try {
            return JsonParser.parseString(Files.readString(file));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
