package com.zjgsu.scy.registration;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.RestTemplate;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import com.zjgsu.scy.registration.service.RegistrationService;
import com.zjgsu.scy.registration.repository.RegistrationRepository;
import com.zjgsu.scy.registration.dto.RegistrationDtos.Create;
import com.zjgsu.scy.registration.exception.ApiException;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
@SpringBootTest
class RegistrationServiceTest {
    @Autowired RegistrationService service; @Autowired RegistrationRepository repo; @Autowired RestTemplate http;
    MockRestServiceServer remote;
    @BeforeEach void prepare(){repo.deleteAll();remote=MockRestServiceServer.bindTo(http).build();}
    @AfterEach void verify(){remote.verify();}
    void member(){remote.expect(requestTo("http://member.test/api/members/1")).andExpect(method(HttpMethod.GET)).andRespond(withSuccess("{\"id\":1,\"active\":true}",MediaType.APPLICATION_JSON));}
    void reserve(){remote.expect(requestTo("http://activity.test/api/activities/2/reservations")).andExpect(method(HttpMethod.POST)).andExpect(content().json("{\"requestKey\":\"2:1\"}")).andRespond(withSuccess("{\"reservationId\":3,\"activityId\":2}",MediaType.APPLICATION_JSON));}
    @Test void registersAfterRemoteValidation(){member();reserve();var v=service.create(new Create(1L,2L));assertEquals(3L,v.reservationId());assertEquals(1,repo.count());}
    @Test void missingMemberDoesNotWrite(){remote.expect(requestTo("http://member.test/api/members/1")).andRespond(withStatus(HttpStatus.NOT_FOUND));assertEquals(404,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);assertEquals(0,repo.count());}
    @Test void unavailableMemberDoesNotWrite(){remote.expect(requestTo("http://member.test/api/members/1")).andRespond(request->{throw new IOException("connection refused");});assertEquals(503,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);assertEquals(0,repo.count());}
    @Test void missingActivityDoesNotWrite(){member();remote.expect(requestTo("http://activity.test/api/activities/2/reservations")).andRespond(withStatus(HttpStatus.NOT_FOUND));assertEquals(404,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);assertEquals(0,repo.count());}
    @Test void fullActivityDoesNotWrite(){member();remote.expect(requestTo("http://activity.test/api/activities/2/reservations")).andRespond(withStatus(HttpStatus.CONFLICT));assertEquals(409,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);assertEquals(0,repo.count());}
    @Test void duplicateDoesNotCallRemoteAgain(){member();reserve();service.create(new Create(1L,2L));assertEquals(409,assertThrows(ApiException.class,()->service.create(new Create(1L,2L))).status);assertEquals(1,repo.count());}
}
