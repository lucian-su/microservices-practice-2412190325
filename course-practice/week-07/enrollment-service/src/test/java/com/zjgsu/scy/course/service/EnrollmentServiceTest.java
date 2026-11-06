package com.zjgsu.scy.course.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import com.zjgsu.scy.course.model.Enrollment;
import com.zjgsu.scy.course.repository.EnrollmentRepository;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@SpringBootTest
class EnrollmentServiceTest {

  @Autowired EnrollmentService enrollments;
  @Autowired EnrollmentRepository repository;
  @Autowired RestTemplate restTemplate;
  @MockitoBean DiscoveryClient discovery;
  MockRestServiceServer remote;

  @BeforeEach
  void prepare() {
    repository.deleteAll();
    remote = MockRestServiceServer.bindTo(restTemplate).build();
    when(discovery.getInstances("user-service")).thenReturn(List.of(
        new DefaultServiceInstance("u1", "user-service", "user-service", 8081, false)));
    when(discovery.getInstances("catalog-service")).thenReturn(List.of(
        new DefaultServiceInstance("c1", "catalog-service", "catalog-service", 8082, false)));
  }

  @Test
  void enrollsThroughHttpAndRejectsDuplicateBeforeAnotherRemoteWrite() {
    expectStudent();
    remote.expect(requestTo(seatUrl())).andExpect(method(HttpMethod.POST))
        .andRespond(withNoContent());
    Enrollment record = enrollments.enroll("S1", "C1");
    assertTrue(repository.existsById(record.getId()));
    assertThrows(IllegalStateException.class, () -> enrollments.enroll("S1", "C1"));
    assertEquals(1, repository.count());
    remote.verify();
  }

  @Test
  void missingStudentDoesNotOccupyASeat() {
    remote.expect(requestTo("http://user-service:8081/api/students/S1"))
        .andRespond(withResourceNotFound());
    assertThrows(HttpClientErrorException.NotFound.class, () -> enrollments.enroll("S1", "C1"));
    assertEquals(0, repository.count());
    remote.verify();
  }

  @Test
  void fullCourseDoesNotCreateEnrollment() {
    expectStudent();
    remote.expect(requestTo(seatUrl())).andExpect(method(HttpMethod.POST))
        .andRespond(withStatus(HttpStatus.CONFLICT));
    assertThrows(HttpClientErrorException.Conflict.class, () -> enrollments.enroll("S1", "C1"));
    assertEquals(0, repository.count());
    remote.verify();
  }

  @Test
  void withdrawsByReleasingRemoteSeatThenRemovingLocalRecord() {
    Enrollment record = repository.save(new Enrollment("S1", "C1"));
    remote.expect(requestTo(seatUrl())).andExpect(method(HttpMethod.DELETE))
        .andRespond(withNoContent());
    enrollments.withdraw(record.getId());
    assertFalse(repository.existsById(record.getId()));
    remote.verify();
  }

  @Test
  void remoteSeatCanBeOccupiedEvenWhenTheCallerTimesOut() {
    AtomicInteger occupied = new AtomicInteger();
    expectStudent();
    remote.expect(requestTo(seatUrl())).andExpect(method(HttpMethod.POST))
        .andRespond(request -> {
          occupied.incrementAndGet();
          throw new SocketTimeoutException("Response lost after seat was occupied");
        });
    assertThrows(ResourceAccessException.class, () -> enrollments.enroll("S1", "C1"));
    assertEquals(0, repository.count());
    assertEquals(1, occupied.get());
    remote.verify();
  }

  @Test
  void queryingLocalRecordsDoesNotCallOtherServices() {
    repository.save(new Enrollment("S1", "C1"));
    assertEquals(1, enrollments.findByStudentId("S1").size());
    remote.verify();
  }

  @Test
  void noStudentInstancesDoesNotCreateEnrollment() {
    when(discovery.getInstances("user-service")).thenReturn(List.of());
    assertThrows(ResourceAccessException.class, () -> enrollments.enroll("S1", "C1"));
    assertEquals(0, repository.count());
    remote.verify();
  }

  @Test
  void noCatalogInstancesDoesNotCreateEnrollment() {
    when(discovery.getInstances("catalog-service")).thenReturn(List.of());
    expectStudent();
    assertThrows(ResourceAccessException.class, () -> enrollments.enroll("S1", "C1"));
    assertEquals(0, repository.count());
    remote.verify();
  }

  @Test
  void noCatalogInstancesDoesNotDeleteLocalEnrollment() {
    Enrollment record = repository.save(new Enrollment("S1", "C1"));
    when(discovery.getInstances("catalog-service")).thenReturn(List.of());
    assertThrows(ResourceAccessException.class, () -> enrollments.withdraw(record.getId()));
    assertTrue(repository.existsById(record.getId()));
    remote.verify();
  }

  private void expectStudent() {
    remote.expect(requestTo("http://user-service:8081/api/students/S1"))
        .andRespond(withSuccess("{\"id\":\"S1\"}", MediaType.APPLICATION_JSON));
  }

  private String seatUrl() {
    return "http://catalog-service:8082/api/courses/C1/seats";
  }
}
