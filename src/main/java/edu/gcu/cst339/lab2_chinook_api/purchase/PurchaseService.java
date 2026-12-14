package edu.gcu.cst339.lab2_chinook_api.purchase;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.gcu.cst339.lab2_chinook_api.customer.BillingAddress;
import edu.gcu.cst339.lab2_chinook_api.customer.CustomerService;
import edu.gcu.cst339.lab2_chinook_api.invoice.InvoiceService;
import edu.gcu.cst339.lab2_chinook_api.invoiceline.InvoiceLineService;
import edu.gcu.cst339.lab2_chinook_api.track.TrackPrice;
import edu.gcu.cst339.lab2_chinook_api.track.TrackService;

/**
 * Records a complete purchase: one Invoice and all of its InvoiceLines.
 *
 * <p>This service coordinates the customer, track, invoice and invoice-line
 * features through their public service methods, so no other feature's entity
 * or repository is exposed. {@link #purchase(PurchaseRequest)} runs in a single
 * transaction: either the invoice and every line are saved, or none of them
 * are.</p>
 */
@Service
class PurchaseService {

    private final CustomerService customerService;
    private final TrackService trackService;
    private final InvoiceService invoiceService;
    private final InvoiceLineService invoiceLineService;

    /**
     * Creates the service. Spring injects the collaborating services.
     *
     * @param customerService    looks up the customer's billing address
     * @param trackService       looks up current track prices
     * @param invoiceService     saves the invoice
     * @param invoiceLineService saves each invoice line
     */
    PurchaseService(CustomerService customerService, TrackService trackService,
                    InvoiceService invoiceService, InvoiceLineService invoiceLineService) {
        this.customerService = customerService;
        this.trackService = trackService;
        this.invoiceService = invoiceService;
        this.invoiceLineService = invoiceLineService;
    }

    /**
     * Validates and records a complete purchase in one transaction.
     *
     * <p>Prices come from each track's current catalog price, never from the
     * client. The invoice total is the sum of every line's unit price multiplied
     * by its quantity, calculated with {@link BigDecimal}. If any step throws a
     * runtime exception, including after the invoice or some lines have been
     * inserted, the whole transaction is rolled back.</p>
     *
     * @param request the customer and the items being purchased
     * @return the saved invoice and its lines
     * @throws InvalidPurchaseException  if the same track is listed more than once
     * @throws PurchaseNotFoundException if the customer or any track does not exist
     */
    @Transactional
    PurchaseResponse purchase(PurchaseRequest request) {
        // 1. Each track may appear only once, so each InvoiceLine matches one requested item.
        List<Integer> trackIds = request.items().stream()
                .map(PurchaseItemRequest::trackId)
                .toList();
        Set<Integer> uniqueTrackIds = new HashSet<>(trackIds);
        if (uniqueTrackIds.size() != trackIds.size()) {
            throw new InvalidPurchaseException("Each trackId may appear only once in a purchase.");
        }

        // 2. The customer must exist; their address becomes the billing address.
        BillingAddress billing = customerService.findBillingAddress(request.customerId())
                .orElseThrow(() -> new PurchaseNotFoundException(
                        "Customer " + request.customerId() + " was not found."));

        // 3. Every track must exist. One query loads all of their current prices.
        Map<Integer, TrackPrice> prices = trackService.findPrices(uniqueTrackIds);
        List<Integer> missingTrackIds = trackIds.stream()
                .filter(trackId -> !prices.containsKey(trackId))
                .toList();
        if (!missingTrackIds.isEmpty()) {
            throw new PurchaseNotFoundException("Tracks not found: " + missingTrackIds);
        }

        // 4. Calculate the total from server-side prices only.
        BigDecimal total = request.items().stream()
                .map(item -> extendedPrice(prices.get(item.trackId()).unitPrice(), item.quantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 5. Save the invoice, then one line per item. All inserts join this transaction.
        LocalDateTime invoiceDate = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Integer invoiceId = invoiceService.createForPurchase(
                request.customerId(), invoiceDate, billing, total);

        List<PurchaseLineResponse> lines = new ArrayList<>();
        for (PurchaseItemRequest item : request.items()) {
            TrackPrice track = prices.get(item.trackId());
            Integer invoiceLineId = invoiceLineService.createForPurchase(
                    invoiceId, track.trackId(), track.unitPrice(), item.quantity());
            lines.add(new PurchaseLineResponse(
                    invoiceLineId,
                    track.trackId(),
                    track.name(),
                    track.unitPrice(),
                    item.quantity(),
                    extendedPrice(track.unitPrice(), item.quantity())));
        }

        return new PurchaseResponse(invoiceId, request.customerId(), invoiceDate,
                billing.city(), billing.country(), total, lines);
    }

    // unitPrice x quantity, kept as BigDecimal so no rounding error is introduced.
    private static BigDecimal extendedPrice(BigDecimal unitPrice, Integer quantity) {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
