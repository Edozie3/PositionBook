package com.positionbook.service;

/** A cancel referred to an event id for which no buy or sell has been received. */
public class EventNotFoundException extends RuntimeException {

  public EventNotFoundException(long eventId) {
    super("No buy or sell event with id " + eventId + " to cancel");
  }
}
