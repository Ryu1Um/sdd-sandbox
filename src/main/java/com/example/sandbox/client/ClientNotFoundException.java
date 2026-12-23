package com.example.sandbox.client;

public class ClientNotFoundException extends RuntimeException {

    public ClientNotFoundException(Long id) {
        super("Client " + id + " not found");
    }
}
