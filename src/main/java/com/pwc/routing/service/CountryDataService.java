package com.pwc.routing.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pwc.routing.event.CountryDataLoadedEvent;
import com.pwc.routing.model.Country;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class CountryDataService {

    @Value("${countries.data.url}")
    private String countriesDataUrl;

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final ApplicationEventPublisher eventPublisher;

    public CountryDataService(ObjectMapper objectMapper, ApplicationEventPublisher eventPublisher) {
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        try {
            loadCountries();
        } catch (Exception e) {
            loadFromFallback(e);
        }
    }

    @Retry(name = "countryDataRetry")
    public void loadCountries() {
        log.info("Fetching countries from {}", countriesDataUrl);

        try {
            var request = HttpRequest.newBuilder()
                    .uri(URI.create(countriesDataUrl))
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();

            var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + response.statusCode());
            }

            List<Country> countries = objectMapper.readValue(response.body(), new TypeReference<>() {});
            publishCountryMap(countries, "remote");
        } catch (Exception e) {
            log.error("Remote fetch failed", e);
            throw new RuntimeException("Failed to load from " + countriesDataUrl, e);
        }
    }

    public void loadFromFallback(Exception cause) {
        log.warn("Remote source unavailable, switching to bundled fallback", cause);
        try (var input = new ClassPathResource("fallback/countries.json").getInputStream()) {
            List<Country> countries = objectMapper.readValue(input, new TypeReference<>() {});
            publishCountryMap(countries, "fallback");
        } catch (IOException e) {
            throw new RuntimeException("Fallback also failed", e);
        }
    }

    private void publishCountryMap(List<Country> countries, String source) {
        Map<String, Country> map = new HashMap<>(countries.size() + 1);
        for (Country c : countries) {
            if (c.getCca3() != null) {
                map.put(c.getCca3(), c);
            }
        }

        var countryMap = Collections.unmodifiableMap(map);
        log.info("Loaded {} countries ({})", countryMap.size(), source);
        eventPublisher.publishEvent(new CountryDataLoadedEvent(this, countryMap));
    }
}
