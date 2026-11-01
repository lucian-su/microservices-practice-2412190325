package com.zjgsu.scy.registration.client;
import com.zjgsu.scy.registration.exception.ApiException;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.*;
import java.util.Map;
@Component
public class BusinessClients {
    private final RestTemplate http; private final String memberUrl,activityUrl;
    public BusinessClients(RestTemplate http,@Value("${clients.member-url}") String m,@Value("${clients.activity-url}") String a){this.http=http;memberUrl=m;activityUrl=a;}
    public void checkMember(Long id){
        try{
            Map<?,?> result=http.getForObject(memberUrl+"/api/members/"+id,Map.class);
            if(result==null || !(result.get("id") instanceof Number n) || n.longValue()!=id.longValue() || !Boolean.TRUE.equals(result.get("active")))
                throw new ApiException(409,"成员信息无效或未激活");
        }catch(RestClientException e){throw translate(e,"成员服务");}
    }
    public Long reserve(Long member,Long activity){
        try{
            Map<?,?> result=http.postForObject(activityUrl+"/api/activities/"+activity+"/reservations",Map.of("requestKey",activity+":"+member),Map.class);
            if(result==null || !(result.get("reservationId") instanceof Number n) || !(result.get("activityId") instanceof Number a) || a.longValue()!=activity.longValue())
                throw new ApiException(503,"活动服务返回无效预留结果");
            return n.longValue();
        }catch(RestClientException e){throw translate(e,"活动服务");}
    }
    private ApiException translate(RestClientException e,String service){
        if(e instanceof HttpClientErrorException h){
            if(h.getStatusCode().value()==404) return new ApiException(404,service+"中的资源不存在");
            if(h.getStatusCode().value()==409) return new ApiException(409,service+"拒绝操作：名额已满或业务冲突");
        }
        return new ApiException(503,service+"不可用或请求超时，未新增本地报名");
    }
}
