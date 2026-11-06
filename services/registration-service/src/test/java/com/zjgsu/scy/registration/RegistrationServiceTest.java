package com.zjgsu.scy.registration;

import com.zjgsu.scy.registration.dto.RegistrationDtos.Create;
import com.zjgsu.scy.registration.exception.ApiException;
import com.zjgsu.scy.registration.repository.RegistrationRepository;
import com.zjgsu.scy.registration.service.RegistrationService;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@SpringBootTest
class RegistrationServiceTest {

    @Autowired RegistrationService service;
    @Autowired RegistrationRepository repo;
    @Autowired RestTemplate http;
    @MockitoBean DiscoveryClient discovery;

    MockRestServiceServer remote;

    @BeforeEach
    void prepare() {
        repo.deleteAll();
        remote = MockRestServiceServer.bindTo(http).build();
        when(discovery.getInstances("member-service")).thenReturn(List.of(member("member-a")));
        when(discovery.getInstances("activity-service")).thenReturn(List.of(activity("activity-a")));
    }

    @AfterEach
    void verify() {
        remote.verify();
    }

    private DefaultServiceInstance member(String host) {
        return new DefaultServiceInstance("member-1", "member-service", host, 8091, false);
    }

    private DefaultServiceInstance activity(String host) {
        return new DefaultServiceInstance("activity-1", "activity-service", host, 8092, false);
    }

    private void expectMember(long id) {
        remote.expect(requestTo("http://member-a:8091/api/members/" + id))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        "{\"id\":" + id + ",\"active\":true}", MediaType.APPLICATION_JSON));
    }

    private void expectReservation(long memberId, long activityId, long reservationId, String host) {
        remote.expect(requestTo("http://" + host + ":8092/api/activities/" + activityId + "/reservations"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"requestKey\":\"" + activityId + ":" + memberId + "\"}"))
                .andRespond(withSuccess(
                        "{\"reservationId\":" + reservationId + ",\"activityId\":" + activityId + "}",
                        MediaType.APPLICATION_JSON));
    }

    @Test
    void registersAfterRemoteValidationUsingDiscoveredAddresses() {
        expectMember(1);
        expectReservation(1, 2, 3, "activity-a");

        var view = service.create(new Create(1L, 2L));

        assertEquals(3L, view.reservationId());
        assertEquals(1, repo.count());
    }

    @Test
    void missingMemberDoesNotWrite() {
        remote.expect(requestTo("http://member-a:8091/api/members/1"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertEquals(404, assertThrows(ApiException.class,
                () -> service.create(new Create(1L, 2L))).status);
        assertEquals(0, repo.count());
    }

    @Test
    void unavailableMemberDoesNotWrite() {
        remote.expect(requestTo("http://member-a:8091/api/members/1"))
                .andRespond(request -> { throw new IOException("connection refused"); });

        assertEquals(503, assertThrows(ApiException.class,
                () -> service.create(new Create(1L, 2L))).status);
        assertEquals(0, repo.count());
    }

    @Test
    void missingActivityDoesNotWrite() {
        expectMember(1);
        remote.expect(requestTo("http://activity-a:8092/api/activities/2/reservations"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertEquals(404, assertThrows(ApiException.class,
                () -> service.create(new Create(1L, 2L))).status);
        assertEquals(0, repo.count());
    }

    @Test
    void fullActivityDoesNotWrite() {
        expectMember(1);
        remote.expect(requestTo("http://activity-a:8092/api/activities/2/reservations"))
                .andRespond(withStatus(HttpStatus.CONFLICT));

        assertEquals(409, assertThrows(ApiException.class,
                () -> service.create(new Create(1L, 2L))).status);
        assertEquals(0, repo.count());
    }

    @Test
    void duplicateDoesNotCallRemoteAgain() {
        expectMember(1);
        expectReservation(1, 2, 3, "activity-a");
        service.create(new Create(1L, 2L));

        assertEquals(409, assertThrows(ApiException.class,
                () -> service.create(new Create(1L, 2L))).status);
        assertEquals(1, repo.count());
    }

    @Test
    void emptyMemberInstancesReturn503WithoutWriting() {
        when(discovery.getInstances("member-service")).thenReturn(List.of());

        assertEquals(503, assertThrows(ApiException.class,
                () -> service.create(new Create(1L, 2L))).status);
        assertEquals(0, repo.count());
    }

    @Test
    void emptyActivityInstancesReturn503WithoutWriting() {
        expectMember(1);
        when(discovery.getInstances("activity-service")).thenReturn(List.of());

        assertEquals(503, assertThrows(ApiException.class,
                () -> service.create(new Create(1L, 2L))).status);
        assertEquals(0, repo.count());
    }

    @Test
    void resolvesCurrentInstanceOnEveryBusinessOperation() {
        when(discovery.getInstances("member-service")).thenReturn(
                List.of(member("member-a")), List.of(member("member-b")));
        when(discovery.getInstances("activity-service")).thenReturn(
                List.of(activity("activity-a")), List.of(activity("activity-b")));

        expectMember(11);
        expectReservation(11, 21, 31, "activity-a");
        remote.expect(requestTo("http://member-b:8091/api/members/12"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":12,\"active\":true}", MediaType.APPLICATION_JSON));
        expectReservation(12, 22, 32, "activity-b");

        assertEquals(31L, service.create(new Create(11L, 21L)).reservationId());
        assertEquals(32L, service.create(new Create(12L, 22L)).reservationId());
        assertEquals(2, repo.count());
    }
}
