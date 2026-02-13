package com.pwc.routing.event;

import com.pwc.routing.model.Country;
import org.springframework.context.ApplicationEvent;

import java.util.Map;

public class CountryDataLoadedEvent extends ApplicationEvent {

    private final Map<String, Country> countryMap;

    public CountryDataLoadedEvent(Object source, Map<String, Country> countryMap) {
        super(source);
        this.countryMap = countryMap;
    }

    public Map<String, Country> getCountryMap() {
        return countryMap;
    }
}
