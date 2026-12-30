import assert from 'node:assert/strict';
import { test } from 'node:test';
import { merge } from '../src/config.js';

test('the file of the service wins, and ${NAME:default} is replaced', () => {
  const sources = [
    { name: 'user-service.yml', source: { 'server.port': 8089, url: '${MONGO_URL:mongodb://localhost:27017/user_db}' } },
    { name: 'application.yml', source: { 'server.port': 1, host: '${RABBITMQ_HOST:localhost}' } },
  ];
  assert.deepEqual(merge(sources, { RABBITMQ_HOST: 'rabbitmq' }), {
    'server.port': 8089,
    url: 'mongodb://localhost:27017/user_db',
    host: 'rabbitmq',
  });
});
