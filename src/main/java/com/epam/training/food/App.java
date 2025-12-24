package com.epam.training.food;

import com.epam.training.food.data.FileDataStore;
import com.epam.training.food.domain.Credentials;
import com.epam.training.food.domain.Customer;
import com.epam.training.food.domain.Food;
import com.epam.training.food.domain.Order;
import com.epam.training.food.service.AuthenticationException;
import com.epam.training.food.service.DefaultFoodDeliveryService;
import com.epam.training.food.service.FoodDeliveryService;
import com.epam.training.food.service.LowBalanceException;
import com.epam.training.food.values.FoodSelection;
import com.epam.training.food.view.CLIView;
import com.epam.training.food.view.View;

import java.util.List;

public class App {

    public static void main(String[] args) {
        String inputFolder = args.length > 0 ? args[0] : "test";

        FileDataStore dataStore = new FileDataStore(inputFolder);
        dataStore.init();

        FoodDeliveryService service = new DefaultFoodDeliveryService(dataStore);
        View view = new CLIView();

        try {
            runApplicationLoop(service, view, dataStore);
        } catch (AuthenticationException e) {
            view.printErrorMessage(e.getMessage());
        }
    }

    private static void runApplicationLoop(FoodDeliveryService service, View view, FileDataStore dataStore) {
        Credentials credentials = view.readCredentials();
        Customer customer = service.authenticate(credentials);
        view.printWelcomeMessage(customer);

        List<Food> foods = service.listAllFood();
        view.printAllFoods(foods);

        while (true) {
            FoodSelection selection = view.readFoodSelection(foods);
            if (selection == FoodSelection.NONE) {
                break;
            }

            try {
                service.updateCart(customer, selection.food(), selection.amount());
                view.printAddedToCart(selection.food(), selection.amount());
            } catch (LowBalanceException | IllegalArgumentException e) {
                view.printErrorMessage(e.getMessage());
                // In case of low balance, user can choose again as per specification.
            }
        }

        Order order = service.createOrder(customer);
        dataStore.writeOrders();
        view.printOrderCreatedStatement(order, customer.getBalance());
    }
}