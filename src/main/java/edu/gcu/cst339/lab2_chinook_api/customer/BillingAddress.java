package edu.gcu.cst339.lab2_chinook_api.customer;

/**
 * A customer's current billing address, shared with other features (such as
 * recording a purchase) without exposing the {@link Customer} entity or any
 * contact details such as email or phone.
 *
 * @param address    the street address
 * @param city       the city
 * @param state      the state or province
 * @param country    the country
 * @param postalCode the postal code
 */
public record BillingAddress(String address, String city, String state, String country, String postalCode) {
}
