package et.bunnabank.customer360;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class Customer360Application {

    public static void main(String[] args) {
        SpringApplication.run(Customer360Application.class, args);
    }
}
