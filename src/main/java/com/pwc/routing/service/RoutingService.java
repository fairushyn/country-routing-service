package com.pwc.routing.service;

import com.pwc.routing.event.CountryDataLoadedEvent;
import com.pwc.routing.model.Country;
import com.pwc.routing.model.CountryNotFoundException;
import com.pwc.routing.model.NoRouteFoundException;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class RoutingService {

    private final MeterRegistry meterRegistry;
    private volatile Map<String, Country> countryMap = Collections.emptyMap();

    public RoutingService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @EventListener
    public void onCountryDataLoaded(CountryDataLoadedEvent event) {
        this.countryMap = event.getCountryMap();
        log.info("Country data updated: {} entries", countryMap.size());
    }

    public List<String> findRoute(String origin, String destination) {
        var sample = Timer.start(meterRegistry);
        try {
            var map = this.countryMap;
            validateCountry(origin, map);
            validateCountry(destination, map);

            if (origin.equals(destination)) {
                return Collections.singletonList(origin);
            }
            return bfs(origin, destination, map);
        } catch (NoRouteFoundException e) {
            meterRegistry.counter("routing.no_route", "origin", origin, "destination", destination).increment();
            throw e;
        } catch (CountryNotFoundException e) {
            meterRegistry.counter("routing.not_found", "code", e.getMessage()).increment();
            throw e;
        } finally {
            sample.stop(meterRegistry.timer("routing.duration", "origin", origin, "destination", destination));
        }
    }

    private void validateCountry(String cca3, Map<String, Country> map) {
        if (!map.containsKey(cca3)) {
            throw new CountryNotFoundException(cca3);
        }
    }

    private List<String> bfs(String origin, String dest, Map<String, Country> map) {
        Map<String, String> prev = new HashMap<>();
        Deque<String> queue = new ArrayDeque<>();

        queue.add(origin);
        prev.put(origin, null);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            List<String> borders = map.get(current).getBorders();

            if (borders == null || borders.isEmpty()) continue;

            for (String next : borders) {
                if (prev.containsKey(next)) continue;
                prev.put(next, current);
                if (next.equals(dest)) {
                    return reconstructPath(prev, dest);
                }
                queue.add(next);
            }
        }
        throw new NoRouteFoundException(origin, dest);
    }

    private List<String> reconstructPath(Map<String, String> prev, String dest) {
        var path = new ArrayList<String>();
        for (String at = dest; at != null; at = prev.get(at)) {
            path.add(at);
        }
        Collections.reverse(path);
        return path;
    }
}
