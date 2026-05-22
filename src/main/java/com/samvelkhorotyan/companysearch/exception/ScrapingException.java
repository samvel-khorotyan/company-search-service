package com.samvelkhorotyan.companysearch.exception;

/**
 * Thrown when a request to Companies House fails in a way that prevents the
 * search from continuing (e.g. the search page itself cannot be fetched).
 */
public class ScrapingException extends RuntimeException {

    public ScrapingException(String message, Throwable cause) {
        super(message, cause);
    }
}
