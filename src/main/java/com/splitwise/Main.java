package com.splitwise;

import com.splitwise.exception.SplitwiseException;
import com.splitwise.model.Group;
import com.splitwise.model.SplitType;
import com.splitwise.model.User;
import com.splitwise.service.Splitwise;
import com.splitwise.util.Money;

import java.util.Arrays;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        Splitwise manager = Splitwise.getInstance();

        System.out.println("\n=========== Creating Users ====================");
        User aditya = manager.createUser("Aditya", "aditya@gmail.com");
        User rohit = manager.createUser("Rohit", "rohit@gmail.com");
        User manish = manager.createUser("Manish", "manish@gmail.com");
        User saurav = manager.createUser("Saurav", "saurav@gmail.com");

        System.out.println("\n=========== Creating Group and Adding Members ====================");
        Group hostel = manager.createGroup("Hostel Expenses");
        for (User u : List.of(aditya, rohit, manish, saurav)) {
            manager.addUserToGroup(u.getUserId(), hostel.getGroupId());
        }

        System.out.println("\n=========== Adding Expenses in group ====================");
        List<String> everyone = Arrays.asList(aditya.getUserId(), rohit.getUserId(), manish.getUserId(), saurav.getUserId());
        manager.addExpenseToGroup(hostel.getGroupId(), "Lunch", Money.of("800"), aditya.getUserId(), everyone, SplitType.EQUAL);

        List<String> dinnerMembers = Arrays.asList(aditya.getUserId(), manish.getUserId(), saurav.getUserId());
        manager.addExpenseToGroup(hostel.getGroupId(), "Dinner", Money.of("700"), manish.getUserId(), dinnerMembers,
                SplitType.EXACT, List.of(Money.of("200"), Money.of("300"), Money.of("200")));

        System.out.println("\n=========== Group Balances ====================");
        manager.showGroupBalances(hostel.getGroupId());

        System.out.println("\n=========== Debt Simplification ====================");
        manager.simplifyGroupDebts(hostel.getGroupId());
        manager.showGroupBalances(hostel.getGroupId());

        System.out.println("\n=========== Invalid input is rejected ====================");
        attempt("Percentages add up to 90",
                () -> manager.addExpenseToGroup(hostel.getGroupId(), "Snacks", Money.of("300"), rohit.getUserId(),
                        dinnerMembers, SplitType.PERCENTAGE, List.of(Money.of("50"), Money.of("20"), Money.of("20"))));
        attempt("Saurav tries to pay Aditya more than he owes",
                () -> manager.settlePaymentInGroup(hostel.getGroupId(), saurav.getUserId(), aditya.getUserId(), Money.of("500")));

        System.out.println("\n=========== Adding Individual Expense ====================");
        manager.addIndividualExpense("Coffee", Money.of("40"), rohit.getUserId(), saurav.getUserId(), SplitType.EQUAL);

        System.out.println("\n=========== User Balances ====================");
        for (User u : List.of(aditya, rohit, manish, saurav)) {
            manager.showUserBalance(u.getUserId());
        }

        System.out.println("\n========== Attempting to remove Rohit from group ==========");
        attempt("Remove Rohit", () -> manager.removeUserFromGroup(rohit.getUserId(), hostel.getGroupId()));

        System.out.println("\n======== Settlement to clear Rohit's debt ==========");
        manager.settlePaymentInGroup(hostel.getGroupId(), rohit.getUserId(), manish.getUserId(), Money.of("200"));

        System.out.println("\n======== Attempting to remove Rohit again ==========");
        attempt("Remove Rohit", () -> manager.removeUserFromGroup(rohit.getUserId(), hostel.getGroupId()));

        System.out.println("\n=========== Updated Group Balances ====================");
        manager.showGroupBalances(hostel.getGroupId());
    }

    private static void attempt(String label, Runnable action) {
        try {
            action.run();
        } catch (SplitwiseException e) {
            System.out.println("REJECTED (" + label + "): " + e.getMessage());
        }
    }
}
