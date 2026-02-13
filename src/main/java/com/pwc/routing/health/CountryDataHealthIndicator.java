package com.pwc.routing.health;

import com.pwc.routing.event.CountryDataLoadedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CountryDataHealthIndicator implements HealthIndicator {

    private volatile boolean initialized;
    private volatile int countryCount;

    @EventListener
    public void onCountryDataLoaded(CountryDataLoadedEvent event) {
        this.countryCount = event.getCountryMap().size();
        this.initialized = true;
        log.info("Health indicator updated: {} countries loaded", countryCount);
    }

    @Override
    public Health health() {
        if (!initialized || countryCount == 0) {
            return Health.down()
                    .withDetail("countries", countryCount)
                    .build();
        }
        return Health.up()
                .withDetail("countries", countryCount)
                .build();
    }
}
