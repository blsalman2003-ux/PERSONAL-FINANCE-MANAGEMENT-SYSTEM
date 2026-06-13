package service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.*;
import model.Transaction;
import model.CategorySummaryEntry;

public class ReportService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static double getTotalIncome(String userId) {
        return TransactionService.getAll(userId).stream()
                .filter(t -> "Income".equalsIgnoreCase(t.getType()))
                .mapToDouble(Transaction::getAmount).sum();
    }

    public static double getTotalExpense(String userId) {
        return TransactionService.getAll(userId).stream()
                .filter(t -> "Expense".equalsIgnoreCase(t.getType()))
                .mapToDouble(Transaction::getAmount).sum();
    }

    public static double getBalance(String userId) {
        return getTotalIncome(userId) - getTotalExpense(userId);
    }

    public static List<CategorySummaryEntry> getCategorySummaryList(String userId) {
        return TransactionService.getAll(userId).stream()
                .collect(Collectors.groupingBy(
                        t -> t.getCategory() != null ? t.getCategory().getName() : "Unknown",
                        Collectors.summingDouble(Transaction::getAmount)))
                .entrySet().stream()
                .map(e -> new CategorySummaryEntry(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(CategorySummaryEntry::getCategory))
                .collect(Collectors.toList());
    }

   
    public static String buildCategorySummaryText(List<Transaction> transactions) {
        Map<String, Double> incomeMap = new TreeMap<>();
        Map<String, Double> expenseMap = new TreeMap<>();

        for (Transaction t : transactions) {
            String cat = t.getCategory() != null ? t.getCategory().getName() : "Unknown";
            if ("Income".equalsIgnoreCase(t.getType())) {
                incomeMap.merge(cat, t.getAmount(), Double::sum);
            } else {
                expenseMap.merge(cat, t.getAmount(), Double::sum);
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("===== CATEGORY SUMMARY REPORT =====\n\n");
        sb.append("--- INCOME ---\n");
        incomeMap.forEach((cat, amt)
                -> sb.append(String.format("  %-25s  $%.2f%n", cat, amt)));

        sb.append("\n--- EXPENSES ---\n");
        expenseMap.forEach((cat, amt)
                -> sb.append(String.format("  %-25s  $%.2f%n", cat, amt)));

        double totalInc = incomeMap.values().stream().mapToDouble(Double::doubleValue).sum();
        double totalExp = expenseMap.values().stream().mapToDouble(Double::doubleValue).sum();
        sb.append(String.format("%n%-27s  $%.2f%n", "Total Income:", totalInc));
        sb.append(String.format("%-27s  $%.2f%n", "Total Expenses:", totalExp));
        sb.append(String.format("%-27s  $%.2f%n", "Balance:", totalInc - totalExp));
        return sb.toString();
    }

  
    public static String buildMonthlyReport(List<Transaction> transactions, String month) {
        StringBuilder sb = new StringBuilder();
        sb.append("===== MONTHLY REPORT").append(month.isEmpty() ? "" : " — " + month)
                .append(" =====\n\n");

        List<Transaction> incomes = transactions.stream()
                .filter(t -> "Income".equalsIgnoreCase(t.getType())).collect(Collectors.toList());
        List<Transaction> expenses = transactions.stream()
                .filter(t -> "Expense".equalsIgnoreCase(t.getType())).collect(Collectors.toList());

        sb.append("--- INCOME TRANSACTIONS ---\n");
        for (Transaction t : incomes) {
            sb.append(String.format("  %-12s  %-20s  $%.2f%n",
                    t.getDate() != null ? t.getDate().format(FMT) : "N/A",
                    t.getCategory() != null ? t.getCategory().getName() : "Unknown",
                    t.getAmount()));
        }

        sb.append("\n--- EXPENSE TRANSACTIONS ---\n");
        for (Transaction t : expenses) {
            sb.append(String.format("  %-12s  %-20s  $%.2f%n",
                    t.getDate() != null ? t.getDate().format(FMT) : "N/A",
                    t.getCategory() != null ? t.getCategory().getName() : "Unknown",
                    t.getAmount()));
        }

        double totalInc = incomes.stream().mapToDouble(Transaction::getAmount).sum();
        double totalExp = expenses.stream().mapToDouble(Transaction::getAmount).sum();
        sb.append(String.format("%n%-27s  $%.2f%n", "Total Income:", totalInc));
        sb.append(String.format("%-27s  $%.2f%n", "Total Expenses:", totalExp));
        sb.append(String.format("%-27s  $%.2f%n", "Balance:", totalInc - totalExp));
        return sb.toString();
    }

 
    public static String buildFinancialStatement(List<Transaction> transactions,
            LocalDate from, LocalDate to) {
        StringBuilder sb = new StringBuilder();
        sb.append("===== FINANCIAL STATEMENT =====\n");
        sb.append(String.format("Period: %s  to  %s%n%n",
                from.format(FMT), to.format(FMT)));
        sb.append(String.format("%-12s  %-10s  %-20s  %10s%n",
                "Date", "Type", "Category", "Amount"));
        for (int i = 0; i < 60; i++) {
            sb.append("-");
        }
        sb.append("\n");
        double totalInc = 0, totalExp = 0;
        for (Transaction t : transactions) {
            String cat = t.getCategory() != null ? t.getCategory().getName() : "Unknown";
            String date = t.getDate() != null ? t.getDate().format(FMT) : "N/A";
            sb.append(String.format("%-12s  %-10s  %-20s  $%9.2f%n",
                    date, t.getType(), cat, t.getAmount()));
            if ("Income".equalsIgnoreCase(t.getType())) {
                totalInc += t.getAmount();
            } else {
                totalExp += t.getAmount();
            }
        }

        for (int i = 0; i < 60; i++) {
            sb.append("-");
        }
        sb.append("\n");
        sb.append(String.format("%-45s  $%9.2f%n", "Total Income:", totalInc));
        sb.append(String.format("%-45s  $%9.2f%n", "Total Expenses:", totalExp));
        sb.append(String.format("%-45s  $%9.2f%n", "Balance:", totalInc - totalExp));
        return sb.toString();
    }
}
