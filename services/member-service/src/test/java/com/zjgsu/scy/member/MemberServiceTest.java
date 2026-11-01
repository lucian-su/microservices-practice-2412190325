package com.zjgsu.scy.member;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import com.zjgsu.scy.member.service.MemberService;
import com.zjgsu.scy.member.repository.MemberRepository;
import com.zjgsu.scy.member.dto.MemberDtos.Create;
import com.zjgsu.scy.member.exception.ApiException;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
class MemberServiceTest {
    @Autowired MemberService service; @Autowired MemberRepository repo;
    @BeforeEach void clean(){repo.deleteAll();}
    @Test void createsAndReadsOwnData(){var m=service.create(new Create("2412190325","施晨煜"));assertEquals("施晨煜",service.get(m.id()).name());assertEquals(1,repo.count());}
    @Test void rejectsDuplicateMemberNumber(){service.create(new Create("test1","A"));assertEquals(409,assertThrows(ApiException.class,()->service.create(new Create("test1","B"))).status);assertEquals(1,repo.count());}
    @Test void reportsMissingMember(){assertEquals(404,assertThrows(ApiException.class,()->service.get(Long.MAX_VALUE)).status);}
}
