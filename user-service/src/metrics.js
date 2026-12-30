import client from 'prom-client';

/**
 * The numbers read by Prometheus. The names are the same as in the Spring services (Micrometer),
 * so the Grafana dashboard uses one query for all of them.
 */
const register = new client.Registry();
client.collectDefaultMetrics({ register });

const requests = new client.Histogram({
  name: 'http_server_requests_seconds',
  help: 'Duration of the HTTP requests',
  labelNames: ['method', 'uri', 'status'],
  registers: [register],
});

/** Counts and times each request. */
export function measure(req, res, next) {
  const stop = requests.startTimer();
  res.on('finish', () => {
    // the route, not the real address: /api/admin/users/:id and not one line per user
    const uri = req.route ? req.baseUrl + req.route.path : 'UNKNOWN';
    stop({ method: req.method, uri, status: res.statusCode });
  });
  next();
}

export async function showMetrics(req, res) {
  res.type(register.contentType).send(await register.metrics());
}
