package tn.bureauemploi.trainingservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * MS4 - Training Service (port 8084, database training_db).
 * Trainers, trainings (catalogue), sessions, enrollments and certificates.
 */
@SpringBootApplication
public class TrainingServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(TrainingServiceApplication.class, args);
	}
}
