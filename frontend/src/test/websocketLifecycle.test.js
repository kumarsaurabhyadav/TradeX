import {
  describe,
  expect,
  it,
  vi,
} from 'vitest';


const stompMocks = vi.hoisted(() => ({
  instances: [],
}));


vi.mock('@stomp/stompjs', () => ({

  Client: vi.fn(function Client(options) {

    const instance = {
      options,
      active: false,
      connected: false,
      activate: vi.fn(() => {
        instance.active = true;
      }),
      deactivate: vi.fn(async () => {
        instance.active = false;
        instance.connected = false;
      }),
      subscribe: vi.fn(() => ({
        unsubscribe: vi.fn(),
      })),
    };

    stompMocks.instances.push(instance);

    return instance;

  }),

}));


import {
  WebSocketService,
} from '../services/websocket/websocketService';


describe('WebSocket subscription lifecycle', () => {

  it('connects, restores subscriptions, and cleans up', async () => {

    const service = new WebSocketService();

    service.connect('token');

    const client =
      stompMocks.instances.at(-1);

    expect(client.activate).toHaveBeenCalled();
    expect(service.getStatus()).toBe('connecting');

    client.connected = true;

    const callback = vi.fn();

    const unsubscribe =
      service.subscribe('/topic/test', callback);

    client.options.onConnect();

    expect(client.subscribe)
      .toHaveBeenCalledWith(
        '/topic/test',
        expect.any(Function)
      );

    expect(service.getStatus()).toBe('connected');

    unsubscribe();

    await service.disconnect();

    expect(client.deactivate).toHaveBeenCalled();
    expect(service.getStatus()).toBe('disconnected');

  });

});
