package tn.bureauemploi.jobservice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import tn.bureauemploi.jobservice.repository.JobCategoryRepository;

@SpringBootTest
class JobServiceApplicationTests {
	@Autowired
	private JobCategoryRepository categoryRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void seedsCategoriesForNewJobOffers() {
		assertTrue(categoryRepository.existsByName("Information Technology"));
		assertTrue(categoryRepository.existsByName("Engineering"));
	}
}
