package com.kazforge.jsonapi.demo.exception;

public class InvalidPersonIdentifierException extends RuntimeException {
  public InvalidPersonIdentifierException() {
    super("Expected a people identifier with a persistent ID");
  }
}
