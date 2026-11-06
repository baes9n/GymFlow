package com.gymflow.api.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StatusControllerTest {

    @Test
    void devuelveNombreYEstatusDelServicio() {
        var status = new StatusController().status();
        assertEquals("GymFlow API", status.get("application"));
        assertEquals("running", status.get("status"));
        assertEquals("02", status.get("stage"));
    }
}
