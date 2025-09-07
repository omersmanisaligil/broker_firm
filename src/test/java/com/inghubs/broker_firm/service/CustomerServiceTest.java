package com.inghubs.broker_firm.service;

import com.inghubs.broker_firm.dto.AssetDTO;
import com.inghubs.broker_firm.dto.UserDTO;
import com.inghubs.broker_firm.entity.Asset;
import com.inghubs.broker_firm.entity.User;
import com.inghubs.broker_firm.enums.ROLE;
import com.inghubs.broker_firm.enums.TransactionType;
import com.inghubs.broker_firm.exception.BadRequestException;
import com.inghubs.broker_firm.request.AssetTransactionRequest;
import com.inghubs.broker_firm.request.CreateCustomerRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.boot.test.context.SpringBootTest;

import com.inghubs.broker_firm.repository.UserRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

@SpringBootTest
@ExtendWith(MockitoExtension.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class CustomerServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private BCryptPasswordEncoder bCryptPasswordEncoder;

    @InjectMocks
    private CustomerService customerService;

    private Validator validator;

    @BeforeAll
    public void setUp(){
        MockitoAnnotations.openMocks(this);
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    public void amountCannotBeNegative(){
        AssetTransactionRequest assetTransactionRequest = new AssetTransactionRequest();
        assetTransactionRequest.setAssetName("TRY");
        assetTransactionRequest.setAmount(-5.0);
        assetTransactionRequest.setTransactionType(TransactionType.WITHDRAW);

        Set<ConstraintViolation<AssetTransactionRequest>> violations = validator.validate(assetTransactionRequest);
        assertThat(violations).extracting(ConstraintViolation::getMessage).contains(
            "The amount to deposit/withdraw must be greater than 0"
        );
    }

    @Test
    public void createCustomerExistingUsername() {
        CreateCustomerRequest request = new CreateCustomerRequest();
        request.setUsername("cust1");
        request.setPassword("cust123");

        when(userRepository.findByUsername(request.getUsername())).thenReturn(Optional.of(new User()));

        assertThrows(BadRequestException.class, () -> customerService.createCustomer(request));
    }

    @Test
    public void createCustomerUniqueUsername() {
        CreateCustomerRequest request = new CreateCustomerRequest();
        request.setUsername("cust1");
        request.setPassword("cust123");

        when(userRepository.findByUsername(request.getUsername())).thenReturn((Optional.empty()));

        when(bCryptPasswordEncoder.encode(request.getPassword())).thenReturn("hashedPassword");

        User savedUser = new User();
        savedUser.setId(UUID.randomUUID());
        savedUser.setUsername(request.getUsername());
        savedUser.setPassword("hashedPassword");
        savedUser.setRole(ROLE.CUSTOMER);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("cust1");
        userDTO.setRole(ROLE.CUSTOMER);

        when(modelMapper.map(any(User.class), eq(UserDTO.class)))
            .thenAnswer(inv -> {
                User u = inv.getArgument(0);
                var dto = new UserDTO();
                dto.setUsername(u.getUsername());
                dto.setRole(u.getRole());
                return dto;
            });

        UserDTO result = customerService.createCustomer(request);

        assertNotNull(result);
        assertEquals("cust1", result.getUsername());
        assertEquals(ROLE.CUSTOMER, result.getRole());
    }

    @Test
    public void depositMoney(){
        User savedUser = new User();
        savedUser.setId(UUID.randomUUID());
        savedUser.setUsername("cust1");
        savedUser.setPassword("hashedPassword");
        savedUser.setRole(ROLE.CUSTOMER);

        Asset asset = new Asset();
        asset.setSize(10.0);
        asset.setName("TRY");
        asset.setUsableSize(5.0);
        asset.setUser(savedUser);
        savedUser.setAssets(List.of(asset));
        when(userRepository.findById(any(UUID.class))).thenReturn(Optional.of(savedUser));
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        AssetTransactionRequest assetTransactionRequest = new AssetTransactionRequest();
        assetTransactionRequest.setAssetName("TRY");
        assetTransactionRequest.setAmount(100.0);
        assetTransactionRequest.setTransactionType(TransactionType.DEPOSIT);

        //compare against
        AssetDTO assetDTO = new AssetDTO();
        assetDTO.setSize(110.0);
        assetDTO.setUsableSize(105.0);
        assetDTO.setName("TRY");

        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("cust1");
        userDTO.setRole(ROLE.CUSTOMER);
        userDTO.setAssets(List.of(assetDTO));

        when(modelMapper.map(any(User.class), eq(UserDTO.class)))
            .thenAnswer(inv -> {
                User u = inv.getArgument(0);
                var dto = new UserDTO();
                dto.setUsername(u.getUsername());
                dto.setRole(u.getRole());
                var a = u.getAssets().get(0);
                var adto = new AssetDTO();
                adto.setName(a.getName());
                adto.setSize(a.getSize());
                adto.setUsableSize(a.getUsableSize());
                dto.setAssets(List.of(adto));
                return dto;
            });

        UserDTO result = customerService.depositOrWithdraw(savedUser.getId(),assetTransactionRequest);
        assertThat(result.getAssets().get(0).getName()).isEqualTo("TRY");
        assertThat(result.getAssets().get(0).getSize()).isEqualTo(110.0);
        assertThat(result.getAssets().get(0).getUsableSize()).isEqualTo(105.0);
    }

    @Test
    public void validateCanDepositWithNoTRYBalance(){
        User savedUser = new User();
        savedUser.setId(UUID.randomUUID());
        savedUser.setUsername("cust1");
        savedUser.setPassword("hashedPassword");
        savedUser.setRole(ROLE.CUSTOMER);
        when(userRepository.findById(any(UUID.class))).thenReturn(Optional.of(savedUser));
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        AssetTransactionRequest assetTransactionRequest = new AssetTransactionRequest();
        assetTransactionRequest.setAssetName("TRY");
        assetTransactionRequest.setAmount(100.0);
        assetTransactionRequest.setTransactionType(TransactionType.DEPOSIT);

        when(modelMapper.map(any(User.class), eq(UserDTO.class)))
            .thenAnswer(inv -> {
                User u = inv.getArgument(0);
                var dto = new UserDTO();
                dto.setUsername(u.getUsername());
                dto.setRole(u.getRole());
                var a = u.getAssets().get(0);
                var adto = new AssetDTO();
                adto.setName(a.getName());
                adto.setSize(a.getSize());
                adto.setUsableSize(a.getUsableSize());
                dto.setAssets(List.of(adto));
                return dto;
            });

        UserDTO result = customerService.depositOrWithdraw(savedUser.getId(),assetTransactionRequest);
        assertThat(result.getAssets().get(0).getName()).isEqualTo("TRY");
        assertThat(result.getAssets().get(0).getSize()).isEqualTo(100.0);
        assertThat(result.getAssets().get(0).getUsableSize()).isEqualTo(100.0);
    }

    @Test
    public void validateCantDepositNonTRY(){
        AssetTransactionRequest assetTransactionRequest = new AssetTransactionRequest();
        assetTransactionRequest.setAssetName("EUR");
        assetTransactionRequest.setAmount(100.0);
        assetTransactionRequest.setTransactionType(TransactionType.DEPOSIT);

        assertThrows(BadRequestException.class, () -> customerService.depositOrWithdraw(UUID.randomUUID(), assetTransactionRequest));
    }

    @Test
    public void withdrawMoney(){
       User savedUser = new User();
       savedUser.setId(UUID.randomUUID());
       savedUser.setUsername("cust1");
       savedUser.setPassword("hashedPassword");
       savedUser.setRole(ROLE.CUSTOMER);

       Asset asset = new Asset();
       asset.setSize(10.0);
       asset.setName("TRY");
       asset.setUsableSize(5.0);
       asset.setUser(savedUser);
       savedUser.setAssets(List.of(asset));
       when(userRepository.findById(any(UUID.class))).thenReturn(Optional.of(savedUser));
       when(userRepository.save(any(User.class))).thenReturn(savedUser);

       AssetTransactionRequest assetTransactionRequest = new AssetTransactionRequest();
       assetTransactionRequest.setAssetName("TRY");
       assetTransactionRequest.setAmount(5.0);
       assetTransactionRequest.setTransactionType(TransactionType.WITHDRAW);

        when(modelMapper.map(any(User.class), eq(UserDTO.class)))
            .thenAnswer(inv -> {
                User u = inv.getArgument(0);
                var dto = new UserDTO();
                dto.setUsername(u.getUsername());
                dto.setRole(u.getRole());
                var a = u.getAssets().get(0);
                var adto = new AssetDTO();
                adto.setName(a.getName());
                adto.setSize(a.getSize());
                adto.setUsableSize(a.getUsableSize());
                dto.setAssets(List.of(adto));
                return dto;
            });

       UserDTO result = customerService.depositOrWithdraw(savedUser.getId(),assetTransactionRequest);
       assertThat(result.getAssets().get(0).getName()).isEqualTo("TRY");
       assertThat(result.getAssets().get(0).getSize()).isEqualTo(5.0);
       assertThat(result.getAssets().get(0).getUsableSize()).isEqualTo(0.0);
    }

    @Test
    public void validateCantWithdrawMoreThanBalance(){
        User savedUser = new User();
        savedUser.setId(UUID.randomUUID());
        savedUser.setUsername("cust1");
        savedUser.setPassword("hashedPassword");
        savedUser.setRole(ROLE.CUSTOMER);

        Asset asset = new Asset();
        asset.setSize(10.0);
        asset.setName("TRY");
        asset.setUsableSize(0.0);
        asset.setUser(savedUser);
        savedUser.setAssets(List.of(asset));
        when(userRepository.findById(any(UUID.class))).thenReturn(Optional.of(savedUser));

        AssetTransactionRequest assetTransactionRequest = new AssetTransactionRequest();
        assetTransactionRequest.setAssetName("TRY");
        assetTransactionRequest.setAmount(5.0);
        assetTransactionRequest.setTransactionType(TransactionType.WITHDRAW);

        assertThrows(BadRequestException.class, ()->customerService.depositOrWithdraw(savedUser.getId(), assetTransactionRequest));
    }

    @Test
    public void validateCantWithdrawIfNoTRYBalance(){
        User savedUser = new User();
        savedUser.setId(UUID.randomUUID());
        savedUser.setUsername("cust1");
        savedUser.setPassword("hashedPassword");
        savedUser.setRole(ROLE.CUSTOMER);

        when(userRepository.findById(any(UUID.class))).thenReturn(Optional.of(savedUser));
        AssetTransactionRequest assetTransactionRequest = new AssetTransactionRequest();
        assetTransactionRequest.setAssetName("TRY");
        assetTransactionRequest.setAmount(5.0);
        assetTransactionRequest.setTransactionType(TransactionType.WITHDRAW);

        assertThrows(BadRequestException.class,
            ()-> customerService.depositOrWithdraw(savedUser.getId(), assetTransactionRequest));
    }
}
