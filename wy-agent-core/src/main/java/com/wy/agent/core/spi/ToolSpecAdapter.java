package com.wy.agent.core.spi;

import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonBooleanSchema;
import dev.langchain4j.model.chat.request.json.JsonIntegerSchema;
import dev.langchain4j.model.chat.request.json.JsonNumberSchema;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.model.chat.request.json.JsonSchemaElement;
import dev.langchain4j.model.chat.request.json.JsonStringSchema;

import java.util.List;
import java.util.Map;

@SuppressWarnings("unchecked")
public class ToolSpecAdapter {

    public static ToolSpecification toToolSpec(AgentTool tool) {
        Map<String, Object> params = tool.parameters();
        JsonObjectSchema.Builder schemaBuilder = JsonObjectSchema.builder();

        Map<String, Object> properties = (Map<String, Object>) params.get("properties");
        if (properties != null) {
            for (Map.Entry<String, Object> entry : properties.entrySet()) {
                Map<String, Object> prop = (Map<String, Object>) entry.getValue();
                String type = (String) prop.get("type");
                String desc = (String) prop.get("description");
                schemaBuilder.addProperty(entry.getKey(), toJsonSchema(type, desc));
            }
        }

        List<String> required = (List<String>) params.get("required");
        if (required != null && !required.isEmpty()) {
            schemaBuilder.required(required);
        }

        return ToolSpecification.builder()
                .name(tool.name())
                .description(tool.description())
                .parameters(schemaBuilder.build())
                .build();
    }

    private static JsonSchemaElement toJsonSchema(String type, String description) {
        boolean hasDesc = description != null && !description.isBlank();
        return switch (type) {
            case "integer" -> hasDesc
                    ? JsonIntegerSchema.builder().description(description).build()
                    : JsonIntegerSchema.builder().build();
            case "number" -> hasDesc
                    ? JsonNumberSchema.builder().description(description).build()
                    : JsonNumberSchema.builder().build();
            case "boolean" -> hasDesc
                    ? JsonBooleanSchema.builder().description(description).build()
                    : JsonBooleanSchema.builder().build();
            default -> hasDesc
                    ? JsonStringSchema.builder().description(description).build()
                    : JsonStringSchema.builder().build();
        };
    }
}
