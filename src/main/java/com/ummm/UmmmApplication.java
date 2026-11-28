package com.ummm;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
/** Entry point: one Spring Boot app, five developer packages (dev1..dev5), each with feature modules. */
@SpringBootApplication
@EnableScheduling
public class UmmmApplication { public static void main(String[] a){ SpringApplication.run(UmmmApplication.class,a);} }
