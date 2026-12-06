package com.example.teamdesk.ticket.dto;

import com.example.teamdesk.ticket.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateTicketStatusRequest(
        @NotNull(message = "Status must not be null")
        TicketStatus status
) {
}
