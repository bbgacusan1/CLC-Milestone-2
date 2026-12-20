package edu.gcu.cst339.lab2_chinook_api.employee;

import java.math.BigDecimal;

/**
 * One support representative's workload in the customer support workload
 * report.
 *
 * <p>This is a query DTO, not a CRUD DTO: it is built by one database query
 * that joins {@code Employee}, {@code Customer} and {@code Invoice}. It
 * deliberately leaves out employee contact and personal details (email,
 * phone, address, birth date) and contains no customer data except counts.</p>
 *
 * @param employeeId    the support representative's employee ID
 * @param firstName     the representative's first name
 * @param lastName      the representative's last name
 * @param title         the representative's job title
 * @param customerCount the number of customers assigned to the representative,
 *                      each counted once
 * @param invoiceCount  the number of invoices for those customers
 * @param totalRevenue  the sum of those invoices' totals
 */
public record SupportRepWorkload(
        Integer employeeId,
        String firstName,
        String lastName,
        String title,
        Long customerCount,
        Long invoiceCount,
        BigDecimal totalRevenue) {
}