package com.zjgsu.scy.activity;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import com.zjgsu.scy.activity.service.ActivityService;
import com.zjgsu.scy.activity.repository.*;
import com.zjgsu.scy.activity.dto.ActivityDtos.*;
import com.zjgsu.scy.activity.exception.ApiException;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
class ActivityServiceTest {
    @Autowired ActivityService service; @Autowired ActivityRepository activities; @Autowired ReservationRepository reservations;
    @BeforeEach void clean(){reservations.deleteAll();activities.deleteAll();}
    Long create(){return service.create(new Create("桌游","活动中心",LocalDateTime.now().plusDays(7),1)).id();}
    @Test void capacityAndIdempotency(){Long id=create();var one=service.reserve(id,new Reserve("1:1"));var retry=service.reserve(id,new Reserve("1:1"));assertEquals(one,retry);assertEquals(1,service.get(id).reserved());assertEquals(409,assertThrows(ApiException.class,()->service.reserve(id,new Reserve("1:2"))).status);assertEquals(1,reservations.count());}
    @Test void missingActivityDoesNotReserve(){assertEquals(404,assertThrows(ApiException.class,()->service.reserve(Long.MAX_VALUE,new Reserve("missing"))).status);assertEquals(0,reservations.count());}
}
