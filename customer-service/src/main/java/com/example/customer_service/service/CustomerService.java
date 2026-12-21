package com.example.customer_service.service;

import com.example.customer_service.dto.CustomerRequestDto;
import com.example.customer_service.dto.CustomerResponseDto;

import java.util.List;

public interface CustomerService {

    CustomerResponseDto createCustomer(CustomerRequestDto requestDto);

    CustomerResponseDto getCustomerById(Long id);

    CustomerResponseDto getCustomerByEmail(String email);

    List<CustomerResponseDto> getAllCustomers();

    List<CustomerResponseDto> searchCustomersByLastName(String lastName);

    CustomerResponseDto updateCustomer(Long id, CustomerRequestDto requestDto);

    void deleteCustomer(Long id);
}
