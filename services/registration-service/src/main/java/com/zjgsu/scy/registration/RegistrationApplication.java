package com.zjgsu.scy.registration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@org.springframework.cloud.openfeign.EnableFeignClients
@SpringBootApplication
public class RegistrationApplication {
    public static void main(String[] args) { SpringApplication.run(RegistrationApplication.class,args); }
}
