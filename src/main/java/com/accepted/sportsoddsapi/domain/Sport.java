package com.accepted.sportsoddsapi.domain;

import com.fasterxml.jackson.annotation.JsonValue;

public enum Sport {
    FOOTBALL(1), BASKETBALL(2);

    private final int value;

    Sport(int value) {
        this.value = value;
    }

    public int getId() {
        return value;
    }

    @JsonValue
    public String getName() {
        return this.name();
    }
}