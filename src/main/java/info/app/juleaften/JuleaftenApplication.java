package info.app.juleaften;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class JuleaftenApplication {

	static void main(String[] args) {
		SpringApplication.run(JuleaftenApplication.class, args);
	}

}
