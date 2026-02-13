package com.pwc.routing.controller;

import com.pwc.routing.model.RouteResponse;
import com.pwc.routing.service.RoutingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/routing")
@RequiredArgsConstructor
public class RoutingController {

    private final RoutingService routingService;

    @GetMapping(value = "/{origin}/{destination}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RouteResponse> getRoute(@PathVariable String origin,
                                                  @PathVariable String destination) {
        var route = routingService.findRoute(origin.toUpperCase(), destination.toUpperCase());
        return ResponseEntity.ok(new RouteResponse(route));
    }
}
