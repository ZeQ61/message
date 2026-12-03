const { createProxyMiddleware } = require('http-proxy-middleware');

module.exports = function(app) {
  app.use(
    '/user',
    createProxyMiddleware({
      target: 'https://api.zekicalikoglu.info',
      changeOrigin: true,
      secure: false,
      logLevel: 'silent',
      onProxyRes: function(proxyRes, req, res) {
        proxyRes.headers['Access-Control-Allow-Origin'] = '*';
        proxyRes.headers['Access-Control-Allow-Methods'] = 'GET,PUT,POST,DELETE,OPTIONS';
        proxyRes.headers['Access-Control-Allow-Headers'] = 'Content-Type, Authorization';
      }
    })
  );
  
  app.use(
    '/admin',
    createProxyMiddleware({
      target: 'https://api.zekicalikoglu.info',
      changeOrigin: true,
      logLevel: 'silent',
    })
  );

  app.use(
    '/ws-chat',
    createProxyMiddleware({
      target: 'https://api.zekicalikoglu.info',
      ws: true,
      changeOrigin: true,
      logLevel: 'silent',
    })
  );
}; 