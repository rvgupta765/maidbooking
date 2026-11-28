package com.rupeek.maidbooking.config;

import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.PathItem.HttpMethod;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenApiCustomizer maidRequestExample() {
        return openApi -> {
            LocalDateTime start = LocalDateTime.now().withNano(0).plusDays(1);
            String startText = start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            String endText = start.plusHours(8).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            requestExample(openApi, "/maids", HttpMethod.POST, Map.of(
                "name", "Kamla",
                "locality", "Kr Puram",
                "skills", List.of("cleaning"),
                "price", 100.00,
                "rating", 5.0,
                "gender", "FEMALE",
                "availability", List.of(Map.of(
                    "start", startText,
                    "end", endText
                ))
            ));

            openApi.getPaths().get("/maids/search").getGet().getParameters().stream()
                .filter(parameter -> parameter.getName().equals("start"))
                .findFirst()
                .map(Parameter::getSchema)
                .ifPresent(schema -> schema.setExample(startText));
            openApi.getPaths().get("/maids/search").getGet().getParameters().stream()
                .filter(parameter -> parameter.getName().equals("end"))
                .findFirst()
                .map(Parameter::getSchema)
                .ifPresent(schema -> schema.setExample(start.plusHours(1).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)));
            setParameterExample(openApi, "locality", "Kr Puram");
            setParameterExample(openApi, "skill", "cleaning");
            setParameterExample(openApi, "rating", 4);
            setParameterExample(openApi, "maxPrice", 150);
            setParameterExample(openApi, "gender", "FEMALE");

            var bookingOperation = requestExample(openApi, "/bookings", HttpMethod.POST, Map.of(
                "customerName", "Anita Sharma",
                "type", "SCHEDULED",
                "occurrences", List.of(startText)
            ));
            bookingOperation.setDescription("Optionally provide maidId, maidName, or both. If both are provided, they must refer to the same maid. Maid names must match exactly and identify one maid. Omit both to book any maid available for all requested occurrences.");

            var paymentOperation = requestExample(openApi, "/bookings/pay", HttpMethod.POST, Map.of(
                "bookingId", "booking1",
                "method", "CARD",
                "idempotencyKey", "payment1"
            ));
            paymentOperation.setDescription("Pay after creating a booking; replace bookingId with the id returned by POST /bookings.");
            openApi.getPaths().get("/bookings/{id}/cancel").getPost().getParameters().stream()
                .filter(parameter -> parameter.getName().equals("id"))
                .findFirst()
                .map(Parameter::getSchema)
                .ifPresent(schema -> schema.setExample("booking1"));
            requestExample(openApi, "/bookings/{id}/cancel", HttpMethod.POST, Map.of(
                "occurrence", startText
            )).setDescription("Replace the path id with the booking id. Omit the body to cancel the whole booking.");
        };
    }

    private void setParameterExample(io.swagger.v3.oas.models.OpenAPI openApi, String name, Object example) {
        openApi.getPaths().get("/maids/search").getGet().getParameters().stream()
            .filter(parameter -> parameter.getName().equals(name))
            .findFirst()
            .map(Parameter::getSchema)
            .ifPresent(schema -> schema.setExample(example));
    }

    private io.swagger.v3.oas.models.Operation requestExample(io.swagger.v3.oas.models.OpenAPI openApi,
                                                              String path, HttpMethod method,
                                                              Map<String, Object> example) {
        var operation = openApi.getPaths().get(path).readOperationsMap().get(method);
        MediaType requestBody = operation.getRequestBody()
            .getContent()
            .get("application/json");
        requestBody.setExample(example);
        return operation;
    }
}
