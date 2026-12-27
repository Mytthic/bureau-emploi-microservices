package tn.bureauemploi.trainingservice.dto;

/** The PDF and its file name, ready to be sent by the controller. */
public record CertificateFile(String fileName, byte[] content) {
}
