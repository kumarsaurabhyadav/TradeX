package com.tradex.exchange.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tradex.exchange.admin.controller.AdminStockController;
import com.tradex.exchange.admin.controller.AdminTradingController;
import com.tradex.exchange.admin.service.AdminStockService;
import com.tradex.exchange.admin.service.AdminTradingService;


@WebMvcTest({
    AdminStockController.class,
    AdminTradingController.class,
})
@Import({
    SecurityConfig.class,
    JwtAuthenticationFilter.class,
})
class AdminAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;


    @MockitoBean
    private JwtService jwtService;


    @MockitoBean
    private CustomUserDetailsService userDetailsService;


    @MockitoBean
    private AdminStockService stockService;


    @MockitoBean
    private AdminTradingService tradingService;


    @Test
    void anonymousCannotRegisterStock() throws Exception {

        mockMvc.perform(
                post("/api/v1/admin/stocks/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                            "symbol": "INFY",
                            "reason": "Register approved instrument"
                        }
                        """)
            )
            .andExpect(status().isUnauthorized());

    }


    @Test
    void traderCannotRegisterStock() throws Exception {

        mockMvc.perform(
                post("/api/v1/admin/stocks/register")
                    .with(user("trader").roles("TRADER"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                            "symbol": "INFY",
                            "reason": "Register approved instrument"
                        }
                        """)
            )
            .andExpect(status().isForbidden());

    }


    @Test
    void adminCanRegisterStock() throws Exception {

        mockMvc.perform(
                post("/api/v1/admin/stocks/register")
                    .with(user("admin").roles("ADMIN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                            "symbol": "INFY",
                            "reason": "Register approved instrument"
                        }
                        """)
            )
            .andExpect(status().isOk());

    }


    @Test
    void traderCannotUpdateStockStatus() throws Exception {

        mockMvc.perform(
                patch("/api/v1/admin/stocks/1/status")
                    .with(user("trader").roles("TRADER"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                            "status": "HALTED",
                            "reason": "Trading halt requested"
                        }
                        """)
            )
            .andExpect(status().isForbidden());

    }


    @Test
    void traderCannotCancelPaperOrder() throws Exception {

        mockMvc.perform(
                post("/api/v1/admin/orders/1/cancel")
                    .with(user("trader").roles("TRADER"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                            "reason": "Administrative cancellation"
                        }
                        """)
            )
            .andExpect(status().isForbidden());

    }


    @Test
    void adminCanCancelPaperOrder() throws Exception {

        mockMvc.perform(
                post("/api/v1/admin/orders/1/cancel")
                    .with(user("admin").roles("ADMIN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                            "reason": "Administrative cancellation"
                        }
                        """)
            )
            .andExpect(status().isOk());

    }

}
