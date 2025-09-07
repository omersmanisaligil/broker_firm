package com.inghubs.broker_firm.service;

import com.inghubs.broker_firm.dto.OrderDTO;
import com.inghubs.broker_firm.entity.Asset;
import com.inghubs.broker_firm.entity.Order;
import com.inghubs.broker_firm.enums.ROLE;
import com.inghubs.broker_firm.enums.SIDE;
import com.inghubs.broker_firm.enums.STATUS;
import com.inghubs.broker_firm.exception.BadRequestException;
import com.inghubs.broker_firm.repository.UserRepository;
import com.inghubs.broker_firm.repository.OrderRepository;
import com.inghubs.broker_firm.util.Constants;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import com.inghubs.broker_firm.entity.User;
import org.modelmapper.ModelMapper;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ExtendWith(MockitoExtension.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class OrderServiceTest {
    @InjectMocks
    private OrderService orderService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EntityManager entityManager;

    @Mock
    private ModelMapper modelMapper;

    private Validator validator;

    @BeforeAll
    void setUp() {
        MockitoAnnotations.openMocks(this);
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    public void orderSizeCantBeLowerThan0() {
        OrderDTO orderDTO = new OrderDTO();
        orderDTO.setStatus(STATUS.PENDING);
        orderDTO.setPrice(10.0);
        orderDTO.setSize(-5.0);
        orderDTO.setOrderSide(SIDE.SELL);
        orderDTO.setAssetName("USD");
        orderDTO.setId(UUID.randomUUID());

        Set<ConstraintViolation<OrderDTO>> violations = validator.validate(orderDTO);
        assertThat(violations).extracting(ConstraintViolation::getMessage).contains(
            "Size cannot be lower than 0"
        );
    }

    @Test
    public void orderPriceCannotBeLowerThan0() {
        OrderDTO orderDTO = new OrderDTO();
        orderDTO.setStatus(STATUS.PENDING);
        orderDTO.setPrice(-10.0);
        orderDTO.setSize(5.0);
        orderDTO.setOrderSide(SIDE.SELL);
        orderDTO.setAssetName("USD");
        orderDTO.setId(UUID.randomUUID());

        Set<ConstraintViolation<OrderDTO>> violations = validator.validate(orderDTO);
        assertThat(violations).extracting(ConstraintViolation::getMessage).contains(
            "Price cannot be lower than 0"
        );
    }

    @Test
    public void validateCreateValidSellOrder() {
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        Asset usd = new Asset();
        usd.setName("USD");
        usd.setSize(10.0);
        usd.setUsableSize(5.0);
        usd.setUser(user);

        user.setAssets(new ArrayList<>(List.of(usd)));

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(modelMapper.map(any(Order.class), eq(OrderDTO.class)))
            .thenAnswer(inv -> {
                Order o = inv.getArgument(0);
                OrderDTO d = new OrderDTO();
                d.setId(o.getId());
                d.setAssetName(o.getAssetName());
                d.setPrice(o.getPrice());
                d.setSize(o.getSize());
                d.setOrderSide(o.getOrderSide());
                d.setStatus(o.getStatus());
                return d;
            });
        when(modelMapper.map(any(OrderDTO.class), eq(Order.class)))
            .thenAnswer(inv -> {
                OrderDTO d = inv.getArgument(0);
                Order o = new Order();
                o.setId(d.getId());
                o.setAssetName(d.getAssetName());
                o.setPrice(d.getPrice());
                o.setSize(d.getSize());
                o.setOrderSide(d.getOrderSide());
                o.setStatus(d.getStatus());
                return o;
            });

        OrderDTO sell = new OrderDTO();
        sell.setId(UUID.randomUUID());
        sell.setOrderSide(SIDE.SELL);
        sell.setAssetName("USD");
        sell.setPrice(10.0);
        sell.setSize(5.0);

        OrderDTO result = orderService.createOrder(userId, sell);

        assertThat(result.getStatus()).isEqualTo(STATUS.PENDING);

        assertThat(usd.getUsableSize()).isEqualTo(0.0);
        assertThat(usd.getSize()).isEqualTo(10.0);

        verify(orderRepository).save(any(Order.class));
        verify(userRepository).save(user);
    }

    @Test
    public void validateCantSellMoreThanUsableSize() {
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        Asset usd = new Asset();
        usd.setName("USD");
        usd.setSize(10.0);
        usd.setUsableSize(2.0);
        usd.setUser(user);

        user.setAssets(new ArrayList<>(List.of(usd)));

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        OrderDTO sell = new OrderDTO();
        sell.setId(UUID.randomUUID());
        sell.setOrderSide(SIDE.SELL);
        sell.setAssetName("USD");
        sell.setPrice(10.0);
        sell.setSize(5.0);

        assertThrows(BadRequestException.class,
            () -> orderService.createOrder(userId, sell));

        verify(orderRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    public void validateCreateValidBuyOrder() {
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setRole(ROLE.CUSTOMER);

        Asset usd = new Asset();
        usd.setName("USD");
        usd.setSize(10.0);
        usd.setUsableSize(5.0);
        usd.setUser(user);

        Asset tryAsset = new Asset();
        tryAsset.setName("TRY");
        tryAsset.setSize(100000.0);
        tryAsset.setUsableSize(50000.0);
        tryAsset.setUser(user);

        user.setAssets(List.of(usd, tryAsset));

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        when(orderRepository.save(any(Order.class)))
            .thenAnswer(inv -> inv.getArgument(0));

        when(userRepository.save(any(User.class)))
            .thenAnswer(inv -> inv.getArgument(0));

        when(modelMapper.map(any(Order.class), eq(OrderDTO.class)))
            .thenAnswer(inv -> {
                Order o = inv.getArgument(0);
                OrderDTO dto = new OrderDTO();
                dto.setId(o.getId());
                dto.setAssetName(o.getAssetName());
                dto.setPrice(o.getPrice());
                dto.setSize(o.getSize());
                dto.setOrderSide(o.getOrderSide());
                dto.setStatus(o.getStatus());
                return dto;
            });

        when(modelMapper.map(any(OrderDTO.class), eq(Order.class)))
            .thenAnswer(inv -> {
                OrderDTO d = inv.getArgument(0);
                Order o = new Order();
                o.setId(d.getId());
                o.setAssetName(d.getAssetName());
                o.setPrice(d.getPrice());
                o.setSize(d.getSize());
                o.setOrderSide(d.getOrderSide());
                o.setStatus(d.getStatus());
                return o;
            });

        OrderDTO input = new OrderDTO();
        input.setId(UUID.randomUUID());
        input.setStatus(STATUS.PENDING);
        input.setPrice(10.0);
        input.setSize(5.0);
        input.setOrderSide(SIDE.BUY);
        input.setAssetName("USD");

        OrderDTO result = orderService.createOrder(userId, input);

        assertThat(tryAsset.getSize()).isEqualTo(100000.0);
        assertThat(tryAsset.getUsableSize()).isEqualTo(50000.0 - 50.0);

        assertThat(usd.getSize()).isEqualTo(10.0);
        assertThat(usd.getUsableSize()).isEqualTo(5.0);

        assertThat(result.getStatus()).isEqualTo(STATUS.PENDING);
        assertThat(result.getAssetName()).isEqualTo("USD");
        assertThat(result.getPrice()).isEqualTo(10.0);
        assertThat(result.getSize()).isEqualTo(5.0);

        ArgumentCaptor<Order> orderCap = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCap.capture());
        assertThat(orderCap.getValue().getUser().getId()).isEqualTo(userId);

        verify(userRepository).save(user);
    }

    @Test
    public void cantBuyIfNotEnoughTRY() {
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        Asset tryAsset = new Asset();
        tryAsset.setName(Constants.TRY);
        tryAsset.setSize(1000.0);
        tryAsset.setUsableSize(20.0);
        tryAsset.setUser(user);

        user.setAssets(new ArrayList<>(List.of(tryAsset)));

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        OrderDTO buy = new OrderDTO();
        buy.setId(UUID.randomUUID());
        buy.setOrderSide(SIDE.BUY);
        buy.setAssetName("USD");
        buy.setPrice(10.0);
        buy.setSize(5.0);

        assertThrows(BadRequestException.class,
            () -> orderService.createOrder(userId, buy));

        verify(orderRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    public void validateBuyOrderMatching() {
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        Asset tryAsset = new Asset();
        tryAsset.setName(Constants.TRY);
        tryAsset.setSize(1000.0);
        //lets assume we have 50 TRY locked during initial buy order
        tryAsset.setUsableSize(950.0);
        tryAsset.setUser(user);

        user.setAssets(new ArrayList<>(List.of(tryAsset)));

        Order buyOrder = new Order();
        buyOrder.setId(UUID.randomUUID());
        buyOrder.setUser(user);
        buyOrder.setOrderSide(SIDE.BUY);
        buyOrder.setAssetName("USD");
        buyOrder.setPrice(10.0);
        buyOrder.setSize(5.0);
        buyOrder.setStatus(STATUS.PENDING);

        when(orderRepository.findById(buyOrder.getId())).thenReturn(Optional.of(buyOrder));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(modelMapper.map(any(Order.class), eq(OrderDTO.class)))
            .thenAnswer(inv -> {
                Order o = inv.getArgument(0);
                OrderDTO d = new OrderDTO();
                d.setId(o.getId());
                d.setAssetName(o.getAssetName());
                d.setPrice(o.getPrice());
                d.setSize(o.getSize());
                d.setOrderSide(o.getOrderSide());
                d.setStatus(o.getStatus());
                return d;
            });

        OrderDTO result = orderService.matchPendingOrderById(buyOrder.getId());

        assertThat(result.getStatus()).isEqualTo(STATUS.MATCHED);
        assertThat(buyOrder.getStatus()).isEqualTo(STATUS.MATCHED);

        assertThat(tryAsset.getSize()).isEqualTo(950.0);

        Optional<Asset> usd = user.getAssets().stream()
            .filter(a -> "USD".equals(a.getName()))
            .findFirst();

        assertThat(usd).isPresent();
        assertThat(usd.get().getSize()).isEqualTo(5.0);
        assertThat(usd.get().getUsableSize()).isEqualTo(5.0);
    }

    @Test
    public void validateSellOrderMatching() {
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        Asset tryAsset = new Asset();
        tryAsset.setName(Constants.TRY);
        tryAsset.setSize(1000.0);
        tryAsset.setUsableSize(1000.0);
        tryAsset.setUser(user);

        Asset usdAsset = new Asset();
        usdAsset.setName("USD");
        usdAsset.setSize(10.0);
        usdAsset.setUsableSize(7.0);
        usdAsset.setUser(user);

        user.setAssets(new ArrayList<>(List.of(tryAsset, usdAsset)));

        Order sellOrder = new Order();
        sellOrder.setId(UUID.randomUUID());
        sellOrder.setUser(user);
        sellOrder.setOrderSide(SIDE.SELL);
        sellOrder.setAssetName("USD");
        sellOrder.setPrice(10.0);
        sellOrder.setSize(3.0);
        sellOrder.setStatus(STATUS.PENDING);

        when(orderRepository.findById(sellOrder.getId())).thenReturn(Optional.of(sellOrder));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(modelMapper.map(any(Order.class), eq(OrderDTO.class)))
            .thenAnswer(inv -> {
                Order o = inv.getArgument(0);
                OrderDTO d = new OrderDTO();
                d.setId(o.getId());
                d.setAssetName(o.getAssetName());
                d.setPrice(o.getPrice());
                d.setSize(o.getSize());
                d.setOrderSide(o.getOrderSide());
                d.setStatus(o.getStatus());
                return d;
            });

        OrderDTO result = orderService.matchPendingOrderById(sellOrder.getId());

        assertThat(result.getStatus()).isEqualTo(STATUS.MATCHED);
        assertThat(sellOrder.getStatus()).isEqualTo(STATUS.MATCHED);

        assertThat(tryAsset.getSize()).isEqualTo(1030.0);
        assertThat(tryAsset.getUsableSize()).isEqualTo(1030.0);

        assertThat(usdAsset.getSize()).isEqualTo(7.0);
        assertThat(usdAsset.getUsableSize()).isEqualTo(7.0);

        verify(orderRepository).save(any(Order.class));
        verify(userRepository).save(user);
    }

    @Test
    void validateBuyOrderCancellation() {
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        Asset tryAsset = new Asset();
        tryAsset.setName(Constants.TRY);
        tryAsset.setSize(1_000.0);
        tryAsset.setUsableSize(950.0);
        tryAsset.setUser(user);

        user.setAssets(new ArrayList<>(List.of(tryAsset)));

        Order buyOrder = new Order();
        buyOrder.setId(UUID.randomUUID());
        buyOrder.setUser(user);
        buyOrder.setOrderSide(SIDE.BUY);
        buyOrder.setAssetName("USD");
        buyOrder.setPrice(10.0);
        buyOrder.setSize(5.0);
        buyOrder.setStatus(STATUS.PENDING);

        when(orderRepository.findById(buyOrder.getId())).thenReturn(Optional.of(buyOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(modelMapper.map(any(Order.class), eq(OrderDTO.class)))
            .thenAnswer(inv -> {
                Order o = inv.getArgument(0);
                OrderDTO d = new OrderDTO();
                d.setId(o.getId());
                d.setAssetName(o.getAssetName());
                d.setPrice(o.getPrice());
                d.setSize(o.getSize());
                d.setOrderSide(o.getOrderSide());
                d.setStatus(o.getStatus());
                return d;
            });

        OrderDTO dto = orderService.deleteById(buyOrder.getId());

        assertThat(tryAsset.getUsableSize()).isEqualTo(950.0 + 50.0);
        assertThat(dto.getStatus()).isEqualTo(STATUS.CANCELLED);

        verify(orderRepository).save(any(Order.class));
        verify(userRepository).save(user);
    }


    @Test
    void validateSellOrderCancellation() {
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        Asset tryAsset = new Asset();
        tryAsset.setName(Constants.TRY);
        tryAsset.setSize(1_000.0);
        tryAsset.setUsableSize(1_000.0);
        tryAsset.setUser(user);

        Asset usdAsset = new Asset();
        usdAsset.setName("USD");
        usdAsset.setSize(10.0);
        usdAsset.setUsableSize(2.0);
        usdAsset.setUser(user);

        user.setAssets(new ArrayList<>(List.of(tryAsset, usdAsset)));

        Order sellOrder = new Order();
        sellOrder.setId(UUID.randomUUID());
        sellOrder.setUser(user);
        sellOrder.setOrderSide(SIDE.SELL);
        sellOrder.setAssetName("USD");
        sellOrder.setPrice(10.0);
        sellOrder.setSize(3.0);
        sellOrder.setStatus(STATUS.PENDING);

        when(orderRepository.findById(sellOrder.getId())).thenReturn(Optional.of(sellOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(modelMapper.map(any(Order.class), eq(OrderDTO.class)))
            .thenAnswer(inv -> {
                Order o = inv.getArgument(0);
                OrderDTO d = new OrderDTO();
                d.setId(o.getId());
                d.setAssetName(o.getAssetName());
                d.setPrice(o.getPrice());
                d.setSize(o.getSize());
                d.setOrderSide(o.getOrderSide());
                d.setStatus(o.getStatus());
                return d;
            });

        OrderDTO dto = orderService.deleteById(sellOrder.getId());

        assertThat(usdAsset.getUsableSize()).isEqualTo(2.0 + 3.0);
        assertThat(tryAsset.getSize()).isEqualTo(1_000.0);
        assertThat(tryAsset.getUsableSize()).isEqualTo(1_000.0);

        assertThat(dto.getStatus()).isEqualTo(STATUS.CANCELLED);

        verify(orderRepository).save(any(Order.class));
        verify(userRepository).save(user);
    }

}
