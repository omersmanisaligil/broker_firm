package com.inghubs.broker_firm.controller;

import com.inghubs.broker_firm.dto.UserDTO;
import com.inghubs.broker_firm.request.CreateCustomerRequest;
import com.inghubs.broker_firm.request.AssetTransactionRequest;
import com.inghubs.broker_firm.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/customers")
@Validated
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService){
        this.customerService = customerService;
    }

    @GetMapping
    public ResponseEntity<List<UserDTO>> getAllCustomers() {
        List<UserDTO> customers = customerService.getAllCustomers();
        return ResponseEntity.ok(customers);
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserDTO> getCustomerById(@PathVariable UUID userId) {
        UserDTO customer = customerService.getOneById(userId);
        return ResponseEntity.ok(customer);
    }

    @PostMapping
    public ResponseEntity<UserDTO> createCustomer(@Valid @RequestBody CreateCustomerRequest customerRequest) {
        UserDTO createdCustomer = customerService.createCustomer(customerRequest);
        return new ResponseEntity<>(createdCustomer, HttpStatus.CREATED);
    }

    @PutMapping("/{userId}/asset-transaction")
    public ResponseEntity<UserDTO> depositOrWithdraw(@PathVariable UUID userId, @Valid @RequestBody AssetTransactionRequest depositRequest){
        UserDTO updatedCustomer = customerService.depositOrWithdraw(userId,depositRequest);
        return ResponseEntity.ok(updatedCustomer);
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteCustomer(@PathVariable UUID id) {
        customerService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
