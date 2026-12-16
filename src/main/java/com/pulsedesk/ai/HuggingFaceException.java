package com.pulsedesk.ai;

/** The Hugging Face API could not be reached or did not return a usable answer. */
public class HuggingFaceException extends RuntimeException {

    public HuggingFaceException(String message) {
        super(message);
    }

    public HuggingFaceException(String message, Throwable cause) {
        super(message, cause);
    }
}
