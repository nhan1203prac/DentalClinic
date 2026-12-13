package com.dentalclinic.account.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.dentalclinic.account.dto.ContactRequest;
import com.dentalclinic.account.entity.Account;
import com.dentalclinic.account.repository.AccountRepository;
import com.dentalclinic.common.AppException;
import com.dentalclinic.common.ResponseCode;

class AccountServiceTest {
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final AccountService service = new AccountService(accounts, mock(PasswordEncoder.class));

    private static ContactRequest contact(String email) {
        ContactRequest request = new ContactRequest();
        request.setPhone("0900000000");
        request.setEmail(email);
        return request;
    }

    @Test
    void emailOfAnotherAccountIsRejected() {
        Account account = new Account();
        account.setAccountId(1);
        when(accounts.existsByEmailAndAccountIdNot("a@example.com", 1)).thenReturn(true);

        AppException e = assertThrows(AppException.class, () -> service.applyContact(account, contact(" a@example.com ")));

        assertEquals(ResponseCode.EMAIL_ALREADY_EXISTS, e.getResponseCode());
    }

    @Test
    void keepingOwnEmailIsAllowed() {
        Account account = new Account();
        account.setAccountId(1);

        service.applyContact(account, contact("a@example.com"));

        assertEquals("a@example.com", account.getEmail());
    }
}
