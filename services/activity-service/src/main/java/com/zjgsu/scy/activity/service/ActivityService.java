package com.zjgsu.scy.activity.service;
import com.zjgsu.scy.activity.dto.ActivityDtos.*;
import com.zjgsu.scy.activity.model.*;
import com.zjgsu.scy.activity.repository.*;
import com.zjgsu.scy.activity.exception.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
@Service
public class ActivityService {
    private final ActivityRepository activities; private final ReservationRepository reservations;
    public ActivityService(ActivityRepository a,ReservationRepository r){activities=a;reservations=r;}
    @Transactional public View create(Create c){return View.from(activities.saveAndFlush(new Activity(c.name(),c.location(),c.startsAt(),c.capacity())));}
    public View get(Long id){return View.from(activities.findById(id).orElseThrow(()->new ApiException(404,"活动不存在")));}
    public List<View> list(){return activities.findAll().stream().map(View::from).toList();}
    @Transactional public ReservationView reserve(Long id,Reserve input){
        Activity a=activities.lockById(id).orElseThrow(()->new ApiException(404,"活动不存在"));
        var old=reservations.findByActivityIdAndRequestKey(id,input.requestKey());
        if(old.isPresent()) return new ReservationView(old.get().getId(),id);
        if(!a.getStartsAt().isAfter(LocalDateTime.now())) throw new ApiException(409,"活动已开始");
        if(a.getReserved()>=a.getCapacity()) throw new ApiException(409,"活动名额已满");
        a.reserve();
        Reservation r=reservations.saveAndFlush(new Reservation(a,input.requestKey()));
        return new ReservationView(r.getId(),id);
    }
}
