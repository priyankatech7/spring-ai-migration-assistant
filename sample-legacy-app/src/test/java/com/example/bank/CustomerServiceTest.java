package com.example.bank;

import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

public class CustomerServiceTest {

    private CustomerService service;

    @Before
    public void setUp() {
        service = new CustomerService();
    }

    @Test
    public void describesBlockedAsOnHold() {
        assertEquals("On hold", service.describeStatus("BLOCKED"));
    }
}
