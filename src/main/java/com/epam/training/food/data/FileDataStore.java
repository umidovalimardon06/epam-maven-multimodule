package com.epam.training.food.data;

import com.epam.training.food.domain.Customer;
import com.epam.training.food.domain.Food;
import com.epam.training.food.domain.Order;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class FileDataStore implements DataStore {
    private final String inputFolderPath;

    private final List<Customer> customers = new ArrayList<>();
    private final List<Food> foods = new ArrayList<>();
    private final List<Order> orders = new ArrayList<>();

    private final CustomerReader customerReader = new CustomerReader();
    private final FoodReader foodReader = new FoodReader();
    private final OrderWriter orderWriter = new OrderWriter();

    public FileDataStore(String inputFolderPath) {
        this.inputFolderPath = inputFolderPath;
    }

    /**
     * Loads customers and foods from CSV files.
     * Existing in-memory collections are cleared on each call.
     */
    public void init() {
        customers.clear();
        foods.clear();
        // orders are kept in memory only for the lifetime of the application/tests

        var customersPath = Paths.get(inputFolderPath, "customers.csv").toString();
        var foodsPath = Paths.get(inputFolderPath, "foods.csv").toString();

        customers.addAll(customerReader.read(customersPath));
        foods.addAll(foodReader.read(foodsPath));
    }

    @Override
    public List<Customer> getCustomers() {
        return customers;
    }

    @Override
    public List<Food> getFoods() {
        return foods;
    }

    @Override
    public List<Order> getOrders() {
        return orders;
    }

    @Override
    public Order createOrder(Order order) {
        // Generate next id: max existing id + 1, or 0 if there are no orders yet.
        long nextId = orders.stream()
                .map(Order::getOrderId)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .map(id -> id + 1)
                .orElse(0L);

        order.setOrderId(nextId);
        orders.add(order);
        return order;
    }

    @Override
    public void writeOrders() {
        var ordersPath = Paths.get(inputFolderPath, "orders.csv").toString();
        orderWriter.writeOrders(orders, ordersPath);
    }
}
