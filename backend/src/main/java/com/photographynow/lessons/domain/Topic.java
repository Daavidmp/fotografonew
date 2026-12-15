package com.photographynow.lessons.domain;

/** Un tema del catálogo común (encuadre, luz, enfoque...). */
public record Topic(String code, String name, int sortOrder) {
}
