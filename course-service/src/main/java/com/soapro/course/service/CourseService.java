package com.soapro.course.service;

import com.soapro.course.dto.CourseDto;
import com.soapro.course.entity.Course;
import com.soapro.course.exception.CourseNotFoundException;
import com.soapro.course.exception.InsufficientSeatsException;
import com.soapro.course.repository.CourseRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CourseService {

    private final CourseRepository courseRepository;

    @Autowired
    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @PostConstruct
    public void initData() {
        if (courseRepository.count() == 0) {
            courseRepository.save(Course.builder()
                    .courseCode("CS101")
                    .title("Distributed Systems & Microservices")
                    .instructor("Dr. Alan Turing")
                    .totalSeats(30)
                    .availableSeats(30)
                    .price(new BigDecimal("299.99"))
                    .build());

            courseRepository.save(Course.builder()
                    .courseCode("CS102")
                    .title("Cloud Native Architecture")
                    .instructor("Prof. Grace Hopper")
                    .totalSeats(25)
                    .availableSeats(25)
                    .price(new BigDecimal("349.99"))
                    .build());

            courseRepository.save(Course.builder()
                    .courseCode("CS103")
                    .title("Database Management Systems")
                    .instructor("Dr. Edgar Codd")
                    .totalSeats(40)
                    .availableSeats(40)
                    .price(new BigDecimal("199.99"))
                    .build());
        }
    }

    public List<CourseDto> getAllCourses() {
        return courseRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public CourseDto getCourseById(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException("Course with ID " + id + " not found"));
        return mapToDto(course);
    }

    public CourseDto createCourse(CourseDto dto) {
        Course course = Course.builder()
                .courseCode(dto.getCourseCode())
                .title(dto.getTitle())
                .instructor(dto.getInstructor())
                .totalSeats(dto.getTotalSeats())
                .availableSeats(dto.getAvailableSeats() != null ? dto.getAvailableSeats() : dto.getTotalSeats())
                .price(dto.getPrice())
                .build();

        Course saved = courseRepository.save(course);
        return mapToDto(saved);
    }

    @Transactional
    public CourseDto deductSeat(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new CourseNotFoundException("Course with ID " + id + " not found"));

        if (course.getAvailableSeats() <= 0) {
            throw new InsufficientSeatsException("Course " + course.getCourseCode() + " is full. No available seats.");
        }

        course.setAvailableSeats(course.getAvailableSeats() - 1);
        Course updated = courseRepository.save(course);
        return mapToDto(updated);
    }

    private CourseDto mapToDto(Course course) {
        return CourseDto.builder()
                .id(course.getId())
                .courseCode(course.getCourseCode())
                .title(course.getTitle())
                .instructor(course.getInstructor())
                .totalSeats(course.getTotalSeats())
                .availableSeats(course.getAvailableSeats())
                .price(course.getPrice())
                .build();
    }
}
