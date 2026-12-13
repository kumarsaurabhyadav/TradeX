package com.tradex.exchange.security;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tradex.exchange.marketdata.controller.MarketStreamController;
import com.tradex.exchange.marketdata.model.InstrumentMaster;
import com.tradex.exchange.marketdata.service.InstrumentService;
import com.tradex.exchange.marketdata.service.MarketDataCache;
import com.tradex.exchange.marketdata.service.MarketSubscriptionService;
import com.tradex.exchange.marketdata.websocket.AngelOneWebSocketClient;


@WebMvcTest(MarketStreamController.class)
@Import({
    SecurityConfig.class,
    JwtAuthenticationFilter.class,
})
class MarketStreamAuthorizationTest {

    private static final String ENSURE_URL =
        "/api/v1/marketdata/stream/ensure/INFY";

    private static final String CONNECT_URL =
        "/api/v1/marketdata/stream/connect";

    private static final String SUBSCRIBE_URL =
        "/api/v1/marketdata/stream/subscribe/INFY";


    @Autowired
    private MockMvc mockMvc;


    @MockitoBean
    private JwtService jwtService;


    @MockitoBean
    private CustomUserDetailsService userDetailsService;


    @MockitoBean
    private AngelOneWebSocketClient webSocketClient;


    @MockitoBean
    private InstrumentService instrumentService;


    @MockitoBean
    private MarketDataCache marketDataCache;


    @MockitoBean
    private MarketSubscriptionService marketSubscriptionService;


    @BeforeEach
    void setUp() {

        when(instrumentService.resolve("INFY"))
            .thenReturn(
                new InstrumentMaster(
                    "123",
                    "INFY",
                    "Infosys",
                    "NSE"
                )
            );

    }


    @Test
    void traderCanEnsureMarketSubscription() throws Exception {

        mockMvc.perform(
                post(ENSURE_URL)
                    .with(user("trader").roles("TRADER"))
            )
            .andExpect(status().isOk());

    }


    @Test
    void adminCanEnsureMarketSubscription() throws Exception {

        mockMvc.perform(
                post(ENSURE_URL)
                    .with(user("admin").roles("ADMIN"))
            )
            .andExpect(status().isOk());

    }


    @Test
    void unauthenticatedUserCannotEnsureSubscription()
        throws Exception {

        mockMvc.perform(post(ENSURE_URL))
            .andExpect(status().isUnauthorized());

    }


    @Test
    void traderCannotConnectMarketStream() throws Exception {

        mockMvc.perform(
                post(CONNECT_URL)
                    .with(user("trader").roles("TRADER"))
            )
            .andExpect(status().isForbidden());

    }


    @Test
    void traderCannotSubscribeMarketStream() throws Exception {

        mockMvc.perform(
                post(SUBSCRIBE_URL)
                    .with(user("trader").roles("TRADER"))
            )
            .andExpect(status().isForbidden());

    }


    @Test
    void unauthenticatedUserCannotConnectMarketStream()
        throws Exception {

        mockMvc.perform(post(CONNECT_URL))
            .andExpect(status().isUnauthorized());

    }

}
