package tn.bureauemploi.reputationservice.exception;

/**
 * The user has the right ROLE but is not allowed on THIS object
 * (e.g. a candidate disputing a recommendation about someone else). Turned into HTTP 403.
 */
public class ForbiddenException extends RuntimeException {
	public ForbiddenException(String message) {
		super(message);
	}
}
