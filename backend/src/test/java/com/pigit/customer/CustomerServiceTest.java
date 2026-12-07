package com.pigit.customer;

import com.pigit.customer.application.CustomerService;
import com.pigit.customer.domain.Customer;
import com.pigit.customer.infrastructure.CustomerJpaRepository;
import com.pigit.customer.infrastructure.CustomerRepository;
import com.pigit.customer.web.dto.request.CreateCustomerRequest;
import com.pigit.customer.web.dto.response.CreateCustomerResponse;
import com.pigit.customer.web.dto.response.CustomerPortalResponse;
import com.pigit.customer.web.dto.response.CustomerSummaryResponse;
import com.pigit.customer.web.dto.response.PortalProfileResponse;
import com.pigit.customer.web.dto.response.UpdateCreditLimitResponse;
import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerJpaRepository customerJpaRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private IdentityApi identityApi;

    private CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerJpaRepository, customerRepository, identityApi);
    }

    @Test
    void listCustomersDelegatesToHybridRepository() {
        List<CustomerSummaryResponse> expected = List.of(
                new CustomerSummaryResponse(
                        1L, "Trại heo Ba Hùng", "0905888111", "Hòa Phong",
                        10L, 80_000_000L, "Đại lý cấp 1", true, "",
                        BigDecimal.valueOf(12_000_000), BigDecimal.valueOf(40_000_000),
                        List.of(), List.of()
                )
        );
        when(customerRepository.listActiveWithBalances()).thenReturn(expected);

        List<CustomerSummaryResponse> actual = customerService.listCustomers();

        assertEquals(expected, actual);
    }

    @Test
    void createCustomerSavesJpaEntityWithDefaultsAndAudits() {
        CreateCustomerRequest request = new CreateCustomerRequest(
                "  Nguyễn Văn A ", " 0905123456 ", " Hòa Vang ", null, null, null
        );
        when(customerJpaRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateCustomerResponse response = customerService.createCustomer(99L, request, "127.0.0.1");

        ArgumentCaptor<Customer> captor = ArgumentCaptor.forClass(Customer.class);
        verify(customerJpaRepository).save(captor.capture());
        Customer saved = captor.getValue();
        assertEquals("Nguyễn Văn A", saved.getFullName());
        assertEquals("0905123456", saved.getPhone());
        assertEquals("Hòa Vang", saved.getAddressText());
        assertEquals("Hộ chăn nuôi lẻ", saved.getTier());
        assertEquals(50_000_000L, saved.getCreditLimit());
        assertEquals("", saved.getNote());
        assertEquals("Đã thêm khách hàng Nguyễn Văn A thành công.", response.message());
        verify(identityApi).audit(99L, "CREATE_CUSTOMER", "customers", null, "127.0.0.1");
    }

    @Test
    void updateCreditLimitUpdatesEntityAndAudits() {
        Customer existing = new Customer("Trại A", "0905", "Đà Nẵng", 50_000_000L, "Đại lý", "");
        when(customerJpaRepository.findById(1L)).thenReturn(Optional.of(existing));

        UpdateCreditLimitResponse response = customerService.updateCreditLimit(7L, 1L, 90_000_000L, "127.0.0.1");

        assertEquals(90_000_000L, existing.getCreditLimit());
        assertEquals(90_000_000L, response.creditLimit());
        verify(customerJpaRepository).save(existing);
        verify(identityApi).audit(7L, "UPDATE_CREDIT_LIMIT", "customers", 1L, "127.0.0.1");
    }

    @Test
    void updateCreditLimitRejectsNegativeLimit() {
        assertThrows(IllegalArgumentException.class,
                () -> customerService.updateCreditLimit(7L, 1L, -1L, "127.0.0.1"));
    }

    @Test
    void portalForAssemblesProfileOrdersAndRepayments() {
        UserPrincipal principal = new UserPrincipal(5L, "0905000000", "Khách 1", "CUSTOMER", "Khách hàng", true);
        PortalProfileResponse baseProfile = new PortalProfileResponse(
                2L, "Khách 1", "0905", "Đà Nẵng", 80_000_000L, "Đại lý", true,
                BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ZERO
        );
        when(customerRepository.findPortalProfileForCustomerUser(5L)).thenReturn(Optional.of(baseProfile));
        when(customerRepository.sumCustomerDebtPurchases(2L)).thenReturn(BigDecimal.valueOf(15_000_000));
        when(customerRepository.listCustomerOrders(2L)).thenReturn(List.of());
        when(customerRepository.listCustomerRepayments(2L)).thenReturn(List.of());

        CustomerPortalResponse portal = customerService.portalFor(principal);

        assertEquals(BigDecimal.valueOf(15_000_000), portal.profile().totalPurchased());
        assertEquals(2L, portal.profile().customerId());
    }
}
