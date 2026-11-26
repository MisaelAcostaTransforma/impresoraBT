package com.example.impresorabt.ui;

import androidx.annotation.NonNull;

/** Dispositivo emparejado mostrado en el Spinner. */
public final class DeviceItem {

    public final String name;
    public final String address;

    public DeviceItem(@NonNull String name, @NonNull String address) {
        this.name = name;
        this.address = address;
    }

    @NonNull
    @Override
    public String toString() {
        return name + "  (" + address + ")";
    }
}
