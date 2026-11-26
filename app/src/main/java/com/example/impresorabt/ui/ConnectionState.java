package com.example.impresorabt.ui;

public enum ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    PRINTING;

    public boolean canSend() {
        return this == CONNECTED;
    }
}
