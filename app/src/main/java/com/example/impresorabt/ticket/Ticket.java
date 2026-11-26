package com.example.impresorabt.ticket;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Lista inmutable de elementos. Se crea con {@link TicketBuilder}. */
public final class Ticket {

    private final List<TicketElement> elements;

    Ticket(@NonNull List<TicketElement> elements) {
        this.elements = Collections.unmodifiableList(new ArrayList<>(elements));
    }

    @NonNull
    public List<TicketElement> getElements() {
        return elements;
    }

    public boolean isEmpty() {
        return elements.isEmpty();
    }
}
