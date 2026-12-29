package tn.bureauemploi.jobservice.web;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.bureauemploi.jobservice.dto.CategoryRequest;
import tn.bureauemploi.jobservice.dto.CategoryResponse;
import tn.bureauemploi.jobservice.service.JobService;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
	private final JobService jobService;

	public CategoryController(JobService jobService) {
		this.jobService = jobService;
	}

	@GetMapping
	public List<CategoryResponse> all() {
		return jobService.categories();
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
		return jobService.createCategory(request);
	}
}
