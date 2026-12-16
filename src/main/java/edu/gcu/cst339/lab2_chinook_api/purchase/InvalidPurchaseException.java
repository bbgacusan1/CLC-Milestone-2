package edu.gcu.cst339.lab2_chinook_api.purchase;

/**
 * Thrown when a purchase request breaks a business rule that bean validation
 * cannot check, such as listing the same track twice. The controller reports it
 * as HTTP 400 Bad Request.
 */
class InvalidPurchaseException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message what is wrong with the request
     */
    InvalidPurchaseException(String message) {
        super(message);
    }
}
