package tn.bureauemploi.jobservice.service;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import tn.bureauemploi.jobservice.entity.JobCategory;
import tn.bureauemploi.jobservice.repository.JobCategoryRepository;

@Component
public class JobCategorySeeder implements CommandLineRunner {
	private final JobCategoryRepository categoryRepository;

	public JobCategorySeeder(JobCategoryRepository categoryRepository) {
		this.categoryRepository = categoryRepository;
	}

	@Override
	public void run(String... args) {
		List<CategorySeed> defaults = List.of(
				new CategorySeed("Information Technology", "Software, data, systems, and IT support"),
				new CategorySeed("Engineering", "Engineering, manufacturing, and technical roles"),
				new CategorySeed("Business", "Sales, marketing, finance, and operations"),
				new CategorySeed("Design", "Graphic, product, and user-experience design"),
				new CategorySeed("Human Resources", "Recruitment, people operations, and training"));
		defaults.stream()
				.filter(category -> !categoryRepository.existsByName(category.name()))
				.forEach(category -> {
					JobCategory entity = new JobCategory();
					entity.setName(category.name());
					entity.setDescription(category.description());
					categoryRepository.save(entity);
				});
	}

	private record CategorySeed(String name, String description) {
	}
}
