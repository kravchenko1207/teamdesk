package com.example.teamdesk.ticket.exception;

import com.example.teamdesk.ticket.TicketStatus;

public class InvalidTicketStatusTransitionException extends RuntimeException {
  public InvalidTicketStatusTransitionException(TicketStatus currentStatus, TicketStatus requestedStatus) {
    super("Cannot change ticket status from " + currentStatus + " to " + requestedStatus);
  }
}
