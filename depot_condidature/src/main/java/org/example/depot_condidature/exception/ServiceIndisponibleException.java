package org.example.depot_condidature.exception;

/** Un microservice appele par OpenFeign ne repond pas (HTTP 503). */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String message) {
        super(message);
    }
}
