package ru.svifty7.dota2bot.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import okhttp3.logging.HttpLoggingInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class StratzClient {

    private final ObjectMapper objectMapper;
    private final OkHttpClient httpClient;

    @Value("${stratz.api.url}")
    private String url;

    @Value("${stratz.api.token}")
    private String token;

    StratzClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(30))
                .readTimeout(Duration.ofSeconds(30))
                .writeTimeout(Duration.ofSeconds(30))
                .build();
    }

    public void query(String query, Map<String, Object> variables) {
        query(query, variables, null);
    }

    public <T> T query(String query, Map<String, Object> variables, Class<T> responseType) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("query", query);
            body.put("variables", variables);

            String jsonBody = objectMapper.writeValueAsString(body);

            log.debug("GraphQL Query Request:");
            log.debug("Query: {}", query);
            if (variables != null && !variables.isEmpty()) {
                log.debug("Variables: {}", variables);
            }

            RequestBody requestBody = RequestBody.create(
                    jsonBody,
                    MediaType.get("application/json; charset=utf-8")
            );

            Request request = new Request.Builder()
                    .url(url)
                    .post(requestBody)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("User-Agent", "STRATZ_API")
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                log.debug("HTTP Response Code: {}", response.code());

                String responseBody = response.body() != null ? response.body().string() : "";

                if (!response.isSuccessful()) {
                    log.error("GraphQL API Error Response:");
                    log.error("HTTP Status Code: {}", response.code());
                    log.error("Response Body: {}", responseBody);

                    try {
                        JsonNode errorNode = objectMapper.readTree(responseBody);
                        if (errorNode.has("errors")) {
                            log.error("API Errors: {}", errorNode.get("errors"));
                        }
                    } catch (Exception parseError) {
                        log.warn("Could not parse error response as JSON");
                    }

                    throw new IOException("API error: " + response.code() + " - " + responseBody);
                }

                log.debug("GraphQL Response (first 500 chars): {}",
                        responseBody.length() > 500 ? responseBody.substring(0, 500) + "..." : responseBody);

                JsonNode jsonNode = objectMapper.readTree(responseBody);

                // Проверяем на GraphQL ошибки
                if (jsonNode.has("errors") && jsonNode.get("errors") != null) {
                    JsonNode errorsNode = jsonNode.get("errors");
                    log.error("GraphQL Errors in Response:");

                    if (errorsNode.isArray()) {
                        errorsNode.forEach(error -> {
                            if (error.has("message")) {
                                log.error("  - Message: {}", error.get("message").asText());
                            }
                            if (error.has("extensions")) {
                                log.error("  - Extensions: {}", error.get("extensions"));
                            }
                            if (error.has("locations")) {
                                log.error("  - Locations: {}", error.get("locations"));
                            }
                        });
                    } else {
                        log.error("Errors: {}", errorsNode);
                    }

                    throw new RuntimeException("GraphQL returned errors: " + errorsNode);
                }

                // Проверяем наличие данных
                if (!jsonNode.has("data")) {
                    log.warn("No 'data' field in GraphQL response");
                    log.warn("Full response: {}", responseBody);
                    throw new RuntimeException("No data in GraphQL response");
                }

                if (responseType == null) {
                    log.debug("GraphQL query successful");
                    return null;
                }

                // УНИВЕРСАЛЬНЫЙ ПОДХОД: Просто возвращаем содержимое data
                JsonNode dataNode = jsonNode.get("data");
                T result = objectMapper.treeToValue(dataNode, responseType);

                log.debug("GraphQL query successful, result type: {}", responseType.getSimpleName());
                return result;

            }
        } catch (IOException e) {
            log.error("IOException during GraphQL query", e);
            throw new RuntimeException("GraphQL query execution failed: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Unexpected error during GraphQL query", e);
            throw new RuntimeException("GraphQL query execution failed: " + e.getMessage(), e);
        }
    }

}
