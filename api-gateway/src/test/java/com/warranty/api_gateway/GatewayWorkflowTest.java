package com.warranty.api_gateway;

import com.warranty.contracts.domain.*;
import com.warranty.contracts.domain.Role;
import com.warranty.contracts.domain.UserAccount;
import com.warranty.api_gateway.service.ClaimService;
import com.warranty.api_gateway.service.CustomerService;
import com.warranty.api_gateway.service.ProductService;
import com.warranty.api_gateway.service.RepairService;
import com.warranty.api_gateway.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class GatewayWorkflowTest {
    private MockMvc mvc;

    @BeforeEach
    void configureMvc(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @MockitoBean com.warranty.support.service.AuditService audit;
    @MockitoBean UserService users;
    @MockitoBean CustomerService customers;
    @MockitoBean ClaimService claims;
    @MockitoBean RepairService repairs;
    @MockitoBean ProductService products;
    @MockitoBean com.warranty.api_gateway.service.DocumentService documents;

    @Test
    @WithMockUser(username = "manager", roles = "MANAGER")
    void managerSeesPartsDelayAndCannotEditCustomers() throws Exception {
        when(users.getByUsername("manager")).thenReturn(new UserAccount("manager", null, "Менеджер", Role.MANAGER));
        var product = new Product();
        product.setModel("Bosch KGN39");
        var claim = new Claim();
        claim.setId(UUID.randomUUID());
        claim.setCreatedAt(java.time.LocalDateTime.now());
        claim.setCustomer(new Customer("Иван Петров", "+79001112233", null));
        claim.setProduct(product);
        claim.setStatus(ClaimStatus.REPAIR);
        var repair = new RepairCase();
        repair.setClaimId(claim.getId());
        repair.setWaitingForParts(true);
        when(repairs.summary(null)).thenReturn(java.util.List.of(repair));
        when(claims.list(null, null, null, null)).thenReturn(java.util.List.of(claim));
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ожидание комплектующих")))
                .andExpect(content().string(containsString("Очередь заявок")))
                .andExpect(content().string(containsString("Сводка по заявке")))
                .andExpect(content().string(containsString("Bosch KGN39")));
        mvc.perform(get("/customers/new")).andExpect(status().isForbidden());
    }

    @Test
    void loginAndVisualAssetsArePublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Демо-доступ")))
                .andExpect(content().string(containsString("Отследить заявку без входа")))
                .andExpect(content().string(containsString("class=\"volt work\"")));
        for (String path : new String[]{"/images/mark.svg", "/images/favicon.svg", "/images/volt.png", "/images/devices.png",
                "/images/devices-extra.png", "/images/poses.svg", "/fonts/golos-en.woff2", "/fonts/golos-ru.woff2", "/css/talon.css", "/images/motor.svg", "/images/protection.webp",
                "/fonts/manrope-cyrillic.woff2", "/fonts/manrope-latin.woff2", "/css/app.css", "/js/app.js"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void dashboardRendersBothPeriodsAndFallsBackToWeek() throws Exception {
        when(users.getByUsername("admin")).thenReturn(new UserAccount("admin", null, "Оператор", Role.ADMIN));
        for (int days : new int[]{7, 14, -1}) {
            int expected = days == 14 ? 14 : 7;
            mvc.perform(get("/").param("days", Integer.toString(days)))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("period", expected))
                    .andExpect(model().attribute("chartPoints", org.hamcrest.Matchers.hasSize(expected)))
                    .andExpect(content().string(containsString("height:0%")));
        }
    }

    @Test
    @WithMockUser(username = "manager", roles = "MANAGER")
    void chartAndClaimFiltersUseTheSameCompletionDate() throws Exception {
        when(users.getByUsername("manager")).thenReturn(new UserAccount("manager", null, "Менеджер", Role.MANAGER));
        var today = LocalDate.now();
        var claim = new Claim();
        claim.setId(UUID.randomUUID());
        claim.setCreatedAt(today.minusDays(10).atStartOfDay());
        claim.setClosedAt(today.atStartOfDay());
        claim.setStatus(ClaimStatus.CLOSED);
        claim.setCustomer(new Customer("Иван Петров", "+79001112233", null));
        var product = new Product();
        product.setModel("Sony WH-1000XM5");
        claim.setProduct(product);
        when(claims.list(null, null, null, null)).thenReturn(List.of(claim));

        mvc.perform(get("/").param("completed", "true"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("chartTotal", 1L))
                .andExpect(content().string(containsString("/claims?day=" + today + "&amp;completed=true")));
        mvc.perform(get("/claims").param("day", today.toString()).param("completed", "true"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("claims", List.of(claim)))
                .andExpect(model().attribute("counts", org.hamcrest.Matchers.hasEntry("active", 0L)))
                .andExpect(content().string(containsString("data-layout=\"board\"")));
        mvc.perform(get("/claims").param("day", today.toString()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("claims", List.of()));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminSeesWarrantyWithoutClaimCreation() throws Exception {
        when(users.getByUsername("admin")).thenReturn(new UserAccount("admin", null, "Анна", Role.ADMIN));
        var product = new Product();
        product.setId(UUID.randomUUID());
        product.setCustomer(new Customer("Иван Петров", "+79001112233", null));
        product.setModel("iPhone 15");
        product.setSerialNumber("WS-1234");
        product.setPurchaseDate(LocalDate.of(2026, 12, 1));
        product.setWarrantyMonths(12);
        when(products.get(product.getId())).thenReturn(product);
        when(products.assess(eq(product), any(LocalDate.class))).thenCallRealMethod();
        mvc.perform(get("/products/{id}", product.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("01.12.2027")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("/claims/new?productId=" + product.getId()))));
    }

    @Test
    void mismatchedPasswordsDoNotCreateAccount() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("username", "newclient").param("password", "testPass25")
                        .param("passwordConfirmation", "testPass26").param("fullName", "Клиент").param("phone", "+79001234567"))
                .andExpect(view().name("register")).andExpect(model().attribute("error", "Пароли не совпадают"));
        verify(users, never()).registerCustomer(any(), any(), any(), any(), any());
    }

    @Test
    void registrationDisplaysPhoneRulesAndKeepsValuesOnRejection() throws Exception {
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(containsString("pattern=\"" + Customer.PHONE_PATTERN + "\"")));
        when(users.registerCustomer(any(), any(), any(), any(), any())).thenThrow(
                HttpClientErrorException.create(HttpStatus.BAD_REQUEST, "", new HttpHeaders(),
                        "{\"error\":\"Телефон уже занят\"}".getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));
        mvc.perform(post("/register").with(csrf()).param("username", "newclient").param("password", "testPass25")
                        .param("passwordConfirmation", "testPass25").param("fullName", "Клиент").param("phone", "+79001234567"))
                .andExpect(view().name("register")).andExpect(model().attribute("error", "Телефон уже занят"))
                .andExpect(model().attribute("phone", "+79001234567"))
                .andExpect(model().attributeDoesNotExist("password"));
    }

    @Test
    @WithMockUser(username = "dealer", roles = "DEALER")
    void invalidEditKeepsCustomerIdAndDoesNotSave() throws Exception {
        UUID id = UUID.randomUUID();
        when(users.getByUsername("dealer")).thenReturn(new UserAccount("dealer", null, "Дилер", Role.DEALER));
        mvc.perform(post("/customers/{id}", id).with(csrf()).param("fullName", "Клиент").param("phone", "+19001234567"))
                .andExpect(model().attributeHasFieldErrors("customer", "phone"))
                .andExpect(content().string(containsString("action=\"/customers/" + id + "\"")))
                .andExpect(content().string(containsString("pattern=\"" + Customer.PHONE_PATTERN + "\"")));
        verifyNoInteractions(customers);
    }

    @Test
    @WithMockUser(username = "engineer", roles = "ENGINEER")
    void engineerListsUseIdEvenWithoutNestedEngineer() throws Exception {
        UserAccount account = new UserAccount("engineer", null, "Инженер", Role.ENGINEER);
        UUID id = UUID.randomUUID();
        account.setEngineerId(id);
        when(users.getByUsername("engineer")).thenReturn(account);
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/claims")).andExpect(status().isOk());
        mvc.perform(get("/repairs")).andExpect(status().isOk());
        verify(claims, times(2)).list(null, null, null, id);
        verify(repairs).list(id);
    }

    @Test
    @WithMockUser(username = "engineer", roles = "ENGINEER")
    void missingEngineerLinkNeverRequestsUnfilteredLists() throws Exception {
        when(users.getByUsername("engineer")).thenReturn(new UserAccount("engineer", null, "Инженер", Role.ENGINEER));
        mvc.perform(get("/")).andExpect(status().isForbidden());
        mvc.perform(get("/claims")).andExpect(status().isForbidden());
        mvc.perform(get("/repairs")).andExpect(status().isForbidden());
        verifyNoInteractions(claims, repairs);
    }

    @Test
    void unknownClaimStaysOnTrackingPage() throws Exception {
        UUID id = UUID.randomUUID();
        when(claims.get(id)).thenThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "",
                new HttpHeaders(), new byte[0], StandardCharsets.UTF_8));
        mvc.perform(get("/track").param("claimId", id.toString())).andExpect(view().name("track"))
                .andExpect(model().attributeExists("error")).andExpect(model().attribute("claimId", id.toString()));
    }
}
