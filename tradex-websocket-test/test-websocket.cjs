const { Client } = require("@stomp/stompjs");
const WebSocket = require("ws");

const TOKEN = process.env.TRADEX_TOKEN || "";
const SYMBOL = process.env.TRADEX_SYMBOL || "TCS";

const client = new Client({

    webSocketFactory: () =>
        new WebSocket("ws://localhost:8080/ws"),

    connectHeaders: TOKEN
        ? {
            Authorization: `Bearer ${TOKEN}`
        }
        : {},

    reconnectDelay: 0,

    heartbeatIncoming: 0,
    heartbeatOutgoing: 0,

    onConnect: () => {

        console.log("\nWebSocket connected successfully!");
        console.log("Symbol:", SYMBOL);
        console.log("Authenticated:", Boolean(TOKEN));

        const destinations = [
            `/topic/market/${SYMBOL}/price`,
            `/topic/market/${SYMBOL}/orderbook`,
            `/topic/market/${SYMBOL}/trades`
        ];

        if (TOKEN) {

            destinations.push(
                "/user/queue/orders",
                "/user/queue/wallet",
                "/user/queue/portfolio"
            );
        }

        destinations.forEach((destination) => {

            client.subscribe(destination, (message) => {

                console.log("\n================================");

                console.log("Destination:", destination);

                console.log(
                    JSON.stringify(
                        JSON.parse(message.body),
                        null,
                        2
                    )
                );

                console.log("================================");
            });

            console.log("Subscribed:", destination);
        });
    },

    onStompError: (frame) => {

        console.error(
            "STOMP Error:",
            frame.headers.message
        );

        console.error(frame.body);
    },

    onWebSocketError: (error) => {

        console.error("WebSocket Error:", error.message);
    },

    onWebSocketClose: (event) => {

        console.log("Connection closed:", event.code);
    }
});

client.activate();

process.on("SIGINT", async () => {

    await client.deactivate();

    process.exit(0);
});