package com.darkdevill.obd2.elm;

public class ElmException extends Exception {
    public ElmException(String message) {
        super(message);
    }

    public ElmException(String message, Throwable cause) {
        super(message, cause);
    }
}
