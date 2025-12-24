package com.epam.training.food.service;

import com.epam.training.food.data.DataStore;
import com.epam.training.food.data.FileDataStore;
import com.epam.training.food.domain.Cart;
import com.epam.training.food.domain.Credentials;
import com.epam.training.food.domain.Customer;
import com.epam.training.food.domain.Food;
import com.epam.training.food.domain.Order;
import com.epam.training.food.domain.OrderItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DefaultFoodDeliveryService implements FoodDeliveryService {
    private final DataStore dataStore;

    public DefaultFoodDeliveryService(FileDataStore fileDataStore) {
        this.dataStore = fileDataStore;
    }

    @Override
    public Customer authenticate(Credentials credentials) throws AuthenticationException {
        return dataStore.getCustomers().stream()
                .filter(c -> c.getUserName().equals(credentials.getUserName())
                        && c.getPassword().equals(credentials.getPassword()))
                .findFirst()
                .orElseThrow(() -> new AuthenticationException("Invalid username or password"));
    }

    @Override
    public List<Food> listAllFood() {
        return dataStore.getFoods();
    }

    @Override
    public void updateCart(Customer customer, Food food, int pieces) throws LowBalanceException {
        if (pieces < 0) {
            throw new IllegalArgumentException("Pieces must not be negative");
        }

        Cart cart = customer.getCart();
        List<OrderItem> items = cart.getOrderItems();
        if (items == null) {
            items = new ArrayList<>();
            cart.setOrderItems(items);
        }

        Optional<OrderItem> existingOpt = items.stream()
                .filter(i -> i.getFood().equals(food))
                .findFirst();

        BigDecimal currentCartPrice = cart.getPrice() == null ? BigDecimal.ZERO : cart.getPrice();

        if (pieces == 0) {
            if (existingOpt.isEmpty()) {
                throw new IllegalArgumentException("Cannot remove non-existing item from cart");
            }
            OrderItem existing = existingOpt.get();
            BigDecimal newCartPrice = currentCartPrice.subtract(existing.getPrice());
            items.remove(existing);
            cart.setPrice(newCartPrice.max(BigDecimal.ZERO));
            return;
        }

        BigDecimal newItemPrice = food.getPrice().multiply(BigDecimal.valueOf(pieces));

        BigDecimal newCartPrice;
        if (existingOpt.isPresent()) {
            OrderItem existing = existingOpt.get();
            newCartPrice = currentCartPrice.subtract(existing.getPrice()).add(newItemPrice);
        } else {
            newCartPrice = currentCartPrice.add(newItemPrice);
        }

        if (newCartPrice.compareTo(customer.getBalance()) > 0) {
            throw new LowBalanceException("Insufficient balance for this cart update");
        }

        if (existingOpt.isPresent()) {
            OrderItem existing = existingOpt.get();
            existing.setPieces(pieces);
            existing.setPrice(newItemPrice);
        } else {
            OrderItem newItem = new OrderItem(food, pieces, newItemPrice);
            items.add(newItem);
        }

        cart.setPrice(newCartPrice);
    }

    @Override
    public Order createOrder(Customer customer) throws IllegalStateException {
        Cart cart = customer.getCart();
        if (cart == null || cart.getOrderItems() == null || cart.getOrderItems().isEmpty()) {
            throw new IllegalStateException("Cannot create order from empty cart");
        }

        // Create a defensive copy of cart items for the order so that clearing the cart
        // will not affect the already created order.
        List<OrderItem> itemsCopy = new ArrayList<>(cart.getOrderItems());

        Order order = new Order(customer);
        order.setOrderItems(itemsCopy);

        // Persist order and generate id
        Order persistedOrder = dataStore.createOrder(order);

        // Add to customer orders
        customer.getOrders().add(persistedOrder);

        // Deduct order price from customer's balance
        BigDecimal orderPrice = persistedOrder.getPrice();
        customer.setBalance(customer.getBalance().subtract(orderPrice));

        // Empty cart
        cart.setOrderItems(new ArrayList<>());
        cart.setPrice(BigDecimal.ZERO);

        return persistedOrder;
    }
}
