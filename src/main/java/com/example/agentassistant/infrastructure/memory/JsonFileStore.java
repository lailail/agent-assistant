package com.example.agentassistant.infrastructure.memory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class JsonFileStore<T> {

    private final ObjectMapper objectMapper;
    private final Path path;
    private final TypeReference<List<T>> typeReference;

    public JsonFileStore(ObjectMapper objectMapper, Path path, TypeReference<List<T>> typeReference) {
        this.objectMapper = objectMapper;
        this.path = path;
        this.typeReference = typeReference;
    }

    public synchronized List<T> readAll() {
        ensureExists();
        try {
            return objectMapper.readValue(path.toFile(), typeReference);
        } catch (IOException exception) {
            // 开发阶段即使存储文件损坏，也不应拖垮整个助手，直接退化为空集合即可。
            return new ArrayList<>();
        }
    }

    public synchronized void writeAll(List<T> items) {
        ensureExists();
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(path.toFile(), items);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to write file store: " + path, exception);
        }
    }

    private void ensureExists() {
        try {
            // 每类逻辑数据独占一个 JSON 文件，便于人工查看和调试持久化结果。
            Files.createDirectories(path.getParent());
            if (Files.notExists(path)) {
                Files.writeString(path, "[]");
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to initialize file store: " + path, exception);
        }
    }
}
