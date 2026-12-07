const { Client } = require("@stomp/stompjs");
const WebSocket = require("ws");

const TOKEN = process.env.TRADEX_TOKEN;

const client = new Client({
    webSocketFactory: () =>
        new WebSocket("ws://localhost:8080/ws"),

    connectHeaders: {
        Authorization: `Bearer ${TOKEN}`
    },

    reconnectDelay: 0,
    heartbeatIncoming: 0,
    heartbeatOutgoing: 0,

    onConnect: () => {
        console.log("Authenticated WebSocket connected");

        console.log("Attempting unauthorized price publishing...");

        client.publish({
            destination: "/topic/market/TESTX/price",
            body: JSON.stringify({
                stockId: 3,
                symbol: "TESTX",
                currentPrice: 50000
            })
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