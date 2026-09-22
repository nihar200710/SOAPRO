package com.soapro.enrollment.service;

import com.soapro.enrollment.client.CourseClient;
import com.soapro.enrollment.dto.CourseDto;
import com.soapro.enrollment.dto.EnrollmentRequest;
import com.soapro.enrollment.dto.EnrollmentResponse;
import com.soapro.enrollment.entity.Enrollment;
import com.soapro.enrollment.exception.DuplicateEnrollmentException;
import com.soapro.enrollment.exception.EnrollmentNotFoundException;
import com.soapro.enrollment.repository.EnrollmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseClient courseClient;

    @Autowired
    public EnrollmentService(EnrollmentRepository enrollmentRepository, CourseClient courseClient) {
        this.enrollmentRepository = enrollmentRepository;
        this.courseClient = courseClient;
    }

    @Transactional
    public EnrollmentResponse createEnrollment(EnrollmentRequest request) {
        if (enrollmentRepository.existsByStudentIdAndCourseId(request.getStudentId(), request.getCourseId())) {
            throw new DuplicateEnrollmentException("Student " + request.getStudentId() + " is already enrolled in Course " + request.getCourseId());
        }

        // Inter-service call to Course Service to verify and deduct seat
        CourseDto course = courseClient.deductSeat(request.getCourseId());

        Enrollment enrollment = Enrollment.builder()
                .studentId(request.getStudentId())
                .courseId(request.getCourseId())
                .status("PENDING_PAYMENT")
                .build();

        Enrollment saved = enrollmentRepository.save(enrollment);

        return EnrollmentResponse.builder()
                .id(saved.getId())
                .studentId(saved.getStudentId())
                .courseId(saved.getCourseId())
                .courseCode(course.getCourseCode())
                .courseTitle(course.getTitle())
                .status(saved.getStatus())
                .createdAt(saved.getCreatedAt())
                .build();
    }

    public EnrollmentResponse getEnrollmentById(Long id) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new EnrollmentNotFoundException("Enrollment with ID " + id + " not found"));

        CourseDto course = null;
        try {
            course = courseClient.getCourseById(enrollment.getCourseId());
        } catch (Exception e) {
            // Fallback if course client query fails
        }

        return EnrollmentResponse.builder()
                .id(enrollment.getId())
                .studentId(enrollment.getStudentId())
                .courseId(enrollment.getCourseId())
                .courseCode(course != null ? course.getCourseCode() : "CS" + enrollment.getCourseId())
                .courseTitle(course != null ? course.getTitle() : "Course Details")
                .status(enrollment.getStatus())
                .createdAt(enrollment.getCreatedAt())
                .build();
    }

    @Transactional
    public EnrollmentResponse updateStatus(Long id, String status) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new EnrollmentNotFoundException("Enrollment with ID " + id + " not found"));

        enrollment.setStatus(status);
        Enrollment updated = enrollmentRepository.save(enrollment);

        return EnrollmentResponse.builder()
                .id(updated.getId())
                .studentId(updated.getStudentId())
                .courseId(updated.getCourseId())
                .status(updated.getStatus())
                .createdAt(updated.getCreatedAt())
                .build();
    }
}
