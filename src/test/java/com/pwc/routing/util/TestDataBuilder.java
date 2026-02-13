package com.pwc.routing.util;

import com.pwc.routing.model.Country;

import java.util.List;

public class TestDataBuilder {

    public static Country country(String cca3, List<String> borders) {
        Country c = new Country();
        c.setCca3(cca3);
        c.setBorders(borders);
        return c;
    }
}
