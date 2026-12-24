package com.gotyounexttime.support;

import com.gotyounexttime.common.Money;
import com.gotyounexttime.expense.Expense;
import com.gotyounexttime.expense.ExpenseRepository;
import com.gotyounexttime.expense.ExpenseSplit;
import com.gotyounexttime.expense.SplitStrategy;
import com.gotyounexttime.group.Group;
import com.gotyounexttime.group.GroupMember;
import com.gotyounexttime.group.GroupMemberRepository;
import com.gotyounexttime.group.GroupMemberRole;
import com.gotyounexttime.group.GroupRepository;
import com.gotyounexttime.settlement.Settlement;
import com.gotyounexttime.settlement.SettlementRepository;
import com.gotyounexttime.user.User;
import com.gotyounexttime.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;

public final class TestDataFactory {

    private final UserRepository users;
    private final GroupRepository groups;
    private final GroupMemberRepository members;
    private final ExpenseRepository expenses;
    private final SettlementRepository settlements;
    private final PasswordEncoder passwordEncoder;

    TestDataFactory(
            UserRepository users,
            GroupRepository groups,
            GroupMemberRepository members,
            ExpenseRepository expenses,
            SettlementRepository settlements,
            PasswordEncoder passwordEncoder
    ) {
        this.users = users;
        this.groups = groups;
        this.members = members;
        this.expenses = expenses;
        this.settlements = settlements;
        this.passwordEncoder = passwordEncoder;
    }

    public User user(String name) {
        String slug = name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
        return users.saveAndFlush(new User(slug + "@example.com", name, passwordEncoder.encode("password-123")));
    }

    public Group group(String name, User admin, User... additionalMembers) {
        Group group = groups.saveAndFlush(new Group(name, admin));
        members.save(new GroupMember(group, admin, GroupMemberRole.ADMIN));
        Arrays.stream(additionalMembers)
                .forEach(user -> members.save(new GroupMember(group, user, GroupMemberRole.MEMBER)));
        members.flush();
        return group;
    }

    public Expense equalExpense(Group group, User payer, User creator, long cents, User... participants) {
        Expense expense = new Expense(group, payer, creator, "Shared expense", new Money(cents), SplitStrategy.EQUAL);
        long base = cents / participants.length;
        long remainder = cents % participants.length;
        for (int index = 0; index < participants.length; index++) {
            long share = base + (index < remainder ? 1 : 0);
            expense.addSplit(new ExpenseSplit(expense, participants[index], new Money(share)));
        }
        return expenses.saveAndFlush(expense);
    }

    public Settlement settlement(Group group, User from, User to, long cents) {
        return settlements.saveAndFlush(new Settlement(group, from, to, new Money(cents)));
    }
}
