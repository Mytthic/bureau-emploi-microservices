/** An error with an HTTP status. The error handler of app.js turns it into { status, message, fields }. */
export class ApiError extends Error {
  constructor(status, message, fields) {
    super(message);
    this.status = status;
    this.fields = fields;
  }
}
