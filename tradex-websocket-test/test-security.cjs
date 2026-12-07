const { Client } = require("@stomp/stompjs");
const WebSocket = require("ws");

const client = new Client({
    webSocketFactory: () =>
        new WebSocket("ws://localhost:8080/ws"),

    connectHeaders: {},
    reconnectDelay: 0,
    heartbeatIncoming: 0,
    heartbeatOutgoing: 0,

    onConnect: () => {
        console.log("Anonymous WebSocket connected");

        console.log("Attempting unauthorized wallet subscription...");

        client.subscribe("/user/queue/wallet", (message) => {
            console.log("SECURITY FAILURE: Private data received");
            console.log(message.body);
        });
    },

    onStompError: (frame) => {
        console.log("STOMP Error:", frame.headers.message);
        console.log(frame.body);
    },

    onWebSocketError: (error) => {
        console.log("WebSocket Error:", error.message);
    },

    onWebSocketClose: (event) => {
        console.log("Connection closed:", event.code);
    }
});

client.activate();