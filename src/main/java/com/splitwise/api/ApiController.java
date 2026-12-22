package com.splitwise.api;

import com.splitwise.exception.SplitwiseException;
import com.splitwise.model.*;
import com.splitwise.service.Splitwise;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/*
 * A CONTROLLER is the door between the browser and your Java code.
 * REST: the browser sends HTTP requests (GET = read, POST = change)
 * and we answer with JSON. No business rules live here; your service does that.
 */
@RestController              // returned objects are converted to JSON
@RequestMapping("/api")      // every URL below starts with /api
public class ApiController {
    private final Splitwise app = Splitwise.getInstance(); // your Singleton
    // Thread-safe list, because many users can send requests at once.
    private final List<String> groupIds = new CopyOnWriteArrayList<>();

    // DTOs (Data Transfer Objects): the shape of JSON going in and out.
    // A Java "record" is a short, immutable data class.
    record NewGroup(String name) {}
    record NewMember(String name, String email) {}
    record NewExpense(String description, BigDecimal amount, String paidBy,
                      List<String> participants, SplitType splitType, List<BigDecimal> values) {}
    record Payment(String from, String to, BigDecimal amount) {}
    record Member(String id, String name) {} // email is deliberately not sent out
    record ExpenseView(String id, String description, BigDecimal amount, String paidBy) {}
    record GroupView(String id, String name, List<Member> members,
                     List<ExpenseView> expenses, List<Payment> debts) {}

    @GetMapping("/groups")
    public List<GroupView> groups() {
        return groupIds.stream().map(this::view).toList(); // Stream API
    }

    // @RequestBody turns the incoming JSON into a Java object.
    @PostMapping("/groups")
    public GroupView createGroup(@RequestBody NewGroup body) {
        String id = app.createGroup(body.name()).getGroupId();
        groupIds.add(id);
        return view(id);
    }

    // @PathVariable reads the {id} part of the URL.
    @PostMapping("/groups/{id}/members")
    public GroupView addMember(@PathVariable String id, @RequestBody NewMember body) {
        app.getGroup(id); // fail early, so we never create an orphan user
        User user = app.createUser(body.name(), body.email());
        app.addUserToGroup(user.getUserId(), id);
        return view(id);
    }

    @PostMapping("/groups/{id}/expenses")
    public GroupView addExpense(@PathVariable String id, @RequestBody NewExpense e) {
        app.addExpenseToGroup(id, e.description(), e.amount(), e.paidBy(), e.participants(),
                e.splitType(), e.values() == null ? List.of() : e.values());
        return view(id);
    }

    @PostMapping("/groups/{id}/settlements")
    public GroupView settle(@PathVariable String id, @RequestBody Payment p) {
        app.settlePaymentInGroup(id, p.from(), p.to(), p.amount());
        return view(id);
    }

    @PostMapping("/groups/{id}/simplify")
    public GroupView simplify(@PathVariable String id) {
        app.simplifyGroupDebts(id);
        return view(id);
    }

    // Converts your domain object into the JSON shape the screen needs.
    private GroupView view(String id) {
        Group g = app.getGroup(id);
        List<Payment> debts = new ArrayList<>();
        for (User to : g.getMembers()) {
            g.getUserBalances(to.getUserId()).forEach((from, amount) -> {
                if (amount.signum() > 0) debts.add(new Payment(from, to.getUserId(), amount));
            });
        }
        return new GroupView(id, g.getName(),
                g.getMembers().stream().map(u -> new Member(u.getUserId(), u.getName())).toList(),
                g.getExpenses().stream().map(x -> new ExpenseView(x.getExpenseId(),
                        x.getDescription(), x.getTotalAmount(), x.getPaidByUserId())).toList(),
                debts);
    }

    // EXCEPTION HANDLING: your custom exceptions become a clean 400 response.
    @ExceptionHandler(SplitwiseException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> onError(SplitwiseException ex) {
        return Map.of("message", ex.getMessage());
    }
}
