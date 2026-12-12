// Thin wrapper around stomp.js/sockjs-client for the two live channels the
// backend publishes to. On any disconnect it just retries - REST stays the
// source of truth, so a dropped socket never loses data, only live-ness.
function subscribeDonorAlerts(onAlert) {
  const client = new StompJs.Client({
    webSocketFactory: () => new SockJS('/ws'),
    connectHeaders: { Authorization: 'Bearer ' + getToken() },
    reconnectDelay: 4000,
    onConnect: () => {
      client.subscribe('/user/queue/alerts', (message) => {
        onAlert(JSON.parse(message.body));
      });
    },
  });
  client.activate();
  return client;
}

function subscribeRequestResponses(requestId, onResponse) {
  const client = new StompJs.Client({
    webSocketFactory: () => new SockJS('/ws'),
    connectHeaders: { Authorization: 'Bearer ' + getToken() },
    reconnectDelay: 4000,
    onConnect: () => {
      client.subscribe('/topic/requests/' + requestId + '.responses', (message) => {
        onResponse(JSON.parse(message.body));
      });
    },
  });
  client.activate();
  return client;
}
