package org.example.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.example.config.AppProperties;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class WebhookService implements ApplicationRunner {

    private final WebClient webClient;
    private final AppProperties props;

    public WebhookService(AppProperties props) {
        this.props = props;
        this.webClient = WebClient.builder().build();
    }

    @Override
    public void run(ApplicationArguments args) {
        System.out.println("Starting webhook flow...");

        Map<String, String> body = Map.of(
                "name", props.getName(),
                "regNo", props.getRegNo(),
                "email", props.getEmail()
        );

        System.out.println("POST generateWebhook: " + props.getGenerateUrl());

        GenerateResponse resp = webClient.post()
                .uri(props.getGenerateUrl())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(GenerateResponse.class)
                .timeout(Duration.ofSeconds(30))
                .onErrorResume(e -> {
                    System.err.println("generateWebhook failed: " + e.getMessage());
                    return Mono.empty();
                })
                .block();

        if (resp == null) {
            System.err.println("No response from generateWebhook; exiting.");
            return;
        }

        System.out.println("webhook=" + resp.getWebhook());
        System.out.println("accessToken=" + resp.getAccessToken());

        int lastTwo = lastTwoDigits(props.getRegNo());
        boolean odd = (lastTwo % 2 == 1);
        String link = odd ? props.getQuestion1Link() : props.getQuestion2Link();
        System.out.println("RegNo last two = " + lastTwo + " -> " + (odd ? "Question 1" : "Question 2"));
        System.out.println("Open this link and solve: " + link);

        String finalQuery = getFinalQueryPlaceholder();
        if (finalQuery == null || finalQuery.isBlank()) {
            System.err.println("Provide your final SQL in getFinalQueryPlaceholder().");
            return;
        }

        System.out.println("Submitting finalQuery:");
        System.out.println(finalQuery);

        try {
            String submitResp = webClient.post()
                    .uri(resp.getWebhook())
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.AUTHORIZATION, resp.getAccessToken())
                    .bodyValue(Map.of("finalQuery", finalQuery))
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(30))
                    .block();

            System.out.println("Submission response:");
            System.out.println(submitResp);
            writeOutput(finalQuery, submitResp);
        } catch (Exception ex) {
            System.err.println("Submit failed: " + ex.getMessage());
        }
    }

    private static int lastTwoDigits(String s) {
        Matcher m = Pattern.compile("(\\d{2})\\D*$").matcher(s);
        if (m.find()) return Integer.parseInt(m.group(1));
        String digits = s.replaceAll("\\D", "");
        if (digits.length() >= 2) return Integer.parseInt(digits.substring(digits.length() - 2));
        return 0;
    }

    private void writeOutput(String query, String response) {
        try {
            File out = new File("final-output.txt");
            try (FileWriter fw = new FileWriter(out, StandardCharsets.UTF_8)) {
                fw.write("Final query sent:\n" + query + "\n\n");
                fw.write("Server response:\n" + response + "\n");
            }
            System.out.println("Saved final-output.txt");
        } catch (Exception e) {
            System.err.println("Failed to write final-output.txt: " + e.getMessage());
        }
    }

    private String getFinalQueryPlaceholder() {
        return "SELECT e.emp_id,\n" +
                "       e.first_name,\n" +
                "       e.last_name,\n" +
                "       d.department_name,\n" +
                "       COALESCE((\n" +
                "         SELECT COUNT(*)\n" +
                "         FROM employee e2\n" +
                "         WHERE e2.department = e.department\n" +
                "           AND e2.dob > e.dob\n" +
                "       ), 0) AS younger_employees_count\n" +
                "FROM employee e\n" +
                "JOIN department d ON e.department = d.department_id\n" +
                "ORDER BY e.emp_id DESC;\n";
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class GenerateResponse {
        @JsonProperty("webhook")     private String webhook;
        @JsonProperty("accessToken") private String accessToken;
        public String getWebhook() { return webhook; }
        public void setWebhook(String webhook) { this.webhook = webhook; }
        public String getAccessToken() { return accessToken; }
        public void setAccessToken(String accessToken) { this.accessToken = accessToken; }
    }
}
