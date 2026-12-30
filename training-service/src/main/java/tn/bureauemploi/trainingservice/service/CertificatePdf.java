package tn.bureauemploi.trainingservice.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import tn.bureauemploi.trainingservice.entity.Certificate;
import tn.bureauemploi.trainingservice.entity.Enrollment;
import tn.bureauemploi.trainingservice.entity.Training;
import tn.bureauemploi.trainingservice.entity.TrainingSession;

/** Draws the certificate (A4 landscape, in French) with Apache PDFBox. Origin (0,0) = bottom left. */
@Component
public class CertificatePdf {

	private static final Color BLUE = new Color(0x2F, 0x5D, 0x9B);
	private static final Color GREEN = new Color(0x12, 0x8A, 0x6B);
	private static final Color DARK = new Color(0x1B, 0x25, 0x38);
	private static final Color GREY = new Color(0x5B, 0x67, 0x7A);

	private static final PDFont REGULAR = PDType1Font.HELVETICA;
	private static final PDFont BOLD = PDType1Font.HELVETICA_BOLD;
	private static final PDFont NAME = PDType1Font.TIMES_BOLD_ITALIC;

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);

	private static final float WIDTH = PDRectangle.A4.getHeight();
	private static final float HEIGHT = PDRectangle.A4.getWidth();

	private final String websiteUrl;

	public CertificatePdf(@Value("${training.website-url}") String websiteUrl) {
		this.websiteUrl = websiteUrl;
	}

	public byte[] render(Certificate certificate) {
		Enrollment enrollment = certificate.getEnrollment();
		TrainingSession session = enrollment.getSession();
		Training training = session.getTraining();

		try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			document.getDocumentInformation().setTitle("Attestation " + certificate.getCertificateNumber());
			PDPage page = new PDPage(new PDRectangle(WIDTH, HEIGHT));
			document.addPage(page);

			try (PDPageContentStream c = new PDPageContentStream(document, page)) {
				frame(c);
				centered(c, BOLD, 13, BLUE, 505, "BUREAU D'EMPLOI");
				centered(c, BOLD, 32, DARK, 452, "ATTESTATION DE RÉUSSITE");
				line(c, GREEN, 3, WIDTH / 2 - 45, 434, WIDTH / 2 + 45, 434);

				centered(c, REGULAR, 14, GREY, 396, "Cette attestation est décernée à");
				centered(c, NAME, 34, BLUE, 352, enrollment.getCandidateName());
				centered(c, REGULAR, 14, GREY, 314, "pour avoir suivi et réussi la formation");
				centered(c, BOLD, 22, DARK, 280, training.getTitle());
				centered(c, REGULAR, 13, GREY, 250, training.getCategory() + "  -  " + training.getDurationHours()
						+ " heures  -  du " + DATE.format(session.getStartDate()) + " au "
						+ DATE.format(session.getEndDate()));

				float left = 95;
				float right = WIDTH - 95 - 210;
				block(c, left, "Délivrée le", DATE.format(certificate.getIssueDate()));
				block(c, right, "Formateur", session.getTrainer().fullName());

				qrCode(c, (WIDTH - 90) / 2, 92, 90,
						websiteUrl + "/trainings/verify?code=" + certificate.getVerificationCode());
				centered(c, REGULAR, 9.5f, GREY, 72, "N° " + certificate.getCertificateNumber()
						+ "     Code de vérification : " + certificate.getVerificationCode());
			}
			document.save(out);
			return out.toByteArray();
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot create the PDF of certificate " + certificate.getId(), e);
		}
	}

	private static void frame(PDPageContentStream c) throws IOException {
		c.setStrokingColor(BLUE);
		c.setLineWidth(3);
		c.addRect(28, 28, WIDTH - 56, HEIGHT - 56);
		c.stroke();
		c.setStrokingColor(GREEN);
		c.setLineWidth(1);
		c.addRect(38, 38, WIDTH - 76, HEIGHT - 76);
		c.stroke();
	}

	/** Opens the page that checks the certificate, with the code already written. */
	private static void qrCode(PDPageContentStream c, float x, float y, float size, String url) throws IOException {
		BitMatrix matrix;
		try {
			matrix = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 0, 0, Map.of(EncodeHintType.MARGIN, 0));
		} catch (WriterException e) {
			throw new IOException("Cannot create the QR code", e);
		}
		float module = size / matrix.getWidth();
		c.setNonStrokingColor(DARK);
		for (int row = 0; row < matrix.getHeight(); row++) {
			for (int column = 0; column < matrix.getWidth(); column++) {
				if (matrix.get(column, row)) {
					c.addRect(x + column * module, y + size - (row + 1) * module, module, module);
				}
			}
		}
		c.fill();
	}

	/** Small label with its value under a line (issue date, trainer). */
	private static void block(PDPageContentStream c, float x, String label, String value) throws IOException {
		float size = fit(BOLD, 14, value, 210);
		text(c, BOLD, size, DARK, x + (210 - width(BOLD, size, value)) / 2, 162, value);
		line(c, GREY, 0.8f, x, 150, x + 210, 150);
		text(c, REGULAR, 11, GREY, x + (210 - width(REGULAR, 11, label)) / 2, 134, label);
	}

	private static void centered(PDPageContentStream c, PDFont font, float size, Color color, float y, String value)
			throws IOException {
		float fitted = fit(font, size, value, WIDTH - 150);
		text(c, font, fitted, color, (WIDTH - width(font, fitted, value)) / 2, y, value);
	}

	private static void text(PDPageContentStream c, PDFont font, float size, Color color, float x, float y,
			String value) throws IOException {
		c.beginText();
		c.setFont(font, size);
		c.setNonStrokingColor(color);
		c.newLineAtOffset(x, y);
		c.showText(printable(font, value));
		c.endText();
	}

	private static void line(PDPageContentStream c, Color color, float thickness, float x1, float y1, float x2,
			float y2) throws IOException {
		c.setStrokingColor(color);
		c.setLineWidth(thickness);
		c.moveTo(x1, y1);
		c.lineTo(x2, y2);
		c.stroke();
	}

	/** A long name or title is written smaller instead of leaving the page. */
	private static float fit(PDFont font, float size, String value, float maxWidth) throws IOException {
		float width = width(font, size, value);
		return width <= maxWidth ? size : size * maxWidth / width;
	}

	private static float width(PDFont font, float size, String value) throws IOException {
		return font.getStringWidth(printable(font, value)) / 1000 * size;
	}

	/** The standard PDF fonts only know Latin letters: any other character is replaced by "?". */
	private static String printable(PDFont font, String value) {
		StringBuilder result = new StringBuilder();
		value.codePoints().forEach(codePoint -> {
			String character = new String(Character.toChars(codePoint));
			try {
				font.encode(character);
				result.append(character);
			} catch (IOException | IllegalArgumentException e) {
				result.append('?');
			}
		});
		return result.toString();
	}
}
