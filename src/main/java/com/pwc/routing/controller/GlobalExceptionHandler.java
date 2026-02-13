package com.pwc.routing.controller;

import com.pwc.routing.model.CountryNotFoundException;
import com.pwc.routing.model.NoRouteFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NoRouteFoundException.class)
    public ProblemDetail handleNoRoute(NoRouteFoundException ex) {
        log.info("No route found: {}", ex.getMessage());
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("No Land Route");
        problem.setDetail(ex.getMessage());
        return problem;
    }

    @ExceptionHandler(CountryNotFoundException.class)
    public ProblemDetail handleNotFound(CountryNotFoundException ex) {
        log.info("Country not found: {}", ex.getMessage());
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Country Not Found");
        problem.setDetail(ex.getMessage());
        return problem;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleOther(Exception ex) {
        log.error("Unexpected error", ex);
        return ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
