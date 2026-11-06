package com.zjgsu.scy.registration.client;

import com.zjgsu.scy.registration.exception.ApiException;
import java.util.List;
import java.util.Map;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class BusinessClients {

    private final DiscoveryClient discovery;
    private final RestTemplate http;

    public BusinessClients(DiscoveryClient discovery, RestTemplate http) {
        this.discovery = discovery;
        this.http = http;
    }

    public void checkMember(Long id) {
        String memberUrl = baseUrl("member-service", "成员服务");
        try {
            Map<?, ?> result = http.getForObject(
                    memberUrl + "/api/members/{id}", Map.class, id);
            if (result == null
                    || !(result.get("id") instanceof Number memberId)
                    || memberId.longValue() != id.longValue()
                    || !Boolean.TRUE.equals(result.get("active"))) {
                throw new ApiException(409, "成员信息无效或未激活");
            }
        } catch (RestClientException e) {
            throw translate(e, "成员服务");
        }
    }

    public Long reserve(Long member, Long activity) {
        String activityUrl = baseUrl("activity-service", "活动服务");
        try {
            Map<?, ?> result = http.postForObject(
                    activityUrl + "/api/activities/{id}/reservations",
                    Map.of("requestKey", activity + ":" + member),
                    Map.class,
                    activity);
            if (result == null
                    || !(result.get("reservationId") instanceof Number reservationId)
                    || !(result.get("activityId") instanceof Number activityId)
                    || activityId.longValue() != activity.longValue()) {
                throw new ApiException(503, "活动服务返回无效预留结果");
            }
            return reservationId.longValue();
        } catch (RestClientException e) {
            throw translate(e, "活动服务");
        }
    }

    private String baseUrl(String serviceName, String displayName) {
        List<ServiceInstance> instances = discovery.getInstances(serviceName);
        if (instances == null || instances.isEmpty()) {
            throw new ApiException(503, displayName + "暂无可用实例");
        }
        // 本周只取一个实例演示动态寻址，不实现负载均衡或自动重试。
        return instances.getFirst().getUri().toString();
    }

    private ApiException translate(RestClientException e, String service) {
        if (e instanceof HttpClientErrorException h) {
            if (h.getStatusCode().value() == 404) {
                return new ApiException(404, service + "中的资源不存在");
            }
            if (h.getStatusCode().value() == 409) {
                return new ApiException(409, service + "拒绝操作：名额已满或业务冲突");
            }
        }
        return new ApiException(503, service + "不可用或请求超时，未新增本地报名");
    }
}
