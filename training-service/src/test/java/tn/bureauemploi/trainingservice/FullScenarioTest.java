package tn.bureauemploi.trainingservice;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.jayway.jsonpath.JsonPath;

import tn.bureauemploi.trainingservice.repository.OutboxEventRepository;

/** The 7 steps of the MS4 document (section 7), from the trainer profile to the PDF. */
class FullScenarioTest extends ApiTest {

	@Autowired
	OutboxEventRepository outbox;

	@Test
	void fromTheTrainerProfileToTheCertificate() throws Exception {
		// 1. Mohamed creates his profile
		expect(post("/api/trainers/me", mohamed, TRAINER), 201);

		// 2. He creates a training, the admin approves it, he publishes it
		String training = created(post("/api/trainings", mohamed, TRAINING)
				.andExpect(jsonPath("$.status").value("DRAFT")));
		expect(post("/api/trainings/" + training + "/approve", admin), 409);    // still a draft
		post("/api/trainings/" + training + "/submit", mohamed).andExpect(jsonPath("$.status").value("SUBMITTED"));
		expect(get("/api/trainings/" + training, null), 404);   // invisible for the public
		post("/api/trainings/" + training + "/approve", admin).andExpect(jsonPath("$.status").value("APPROVED"));
		post("/api/trainings/" + training + "/publish", mohamed).andExpect(jsonPath("$.status").value("PUBLISHED"));
		expect(get("/api/trainings/" + training, null), 200);

		// 3. He plans a session with 20 seats
		String session = created(post("/api/trainings/" + training + "/sessions", mohamed, session(20)));

		// 4. Ahmed looks at the sessions and enrolls
		get("/api/trainings/" + training + "/sessions", null).andExpect(jsonPath("$[0].seatsLeft").value(20));
		String enrollment = created(post("/api/sessions/" + session + "/enrollments", ahmed)
				.andExpect(jsonPath("$.status").value("REGISTERED")));
		get("/api/sessions/" + session, ahmed).andExpect(jsonPath("$.seatsLeft").value(19));

		// 5. The trainer starts the session: the enrollment becomes IN_PROGRESS
		post("/api/sessions/" + session + "/start", mohamed).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
		get("/api/enrollments/me", ahmed).andExpect(jsonPath("$[0].status").value("IN_PROGRESS"));

		// 6. Progress, then final result. No certificate before PASSED, no closing without result
		patch("/api/enrollments/" + enrollment + "/progress", mohamed, "{\"progressPercentage\":80}")
				.andExpect(jsonPath("$.progressPercentage").value(80));
		expect(post("/api/enrollments/" + enrollment + "/certificate", mohamed), 409);
		expect(post("/api/sessions/" + session + "/complete", mohamed), 409);
		String passed = "{\"finalResult\":\"PASSED\"}";
		expect(patch("/api/enrollments/" + enrollment + "/result", mohamed, passed), 409);   // only 80%
		progress(enrollment, 100);
		patch("/api/enrollments/" + enrollment + "/result", mohamed, passed)
				.andExpect(jsonPath("$.status").value("COMPLETED"));
		expect(post("/api/sessions/" + session + "/complete", mohamed), 200);

		// 7. Certificate: only one, and Ahmed downloads the PDF
		ResultActions issued = post("/api/enrollments/" + enrollment + "/certificate", mohamed);
		String certificate = created(issued);
		String code = JsonPath.read(issued.andReturn().getResponse().getContentAsString(), "$.verificationCode");
		expect(post("/api/enrollments/" + enrollment + "/certificate", mohamed), 409);
		get("/api/enrollments/me", ahmed).andExpect(jsonPath("$[0].certificateId").value(certificate));
		get("/api/certificates/me", ahmed).andExpect(jsonPath("$[0].id").value(certificate));

		byte[] pdf = get("/api/certificates/" + certificate + "/download", ahmed)
				.andExpect(content().contentType("application/pdf"))
				.andReturn().getResponse().getContentAsByteArray();
		try (PDDocument document = PDDocument.load(pdf)) {
			assertThat(new PDFTextStripper().getText(document)).contains("Ahmed", "Spring Boot", code);
			assertThat(readQrCode(document)).isEqualTo("http://localhost:4200/trainings/verify?code=" + code);
		}

		// Anyone who has the code can check the certificate; a wrong code is refused
		get("/api/certificates/verify/" + code, null).andExpect(jsonPath("$.valid").value(true));
		expect(get("/api/certificates/verify/AAAA-AAAA-AAAA-AAAA", null), 404);

		// The 3 events of the document, and the start of the session, are waiting in the outbox
		assertThat(outbox.findAll()).filteredOn(e -> e.getPayload().contains(enrollment))
				.extracting("eventType")
				.containsExactlyInAnyOrder("TrainingEnrollmentCreated", "TrainingSessionStarted", "TrainingCompleted",
						"CertificateIssued");
	}

	/** Reads the page like the camera of a phone. */
	private static String readQrCode(PDDocument document) throws Exception {
		var image = new PDFRenderer(document).renderImageWithDPI(0, 200);
		int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
		var source = new RGBLuminanceSource(image.getWidth(), image.getHeight(), pixels);
		return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source)),
				Map.of(DecodeHintType.TRY_HARDER, true)).getText();
	}
}
