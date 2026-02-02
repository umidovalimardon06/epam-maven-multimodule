package com.epam.training.food.view;

import com.epam.training.food.domain.Credentials;
import com.epam.training.food.domain.Customer;
import com.epam.training.food.domain.Food;
import com.epam.training.food.domain.Order;
import com.epam.training.food.values.FoodSelection;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class CLIView implements View {

    private final Scanner scanner = new Scanner(System.in);

    @Override
    public Credentials readCredentials() {
        System.out.print("Enter customer name:");
        String name = scanner.nextLine().trim();
        System.out.print("Enter customer password:");
        String password = scanner.nextLine().trim();
        return new Credentials(name, password);
    }

    @Override
    public void printWelcomeMessage(Customer customer) {
        System.out.printf("Welcome, %s. Your balance is: %s EUR.%n", customer.getName(), customer.getBalance());
    }

    @Override
    public void printAllFoods(List<Food> foods) {
        System.out.println();
        System.out.println("Foods offered today:");
        for (Food food : foods) {
            System.out.printf("- %s %s EUR each%n", food.getName(), food.getPrice());
        }
    }

    @Override
    public FoodSelection readFoodSelection(List<Food> foods) {
        System.out.println();
        System.out.print("Please enter the name and amount of food (separated by comma) you would like to buy:");
        String line = scanner.nextLine().trim();
        if (line.isEmpty()) {
            return FoodSelection.NONE;
        }

        String[] parts = line.split(",");
        if (parts.length != 2) {
            System.out.println("Invalid format. Expected: <name>,<amount>");
            return FoodSelection.NONE;
        }

        String name = parts[0].trim();
        int amount;
        try {
            amount = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            System.out.println("Amount must be a number.");
            return FoodSelection.NONE;
        }

        Optional<Food> foodOpt = foods.stream()
                .filter(f -> f.getName().equalsIgnoreCase(name))
                .findFirst();

        if (foodOpt.isEmpty()) {
            System.out.println("Unknown food: " + name);
            return FoodSelection.NONE;
        }

        return new FoodSelection(foodOpt.get(), amount);
    }

    @Override
    public void printAddedToCart(Food food, int pieces) {
        System.out.printf("Added %d piece(s) of %s to the cart.%n", pieces, food.getName());
    }

    @Override
    public void printErrorMessage(String message) {
        System.out.println(message);
    }

    @Override
    public void printOrderCreatedStatement(Order order, BigDecimal balance) {
        System.out.printf("Order (items: %s, price: %s EUR, timestamp: %s) has been confirmed.%n",
                order.getOrderItems().stream().map(i -> i.getFood().getName()).distinct().toList(),
                order.getPrice(),
                order.getTimestampCreated().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        );
        System.out.printf("Your balance is %s EUR.%n", balance);
        System.out.println("Thank you for your purchase.");
    }
}