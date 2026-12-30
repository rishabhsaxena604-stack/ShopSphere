package com.shopsphere.auth;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication(scanBasePackages={"com.shopsphere.auth","com.shopsphere.common"})
@EnableScheduling
public class Application { public static void main(String[] args){SpringApplication.run(Application.class,args);} }
