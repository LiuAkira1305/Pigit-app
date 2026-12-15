package com.pigit.shared.web.jdbc;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps JDBC {@code Map<String,Object>} rows to typed records (snake_case columns → camelCase components).
 */
public final class JdbcRows {

    private static final ObjectMapper SNAKE = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES, true)
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
            .build();

    private JdbcRows() {
    }

    public static <T> T one(Map<String, ?> row, Class<T> type) {
        if (row == null) {
            return null;
        }
        return SNAKE.convertValue(row, type);
    }

    public static <T> List<T> many(List<Map<String, Object>> rows, Class<T> type) {
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        return rows.stream().map(r -> one(r, type)).toList();
    }

    public static Map<String, Object> toLinkedMap(Object dto) {
        if (dto == null) {
            return Map.of();
        }
        return SNAKE.convertValue(dto, new TypeReference<LinkedHashMap<String, Object>>() {
        });
    }

    public static List<JsonNode> asJsonNodes(List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        return rows.stream()
                .map(row -> SNAKE.<JsonNode>valueToTree(row))
                .toList();
    }

    public static JsonNode asJsonNode(Map<String, ?> row) {
        if (row == null) {
            return SNAKE.nullNode();
        }
        return SNAKE.valueToTree(row);
    }

    public static Map<String, Object> jsonNodeToMap(JsonNode node) {
        if (node == null || node.isNull()) {
            return Map.of();
        }
        return SNAKE.convertValue(node, new TypeReference<LinkedHashMap<String, Object>>() {
        });
    }

    public static List<Map<String, Object>> jsonNodesToMaps(List<JsonNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return List.of();
        }
        return nodes.stream().map(JdbcRows::jsonNodeToMap).toList();
    }
}