package com.zjgsu.scy.registration.client;
import com.zjgsu.scy.registration.exception.ApiException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
@Component
public class BusinessClients {
    private static final Logger log = LoggerFactory.getLogger(BusinessClients.class);
    private final MemberClient members;
    private final ActivityClient activities;
    public BusinessClients(MemberClient members, ActivityClient activities) {
        this.members = members; this.activities = activities;
    }
    public void checkMember(Long id) {
        try {
            var response = members.get(id);
            var member = response.getBody();
            log.info("FEIGN member-service member={} instance={} trace={}", id,
                response.getHeaders().getFirst("X-Instance-Id"), response.getHeaders().getFirst("X-Request-Id"));
            if (member == null || !id.equals(member.id()) || !member.active())
                throw new ApiException(409, "成员信息无效或未激活");
        } catch (FeignException e) { throw translate(e, "成员服务", false); }
    }
    public Long reserve(Long member, Long activity) {
        try {
            var response = activities.reserve(activity, new ActivityClient.Reserve(activity + ":" + member));
            var result = response.getBody();
            log.info("FEIGN activity-service activity={} instance={} trace={}", activity,
                response.getHeaders().getFirst("X-Instance-Id"), response.getHeaders().getFirst("X-Request-Id"));
            if (result == null || result.reservationId() == null || !activity.equals(result.activityId()))
                throw new ApiException(503, "活动服务返回无效结果；远端写入结果可能未知，请使用同一业务键核对");
            return result.reservationId();
        } catch (FeignException e) { throw translate(e, "活动服务", true); }
    }
    private ApiException translate(FeignException e, String service, boolean write) {
        if (e.status() == 404) return new ApiException(404, service + "中的资源不存在");
        if (e.status() == 409) return new ApiException(409, service + "拒绝操作：名额已满或业务冲突");
        log.warn("FEIGN failure service={} status={} write={}", service, e.status(), write);
        return new ApiException(503, service + "不可用或请求超时，未新增本地报名"
            + (write ? "；远端写入结果可能未知，请使用同一业务键核对，勿更换业务键盲目重试" : ""));
    }
}
