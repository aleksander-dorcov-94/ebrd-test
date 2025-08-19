package com.example.demo.hackerrank.controller;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Arrays;

@RestControllerAdvice
public class Advice {

    @ExceptionHandler(Exception.class)
    public void handleException(Exception exception) {
        System.out.println("Exception");
        System.out.println(exception.getMessage());
        System.out.println(exception.getClass().getSimpleName());
        System.out.println(Arrays.toString(exception.getStackTrace()));
        // ...
    }
}
