package com.example.bank;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.PostConstruct;
import javax.transaction.Transactional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CustomerService {

    @Autowired
    private CustomerRepository repository;

    private SimpleDateFormat format;

    @PostConstruct
    public void init() {
        format = new SimpleDateFormat("dd-MM-yyyy");
    }

    @Transactional
    public Customer register(Customer customer) {
        if (customer.getEmail() == null || customer.getEmail().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }
        customer.setStatus("ACTIVE");
        return repository.save(customer);
    }

    public List<String> activeCustomerLabels() {
        List<String> labels = new ArrayList<String>();
        for (Customer c : repository.findByStatus("ACTIVE")) {
            labels.add(c.getName() + " (since " + format.format(c.getCreatedAt()) + ")");
        }
        return labels;
    }

    public String describeStatus(String status) {
        String label;
        switch (status) {
            case "ACTIVE":
                label = "Active";
                break;
            case "SUSPENDED":
            case "BLOCKED":
                label = "On hold";
                break;
            default:
                label = "Unknown";
        }
        return label;
    }
}
