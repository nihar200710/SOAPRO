package com.soapro.payment.service;

import com.soapro.payment.client.EnrollmentClient;
import com.soapro.payment.dto.EnrollmentDto;
import com.soapro.payment.dto.PaymentRequest;
import com.soapro.payment.dto.PaymentResponse;
import com.soapro.payment.entity.Payment;
import com.soapro.payment.exception.DuplicatePaymentException;
import com.soapro.payment.exception.InvalidPaymentException;
import com.soapro.payment.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final EnrollmentClient enrollmentClient;

    @Autowired
    public PaymentService(PaymentRepository paymentRepository, EnrollmentClient enrollmentClient) {
        this.paymentRepository = paymentRepository;
        this.enrollmentClient = enrollmentClient;
    }

    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        if (paymentRepository.existsByEnrollmentId(request.getEnrollmentId())) {
            throw new DuplicatePaymentException("Payment already processed for enrollment ID " + request.getEnrollmentId());
        }

        // Inter-service call to Enrollment Service to fetch and verify enrollment
        EnrollmentDto enrollment = enrollmentClient.getEnrollmentById(request.getEnrollmentId());
        if (enrollment == null) {
            throw new InvalidPaymentException("Enrollment ID " + request.getEnrollmentId() + " not found");
        }

        if ("COMPLETED".equalsIgnoreCase(enrollment.getStatus())) {
            throw new DuplicatePaymentException("Enrollment ID " + request.getEnrollmentId() + " is already paid and completed");
        }

        String transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Payment payment = Payment.builder()
                .enrollmentId(request.getEnrollmentId())
                .amount(request.getAmount())
                .paymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : "CREDIT_CARD")
                .transactionId(transactionId)
                .status("SUCCESS")
                .build();

        Payment saved = paymentRepository.save(payment);

        // Inter-service call to Enrollment Service to update enrollment status to COMPLETED
        enrollmentClient.updateStatus(request.getEnrollmentId(), "COMPLETED");

        return PaymentResponse.builder()
                .id(saved.getId())
                .enrollmentId(saved.getEnrollmentId())
                .amount(saved.getAmount())
                .paymentMethod(saved.getPaymentMethod())
                .transactionId(saved.getTransactionId())
                .status(saved.getStatus())
                .paymentDate(saved.getPaymentDate())
                .message("Payment processed successfully. Enrollment status updated to COMPLETED.")
                .build();
    }

    public PaymentResponse getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new InvalidPaymentException("Payment ID " + id + " not found"));

        return PaymentResponse.builder()
                .id(payment.getId())
                .enrollmentId(payment.getEnrollmentId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .transactionId(payment.getTransactionId())
                .status(payment.getStatus())
                .paymentDate(payment.getPaymentDate())
                .message("Payment details retrieved successfully")
                .build();
    }
}
