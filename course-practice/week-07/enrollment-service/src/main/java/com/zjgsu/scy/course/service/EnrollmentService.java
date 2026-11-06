package com.zjgsu.scy.course.service;

import com.zjgsu.scy.course.exception.ResourceNotFoundException;
import com.zjgsu.scy.course.model.Enrollment;
import com.zjgsu.scy.course.repository.EnrollmentRepository;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Service
@Transactional
public class EnrollmentService {

  private final EnrollmentRepository enrollmentRepository;
  private final RestTemplate restTemplate;
  private final ServiceLocator services;

  public EnrollmentService(EnrollmentRepository enrollmentRepository, RestTemplate restTemplate,
      ServiceLocator services) {
    this.enrollmentRepository = enrollmentRepository;
    this.restTemplate = restTemplate;
    this.services = services;
  }

  public Enrollment enroll(String studentId, String courseId) {
    if (enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId)) {
      throw new IllegalStateException("学生已经选择该课程");
    }
    Map<?, ?> student = restTemplate.getForObject(
        services.baseUrl("user-service") + "/api/students/{id}", Map.class, studentId);
    if (student == null || !studentId.equals(student.get("id"))) {
      throw new ResourceAccessException("学生服务返回无效响应");
    }
    restTemplate.postForObject(services.baseUrl("catalog-service") + "/api/courses/{id}/seats",
        null, Void.class, courseId);
    return enrollmentRepository.save(new Enrollment(studentId, courseId));
  }

  public void withdraw(String enrollmentId) {
    Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
        .orElseThrow(() -> new ResourceNotFoundException("选课记录不存在: " + enrollmentId));
    restTemplate.delete(services.baseUrl("catalog-service") + "/api/courses/{id}/seats",
        enrollment.getCourseId());
    enrollmentRepository.deleteById(enrollmentId);
  }

  public List<Enrollment> findByStudentId(String studentId) {
    return enrollmentRepository.findByStudentId(studentId);
  }

  public List<Enrollment> findByCourseId(String courseId) {
    return enrollmentRepository.findByCourseId(courseId);
  }
}
