package com.zjgsu.scy.registration;
import com.zjgsu.scy.registration.client.*;
import com.zjgsu.scy.registration.dto.RegistrationDtos.Create;
import com.zjgsu.scy.registration.exception.ApiException;
import com.zjgsu.scy.registration.repository.RegistrationRepository;
import com.zjgsu.scy.registration.service.RegistrationService;
import feign.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@SpringBootTest
class RegistrationServiceTest {
    @Autowired RegistrationService service;
    @Autowired RegistrationRepository repo;
    @MockitoBean MemberClient members;
    @MockitoBean ActivityClient activities;
    @BeforeEach void prepare() { repo.deleteAll(); }
    void member() { when(members.get(1L)).thenReturn(ResponseEntity.ok(new MemberClient.MemberView(1L,true))); }
    void reserve() { when(activities.reserve(eq(2L),any())).thenReturn(ResponseEntity.ok(new ActivityClient.ReservationView(3L,2L))); }
    FeignException error(int status) {
        var req = Request.create(Request.HttpMethod.POST,"http://activity-service/api",Map.of(),new byte[0],StandardCharsets.UTF_8,null);
        return FeignException.errorStatus("reserve",Response.builder().request(req).status(status).reason("test").headers(Map.of()).build());
    }
    @Test void normalFlowUsesStableBusinessKey() {
        member();reserve();assertEquals(3L,service.create(new Create(1L,2L)).reservationId());
        assertEquals(1,repo.count());verify(activities).reserve(2L,new ActivityClient.Reserve("2:1"));
    }
    @Test void duplicateNeverRepeatsRemoteWrite() {
        member();reserve();service.create(new Create(1L,2L));
        assertEquals(409,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);
        verify(activities,times(1)).reserve(eq(2L),any());assertEquals(1,repo.count());
    }
    @Test void missingMemberDoesNotReserveOrSave() {
        when(members.get(1L)).thenThrow(error(404));
        assertEquals(404,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);
        verifyNoInteractions(activities);assertEquals(0,repo.count());
    }
    @Test void inactiveMemberDoesNotReserve() {
        when(members.get(1L)).thenReturn(ResponseEntity.ok(new MemberClient.MemberView(1L,false)));
        assertEquals(409,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);
        verifyNoInteractions(activities);assertEquals(0,repo.count());
    }
    @Test void memberDownReturns503WithoutSaving() {
        when(members.get(1L)).thenThrow(error(503));
        assertEquals(503,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);
        verifyNoInteractions(activities);assertEquals(0,repo.count());
    }
    @Test void fullActivityReturns409WithoutSaving() {
        member();when(activities.reserve(eq(2L),any())).thenThrow(error(409));
        assertEquals(409,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);
        assertEquals(0,repo.count());
    }
    @Test void missingActivityReturns404WithoutSaving() {
        member();when(activities.reserve(eq(2L),any())).thenThrow(error(404));
        assertEquals(404,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);
        assertEquals(0,repo.count());
    }
    @Test void uncertainRemoteWriteIsNotReportedAsSuccessOrRetried() {
        member();when(activities.reserve(eq(2L),any())).thenThrow(error(504));
        var ex=assertThrows(ApiException.class,()->service.create(new Create(1L,2L)));
        assertEquals(503,ex.status);assertTrue(ex.getMessage().contains("结果可能未知"));
        verify(activities,times(1)).reserve(eq(2L),any());assertEquals(0,repo.count());
    }
    @Test void invalidReservationDoesNotSave() {
        member();when(activities.reserve(eq(2L),any())).thenReturn(ResponseEntity.ok(new ActivityClient.ReservationView(3L,99L)));
        assertEquals(503,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);
        assertEquals(0,repo.count());
    }
}
