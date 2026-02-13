package com.pwc.routing;

import com.pwc.routing.event.CountryDataLoadedEvent;
import com.pwc.routing.model.Country;
import com.pwc.routing.service.CountryDataService;
import com.pwc.routing.service.RoutingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static com.pwc.routing.util.TestDataBuilder.country;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RoutingControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoutingService routingService;

    @MockitoBean
    private CountryDataService countryDataService;

    @BeforeEach
    void setUp() {
        routingService.onCountryDataLoaded(new CountryDataLoadedEvent(this, buildTestMap()));
    }

    @Test
    void getRoute_czechToItaly_returns200WithRoute() throws Exception {
        mockMvc.perform(get("/routing/CZE/ITA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.route[0]").value("CZE"))
                .andExpect(jsonPath("$.route[1]").value("AUT"))
                .andExpect(jsonPath("$.route[2]").value("ITA"));
    }

    @Test
    void getRoute_caseInsensitive_returns200() throws Exception {
        mockMvc.perform(get("/routing/cze/ita"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.route[0]").value("CZE"));
    }

    @Test
    void getRoute_island_returns400() throws Exception {
        Country gbr = country("GBR", List.of());
        Country fra = country("FRA", List.of("ESP"));

        routingService.onCountryDataLoaded(
                new CountryDataLoadedEvent(this, Map.of("GBR", gbr, "FRA", fra)));

        mockMvc.perform(get("/routing/GBR/FRA"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getRoute_unknownCountry_returns400() throws Exception {
        routingService.onCountryDataLoaded(
                new CountryDataLoadedEvent(this, Map.of()));

        mockMvc.perform(get("/routing/ZZZ/FRA"))
                .andExpect(status().isBadRequest());
    }

    private Map<String, Country> buildTestMap() {
        return Map.of(
                "CZE", country("CZE", List.of("AUT", "DEU", "POL", "SVK")),
                "AUT", country("AUT", List.of("CZE", "DEU", "HUN", "ITA", "LIE", "SVK", "SVN", "CHE")),
                "ITA", country("ITA", List.of("AUT", "FRA", "SMR", "SVN", "VAT", "CHE")),
                "DEU", country("DEU", List.of("AUT", "BEL", "CZE", "DNK", "FRA", "LUX", "NLD", "POL", "CHE"))
        );
    }
}
