package com.pwc.routing;

import com.pwc.routing.event.CountryDataLoadedEvent;
import com.pwc.routing.model.Country;
import com.pwc.routing.model.CountryNotFoundException;
import com.pwc.routing.model.NoRouteFoundException;
import com.pwc.routing.service.RoutingService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.pwc.routing.util.TestDataBuilder.country;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoutingServiceTest {

    private RoutingService routingService;

    @BeforeEach
    void setUp() {
        routingService = new RoutingService(new SimpleMeterRegistry());
    }

    private void loadCountries(Map<String, Country> map) {
        routingService.onCountryDataLoaded(new CountryDataLoadedEvent(this, map));
    }

    /**
     * CZE <-> AUT <-> ITA  (the example from the spec)
     */
    @Test
    void findRoute_czechToItaly_returnsCzeAutIta() {
        Country cze = country("CZE", List.of("AUT", "DEU", "POL", "SVK"));
        Country aut = country("AUT", List.of("CZE", "DEU", "HUN", "ITA", "LIE", "SVK", "SVN", "CHE"));
        Country ita = country("ITA", List.of("AUT", "FRA", "SMR", "SVN", "VAT", "CHE"));
        Country deu = country("DEU", List.of("AUT", "BEL", "CZE", "DNK", "FRA", "LUX", "NLD", "POL", "CHE"));

        loadCountries(Map.of("CZE", cze, "AUT", aut, "ITA", ita, "DEU", deu));

        List<String> route = routingService.findRoute("CZE", "ITA");

        assertThat(route).containsExactly("CZE", "AUT", "ITA");
    }

    @Test
    void findRoute_sameCountry_returnsSingleElement() {
        Country pol = country("POL", List.of("BLR", "CZE", "DEU", "LTU", "RUS", "SVK", "UKR"));
        loadCountries(Map.of("POL", pol));

        List<String> route = routingService.findRoute("POL", "POL");

        assertThat(route).containsExactly("POL");
    }

    @Test
    void findRoute_island_throwsNoRouteFoundException() {
        Country gbr = country("GBR", List.of());   // island – no borders
        Country fra = country("FRA", List.of("AND", "BEL", "DEU", "ITA", "LUX", "MCO", "ESP", "CHE"));

        loadCountries(Map.of("GBR", gbr, "FRA", fra));

        assertThatThrownBy(() -> routingService.findRoute("GBR", "FRA"))
                .isInstanceOf(NoRouteFoundException.class);
    }

    @Test
    void findRoute_unknownOrigin_throwsCountryNotFoundException() {
        loadCountries(Map.of());

        assertThatThrownBy(() -> routingService.findRoute("XXX", "FRA"))
                .isInstanceOf(CountryNotFoundException.class)
                .hasMessageContaining("XXX");
    }

    @Test
    void findRoute_unknownDestination_throwsCountryNotFoundException() {
        Country fra = country("FRA", List.of("ESP"));
        loadCountries(Map.of("FRA", fra));

        assertThatThrownBy(() -> routingService.findRoute("FRA", "XXX"))
                .isInstanceOf(CountryNotFoundException.class)
                .hasMessageContaining("XXX");
    }

    @Test
    void findRoute_directNeighbors_returnsTwoCountries() {
        Country pol = country("POL", List.of("DEU", "CZE", "UKR"));
        Country deu = country("DEU", List.of("POL", "FRA", "AUT"));

        loadCountries(Map.of("POL", pol, "DEU", deu));

        List<String> route = routingService.findRoute("POL", "DEU");

        assertThat(route).containsExactly("POL", "DEU");
    }
}
