package ma.dentalPro.service.invoice.impl;

import ma.dentalPro.domain.enums.InvoiceStatus;
import ma.dentalPro.domain.invoice.Invoice;
import ma.dentalPro.domain.invoice.InvoicePdfData;
import ma.dentalPro.repository.api.invoice.InvoiceRepo;
import ma.dentalPro.shared.RepositoryException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory InvoiceRepo: assigns ids and numbers like the real one, records
 * what it receives, and can be told to fail.
 */
public class FakeInvoiceRepo implements InvoiceRepo {

    public final Map<Long, Invoice> invoices = new LinkedHashMap<>();

    private long nextId = 1;

    public int saveCalls;
    public int markValidatedCalls;
    public Long lastPatientId;
    public String lastNumber;
    public LocalDate lastStart;
    public LocalDate lastEnd;
    public LocalDateTime lastValidatedAt;

    /** When true, save throws a RepositoryException. */
    public boolean failOnSave;

    /** When true, markValidated reports that no row was changed. */
    public boolean refuseMarkValidated;

    public List<Invoice> listResult = new ArrayList<>();

    /** Adds an invoice as if it already existed in the database. */
    public FakeInvoiceRepo add(Invoice invoice) {
        invoices.put(invoice.getId(), invoice);
        return this;
    }

    @Override
    public Optional<Invoice> findById(Long id) {
        return Optional.ofNullable(invoices.get(id));
    }

    @Override
    public Optional<Invoice> findByIdForUpdate(Long id) {
        return findById(id);
    }

    @Override
    public Optional<Invoice> findByNumber(String number) {
        lastNumber = number;

        return invoices.values().stream()
                .filter(i -> number.equals(i.getNumber()))
                .findFirst();
    }

    @Override
    public Optional<Invoice> findByConsultationId(Long consultationId) {
        return invoices.values().stream()
                .filter(i -> consultationId.equals(i.getConsultationId()))
                .findFirst();
    }

    @Override
    public List<Invoice> findAll() {
        return new ArrayList<>(invoices.values());
    }

    @Override
    public List<Invoice> findByDateRange(LocalDate start, LocalDate end) {
        lastStart = start;
        lastEnd = end;
        return listResult;
    }

    @Override
    public List<Invoice> findByPatientId(Long patientId) {
        lastPatientId = patientId;
        return listResult;
    }

    @Override
    public Invoice save(Invoice invoice) {
        saveCalls++;

        if (failOnSave) {
            throw new RepositoryException("boom");
        }

        long id = nextId++;
        invoice.setId(id);
        invoice.setNumber(String.format(
                "INV-%d-%06d", invoice.getInvoiceDate().getYear(), id));

        long lineId = 1;
        for (var line : invoice.getLines()) {
            line.setId(lineId++);
            line.setInvoiceId(id);
        }

        invoices.put(id, invoice);
        return invoice;
    }

    @Override
    public InvoicePdfData findInvoicePdfData(Long invoiceId) {
        // TODO Auto-generated method stub
        return null;
    }

    @Override
    public boolean markValidated(Long invoiceId, LocalDateTime validatedAt) {
        markValidatedCalls++;

        if (refuseMarkValidated) {
            return false;
        }

        var invoice = invoices.get(invoiceId);

        if (invoice == null || !invoice.isDraft()) {
            return false;
        }

        lastValidatedAt = validatedAt;
        invoice.setStatus(InvoiceStatus.VALIDATED);
        invoice.setValidatedAt(validatedAt);
        return true;
    }
}
