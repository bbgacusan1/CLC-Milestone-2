package edu.gcu.cst339.lab2_chinook_api.employee;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Spring Data JPA repository for {@link Employee} entities, keyed by the
 * {@code Integer} employee ID.
 *
 * <p>Spring generates the implementation at runtime. The inherited CRUD methods
 * support the employee CRUD API, and {@link #findSupportWorkload()} supports
 * the customer support workload report.</p>
 */
interface EmployeeRepository extends JpaRepository<Employee, Integer> {

    /**
     * Returns the workload of every support representative, highest revenue
     * first.
     *
     * <p>The joins, counts and sum all run in PostgreSQL. Customers are counted
     * with {@code DISTINCT} because joining invoices produces one row per
     * invoice. Invoices are left-joined so customers without purchases are
     * still counted. Only employees with at least one assigned customer are
     * returned.</p>
     *
     * @return one workload summary per support representative
     */
    @Query("""
            SELECT new edu.gcu.cst339.lab2_chinook_api.employee.SupportRepWorkload(
                e.employeeId, e.firstName, e.lastName, e.title,
                COUNT(DISTINCT c.customerId), COUNT(i.invoiceId), SUM(i.total))
            FROM Employee e
            JOIN Customer c     ON c.supportRepId = e.employeeId
            LEFT JOIN Invoice i ON i.customerId = c.customerId
            GROUP BY e.employeeId, e.firstName, e.lastName, e.title
            ORDER BY SUM(i.total) DESC NULLS LAST, e.employeeId
            """)
    List<SupportRepWorkload> findSupportWorkload();
}