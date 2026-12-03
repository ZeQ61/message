import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { test } from 'node:test';
import { format } from 'node:util';
import vm from 'node:vm';

const token = 'sample-session.' + btoa(JSON.stringify({ sub: 'tester', id: 4 })) + '.fixture';
const content = 'özel test iletisi & + ?';

// Run the shipped modules with an in-memory console and no network or browser storage.
async function loadService(file, imports) {
  const logs = [];
  const record = (...args) => logs.push(format(...args));
  const context = vm.createContext({
    console: { log: record, error: record, warn: record, debug: record, info: record },
    localStorage: { getItem: () => token },
    window: { location: { hostname: 'localhost', protocol: 'https:' } },
    process: { env: {} }, atob, URLSearchParams,
  });
  const source = await readFile(new URL('../src/services/' + file, import.meta.url), 'utf8');
  const module = new vm.SourceTextModule(source, { context });
  await module.link(name => {
    const exports = imports[name];
    return new vm.SyntheticModule(Object.keys(exports), function () {
      for (const [key, value] of Object.entries(exports)) this.setExport(key, value);
    }, { context });
  });
  await module.evaluate();
  return { service: module.namespace, logs };
}

function assertPrivate(logs) {
  assert.ok(!logs.some(line => line.includes(content) || line.includes(token.slice(0, 10))),
    'Console output contains a message or session token fragment');
}

test('private STOMP send, receive and protocol errors keep frames out of the console', async () => {
  const subscriptions = new Map();
  let client, url, published;
  class Client {
    constructor(options) { Object.assign(this, options); client = this; }
    activate() {
      this.active = this.connected = true;
      this.webSocketFactory();
      this.debug?.('CONNECT ' + this.connectHeaders.Authorization);
      this.onConnect({});
    }
    publish(frame) { published = frame; this.debug?.(frame.body); }
    subscribe(destination, callback) { subscriptions.set(destination, callback); }
  }
  const { service, logs } = await loadService('websocket.js', {
    '@stomp/stompjs': { Client },
    'sockjs-client': { default: class { constructor(address) { url = address; } } },
  });
  await service.connectWebSocket();
  assert.ok(!new URL(url).search && client.connectHeaders.Authorization === 'Bearer ' + token);
  const result = await service.sendChatMessage(7, content);
  assert.ok(result.success && JSON.parse(published.body).content === content);
  let received;
  service.addMessageListener(message => { received = message.content; });
  subscriptions.get('/user/tester/queue/messages')({ body: published.body });
  assert.ok(received === content);
  client.onStompError({ headers: { message: token }, body: content });
  assertPrivate(logs);
});

test('group SockJS handshake keeps the token in CONNECT and delivers the group message', async () => {
  let url, headers, sent;
  const subscriptions = new Map();
  const { service, logs } = await loadService('WebSocketService.js', {
    '../config/constants': { API_BASE_URL: 'https://example.invalid' },
    './AuthService': { default: { getToken: () => token } },
    'sockjs-client': { default: class { constructor(address) { url = address; } } },
    '@stomp/stompjs': { Stomp: { over: factory => ({
      connect(options, ready) { factory(); headers = options; this.debug(options.Authorization); ready(); },
      subscribe(destination, callback) { subscriptions.set(destination, callback); return {}; },
      send(destination, options, body) { sent = { destination, body }; this.debug(body); },
    }) } },
  });
  const group = service.default;
  await group.connect();
  assert.ok(!new URL(url).search && headers.Authorization === 'Bearer ' + token);
  let received;
  group.addGroupMessageHandler(8, message => { received = message.content; });
  group.sendGroupMessage(8, content);
  assert.equal(sent.destination, '/app/group.message.8');
  subscriptions.get('/topic/group/8')({ body: sent.body });
  assert.ok(received === content);
  subscriptions.get('/topic/group/8')({ body: content });
  assertPrivate(logs);
});

test('HTTP group messages are form encoded and Axios failures keep request and response data private', async () => {
  const requests = [];
  const failure = { config: { headers: { Authorization: token } }, response: { status: 400, data: content } };
  const api = { post: async (...args) => { requests.push(args); throw failure; } };
  const { service, logs } = await loadService('groupService.js', {
    './api': { default: api }, axios: { default: {} },
  });
  await assert.rejects(service.default.sendGroupMessage(8, content), err => err === failure);
  const [url, body, config] = requests[0];
  assert.equal(url, '/api/groups/8/messages');
  assert.ok(!config.params && config.headers['Content-Type'] === 'application/x-www-form-urlencoded');
  assert.ok(new URLSearchParams(body.toString()).get('content') === content);
  assertPrivate(logs);

  const errorHandlers = [];
  const axios = { create: () => ({ interceptors: {
    request: { use() {} },
    response: { use(success, reject) { errorHandlers.push(reject); } },
  } }) };
  const interceptor = await loadService('api.js', { axios: { default: axios } });
  await assert.rejects(errorHandlers[0](failure), err => err === failure);
  assertPrivate(interceptor.logs);
});

test('development proxy keeps request and response headers out of its output', async () => {
  const routes = new Map();
  const logs = [];
  const proxyModule = { exports: {} };
  const source = await readFile(new URL('../src/setupProxy.js', import.meta.url), 'utf8');
  vm.runInNewContext(source, {
    module: proxyModule,
    require: () => ({ createProxyMiddleware: options => options }),
    console: { log: (...args) => logs.push(format(...args)) },
  });
  proxyModule.exports({ use: (path, options) => routes.set(path, options) });
  const proxy = routes.get('/user');
  const req = { method: 'POST', path: '/user/login', headers: { Authorization: token } };
  const res = { headers: { 'set-cookie': 'session=' + token } };
  proxy.onProxyReq?.({}, req, {});
  proxy.onProxyRes(res, req, {});
  assert.equal(res.headers['Access-Control-Allow-Origin'], '*');
  assertPrivate(logs);
});
