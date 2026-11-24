package com.zjgsu.user.exception;

public class SimulatedFailureException extends RuntimeException {

  public SimulatedFailureException(String message) {
    super(message);
  }
}
