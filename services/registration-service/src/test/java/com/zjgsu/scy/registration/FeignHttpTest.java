package com.zjgsu.scy.registration;
import com.sun.net.httpserver.HttpServer;
import com.zjgsu.scy.registration.client.*;
import feign.FeignException;
import java.net.InetSocketAddress;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
class FeignHttpTest {
    static final AtomicInteger writes = new AtomicInteger();
    static final ExecutorService pool = Executors.newCachedThreadPool();
    static HttpServer server(String name) {
        try {
            var s=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
            s.setExecutor(pool);
            s.createContext("/api/members/",e->{
                byte[] body="{\"id\":1,\"active\":true}".getBytes();
                e.getResponseHeaders().set("Content-Type","application/json");
                e.getResponseHeaders().set("X-Instance-Id",name);
                e.sendResponseHeaders(200,body.length);e.getResponseBody().write(body);e.close();
            });
            s.createContext("/api/activities/2/reservations",e->{
                writes.incrementAndGet();e.getRequestBody().readAllBytes();
                try {Thread.sleep(700);} catch(InterruptedException ex) {Thread.currentThread().interrupt();}
                try {e.sendResponseHeaders(204,-1);} finally {e.close();}
            });s.start();return s;
        }catch(Exception e){throw new RuntimeException(e);}
    }
    static final HttpServer a=server("member-a"), b=server("member-b");
    @DynamicPropertySource static void props(DynamicPropertyRegistry p) {
        p.add("spring.cloud.discovery.client.simple.instances.member-service[0].uri",()->"http://127.0.0.1:"+a.getAddress().getPort());
        p.add("spring.cloud.discovery.client.simple.instances.member-service[1].uri",()->"http://127.0.0.1:"+b.getAddress().getPort());
        p.add("spring.cloud.discovery.client.simple.instances.activity-service[0].uri",()->"http://127.0.0.1:"+a.getAddress().getPort());
        p.add("spring.cloud.openfeign.client.config.default.readTimeout",()->150);
        p.add("spring.cloud.loadbalancer.retry.enabled",()->false);
    }
    @Autowired MemberClient members;
    @Autowired ActivityClient activities;
    @AfterAll static void close(){a.stop(0);b.stop(0);pool.shutdownNow();}
    @Test void realFeignHttpCallsReachBothLoadBalancedInstances() {
        Set<String> seen=new HashSet<>();
        for(int i=0;i<8;i++) seen.add(members.get(1L).getHeaders().getFirst("X-Instance-Id"));
        assertEquals(Set.of("member-a","member-b"),seen);
    }
    @Test void committedRemoteWriteCanTimeOutAndMustNotBeRetried() {
        writes.set(0);
        assertThrows(FeignException.class,()->activities.reserve(2L,new ActivityClient.Reserve("2:1")));
        assertEquals(1,writes.get(),"one HTTP write despite lost/late response");
    }
}
