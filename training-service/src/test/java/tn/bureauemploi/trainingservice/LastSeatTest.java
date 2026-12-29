package tn.bureauemploi.trainingservice;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

/** 10 candidates click "enroll" at the same moment, for 3 seats: exactly 3 must succeed. */
class LastSeatTest extends ApiTest {

	@Test
	void theCapacityIsNeverExceeded() throws Exception {
		String url = "/api/sessions/" + openSession(3) + "/enrollments";
		ExecutorService pool = Executors.newFixedThreadPool(10);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Integer>> answers = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			User candidate = User.of("Candidate" + i, "CANDIDAT");
			answers.add(pool.submit(() -> {
				start.await();
				return post(url, candidate).andReturn().getResponse().getStatus();
			}));
		}
		start.countDown();
		List<Integer> statuses = new ArrayList<>();
		for (Future<Integer> answer : answers) {
			statuses.add(answer.get());
		}
		pool.shutdown();
		assertThat(statuses).filteredOn(s -> s == 201).hasSize(3);
		assertThat(statuses).filteredOn(s -> s == 409).hasSize(7);
	}
}
