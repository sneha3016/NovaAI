
package com.novaai;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Base64;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final RestClient http;
    private final String key;
    private final String model;
    private final String responsesUrl;
    private final String imagesUrl;
    private final String ollamaUrl;
    private final String ollamaModel;
    private final int dailyLimit;

    private final Map<String, Usage> counts = new ConcurrentHashMap<>();

    private record Usage(LocalDate day, int count) {}

    public ApiController(
            RestClient.Builder builder,
            @Value("${app.openai.api-key:}") String key,
            @Value("${app.openai.model}") String model,
            @Value("${app.openai.responses-url}") String responsesUrl,
            @Value("${app.openai.images-url}") String imagesUrl,
            @Value("${app.ollama.url}") String ollamaUrl,
            @Value("${app.ollama.model}") String ollamaModel,
            @Value("${app.upload.daily-limit}") int dailyLimit) {

        this.http = builder.build();
        this.key = key == null ? "" : key.trim();
        this.model = model;
        this.responsesUrl = responsesUrl;
        this.imagesUrl = imagesUrl;
        this.ollamaUrl = ollamaUrl;
        this.ollamaModel = ollamaModel;
        this.dailyLimit = dailyLimit;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "app", "Nova AI Ultimate");
    }

    // FREE LOCAL AI CHAT USING OLLAMA
    @PostMapping("/chat")
    public Map<String, Object> chat(@RequestBody Map<String, String> body) {

        String msg = body.getOrDefault("message", "").trim();

        if (msg.isEmpty()) {
            throw new IllegalArgumentException("Message is required.");
        }

        try {
            JsonNode response = http.post()
                    .uri(ollamaUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "model", ollamaModel,
                            "prompt", msg,
                            "stream", false
                    ))
                    .retrieve()
                    .body(JsonNode.class);

            String reply = response == null
                    ? ""
                    : response.path("response").asText("");

            if (reply.isBlank()) {
                throw new IllegalStateException(
                        "Ollama returned an empty response."
                );
            }

            return Map.of(
                    "reply", reply,
                    "demoMode", false
            );

        } catch (RestClientResponseException e) {
            throw new IllegalStateException(
                    "Ollama HTTP " + e.getStatusCode().value()
                    + ". Check that Ollama is running and the model is installed."
            );
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Cannot connect to Ollama. Make sure Ollama is running. Details: "
                    + e.getMessage()
            );
        }
    }

    // EXISTING IMAGE ANALYSIS FEATURE
    @PostMapping(
            value = "/images/analyze",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public Map<String, Object> analyze(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam("prompt") String prompt,
            @RequestHeader(value = "X-Demo-User", defaultValue = "guest")
            String user) throws Exception {

        requireKey();

        if (files.isEmpty()) {
            throw new IllegalArgumentException("Choose images first.");
        }

        reserve(user, files.size());

        try {
            List<Map<String, Object>> parts = new ArrayList<>();

            parts.add(Map.of(
                    "type", "input_text",
                    "text", prompt == null || prompt.isBlank()
                            ? "Describe these images."
                            : prompt
            ));

            for (MultipartFile f : files) {

                if (f.getSize() > 20L * 1024 * 1024) {
                    throw new IllegalArgumentException(
                            "Each image must be 20 MB or smaller."
                    );
                }

                String type = f.getContentType() == null
                        ? ""
                        : f.getContentType();

                if (!List.of(
                        "image/png",
                        "image/jpeg",
                        "image/webp",
                        "image/gif"
                ).contains(type)) {
                    throw new IllegalArgumentException(
                            "Unsupported image type: " + type
                    );
                }

                String data = Base64.getEncoder()
                        .encodeToString(f.getBytes());

                parts.add(Map.of(
                        "type", "input_image",
                        "image_url", "data:" + type + ";base64," + data
                ));
            }

            JsonNode r = post(
                    responsesUrl,
                    Map.of(
                            "model", model,
                            "input", List.of(
                                    Map.of(
                                            "role", "user",
                                            "content", parts
                                    )
                            )
                    )
            );

            return Map.of(
                    "reply", extract(r),
                    "remainingToday", remaining(user)
            );

        } catch (Exception e) {
            rollback(user, files.size());
            throw e;
        }
    }

    // EXISTING IMAGE GENERATION FEATURE
    @PostMapping("/images/generate")
    public Map<String, String> generate(
            @RequestBody Map<String, String> body) {

        requireKey();

        String prompt = body.getOrDefault("prompt", "").trim();

        if (prompt.isEmpty()) {
            throw new IllegalArgumentException(
                    "Image prompt is required."
            );
        }

        JsonNode r = post(
                imagesUrl,
                Map.of(
                        "model", "gpt-image-1",
                        "prompt", prompt,
                        "size", "1024x1024"
                )
        );

        String b64 = r.path("data")
                .path(0)
                .path("b64_json")
                .asText("");

        if (b64.isBlank()) {
            throw new IllegalStateException(
                    "Image API returned no image data."
            );
        }

        return Map.of(
                "imageDataUrl",
                "data:image/png;base64," + b64
        );
    }

    @GetMapping("/images/usage")
    public Map<String, Integer> usage(
            @RequestHeader(value = "X-Demo-User", defaultValue = "guest")
            String user) {

        return Map.of(
                "usedToday", used(user),
                "remainingToday", remaining(user),
                "dailyLimit", dailyLimit
        );
    }

    private JsonNode post(String url, Object body) {
        try {
            return http.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + key)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

        } catch (RestClientResponseException e) {
            throw new IllegalStateException(
                    "AI provider HTTP " + e.getStatusCode().value()
                    + ". Check API key, access and usage."
            );
        }
    }

    private String extract(JsonNode r) {
        StringBuilder b = new StringBuilder();

        if (r != null && r.path("output").isArray()) {
            for (JsonNode item : r.path("output")) {
                if (item.path("content").isArray()) {
                    for (JsonNode p : item.path("content")) {
                        if ("output_text".equals(
                                p.path("type").asText())) {

                            if (!b.isEmpty()) {
                                b.append("\n");
                            }

                            b.append(p.path("text").asText());
                        }
                    }
                }
            }
        }

        return b.toString();
    }

    private void requireKey() {
        if (key.isBlank()) {
            throw new IllegalStateException(
                    "Image features require OPENAI_API_KEY."
            );
        }
    }

    private String id(String u) {
        return u == null || u.isBlank()
                ? "guest"
                : u.trim().toLowerCase(Locale.ROOT);
    }

    private int used(String u) {
        Usage x = counts.get(id(u));

        return x == null || !x.day().equals(LocalDate.now())
                ? 0
                : x.count();
    }

    private int remaining(String u) {
        return Math.max(0, dailyLimit - used(u));
    }

    private synchronized void reserve(String u, int n) {
        if (n > dailyLimit || used(u) + n > dailyLimit) {
            throw new IllegalArgumentException(
                    "Daily image limit reached. Maximum is 50 images."
            );
        }

        counts.put(
                id(u),
                new Usage(LocalDate.now(), used(u) + n)
        );
    }

    private synchronized void rollback(String u, int n) {
        counts.put(
                id(u),
                new Usage(
                        LocalDate.now(),
                        Math.max(0, used(u) - n)
                )
        );
    }
}
