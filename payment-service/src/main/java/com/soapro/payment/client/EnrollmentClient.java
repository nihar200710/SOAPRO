package com.soapro.payment.client;

import com.soapro.payment.dto.EnrollmentDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "enrollment-service")
public interface EnrollmentClient {

    @GetMapping("/api/enrollments/{id}")
    EnrollmentDto getEnrollmentById(@PathVariable("id") Long id);

    @PutMapping("/api/enrollments/{id}/status")
    EnrollmentDto updateStatus(@PathVariable("id") Long id, @RequestParam("status") String status);
}
