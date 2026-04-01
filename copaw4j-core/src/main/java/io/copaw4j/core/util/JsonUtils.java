package io.copaw4j.core.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class JsonUtils {
    private static final ObjectMapper MAPPER = new ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT);

    public static <T> T read(Path path, Class<T> clazz) throws IOException {
        if (!Files.exists(path)) {
            return null;
        }
        String json = Files.readString(path);
        return MAPPER.readValue(json, clazz);
    }

    public static void write(Path path, Object obj) throws IOException {
        Files.createDirectories(path.getParent());
        String json = MAPPER.writeValueAsString(obj);
        Files.writeString(path, json);
    }
}
