package edu.gcu.cst339.lab2_chinook_api.purchase;

/**
 * Thrown when a purchase names a customer or track that does not exist.
 * The controller reports it as HTTP 404 Not Found.
 */
class PurchaseNotFoundException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message which customer or track was not found
     */
    PurchaseNotFoundException(String message) {
        super(message);
    }
}
