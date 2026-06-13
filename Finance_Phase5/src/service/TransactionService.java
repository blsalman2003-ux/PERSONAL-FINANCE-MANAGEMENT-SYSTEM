package service;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import model.Category;
import model.Transaction;
import model.User;

public class TransactionService {

    public static final List<String> VALID_TYPES = java.util.Arrays.asList("Income", "Expense");

    public static List<String> validate(String userId, String categoryId,
                                        double amount, String type, LocalDate date) {
        List<String> errors = new ArrayList<>();
        if (userId == null || userId.trim().isEmpty()) {
        errors.add("User must be selected.");
    }
       if (categoryId == null || categoryId.trim().isEmpty()) {
        errors.add("Category must be selected.");
    }
        if (amount <= 0)
            errors.add("Amount must be greater than zero.");
        if (amount <= 0) {
        errors.add("Amount must be greater than zero.");
    }
        else if (!VALID_TYPES.contains(type))
            errors.add("Type must be 'Income' or 'Expense'.");
        if (date == null)
            errors.add("Transaction date must be selected.");
        return errors;
    }


    public static List<Transaction> getAll(String userId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Integer uid = (userId == null || userId.isEmpty()) ? null : Integer.parseInt(userId);
            return em.createQuery(
                "SELECT t FROM Transaction t WHERE t.user.id = :userId", Transaction.class)
                .setParameter("userId", uid)
                .getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching transactions: " + e.getMessage());
            return new ArrayList<>();
        } finally {
            em.close();
        }
    }

    public static List<Transaction> getByDateRange(String userId, LocalDate from, LocalDate to) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Integer uid = Integer.parseInt(userId);
            return em.createQuery(
                "SELECT t FROM Transaction t " +
                "WHERE t.user.id = :uid " +
                "AND t.date BETWEEN :fromDate AND :toDate " +
                "ORDER BY t.date ASC",
                Transaction.class)
                .setParameter("uid", uid)
                .setParameter("fromDate", java.sql.Date.valueOf(from))
                .setParameter("toDate",   java.sql.Date.valueOf(to))
                .getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching by date range: " + e.getMessage());
            return new ArrayList<>();
        } finally {
            em.close();
        }
    }

    public static void add(Transaction t) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            User     managedUser = em.find(User.class,     Integer.parseInt(t.getUserId()));
            Category managedCat  = em.find(Category.class, Integer.parseInt(t.getCategoryId()));
            t.setUser(managedUser);
            t.setCategory(managedCat);
            em.persist(t);
            em.flush();
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            throw new RuntimeException(e);
        } finally {
            em.close();
        }
    }

    public static void update(Transaction updated) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            User     managedUser = em.find(User.class,     Integer.parseInt(updated.getUserId()));
            Category managedCat  = em.find(Category.class, Integer.parseInt(updated.getCategoryId()));
            updated.setUser(managedUser);
            updated.setCategory(managedCat);
            em.merge(updated);
            em.flush();
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            throw new RuntimeException(e);
        } finally {
            em.close();
        }
    }

    public static void delete(String id) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Integer tid = Integer.parseInt(id);
            Transaction t = em.find(Transaction.class, tid);
            if (t != null) { em.remove(t); tx.commit(); }
            else tx.rollback();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            throw new RuntimeException(e);
        } finally {
            em.close();
        }
    }


    public static List<Transaction> searchByCategory(String userId, String keyword) {
        return getAll(userId).stream()
                .filter(t -> t.getCategory() != null &&
                             t.getCategory().getName().toLowerCase().contains(keyword.toLowerCase()))
                .collect(Collectors.toList());
    }

    public static List<Transaction> searchByDate(String userId, LocalDate date) {
        return getAll(userId).stream()
                .filter(t -> t.getDate() != null && t.getDate().equals(date))
                .collect(Collectors.toList());
    }

    public static List<Transaction> searchByCategoryAndDate(String userId, String keyword, LocalDate date) {
        return getAll(userId).stream()
                .filter(t -> t.getCategory() != null &&
                             t.getCategory().getName().toLowerCase().contains(keyword.toLowerCase()))
                .filter(t -> t.getDate() != null && t.getDate().equals(date))
                .collect(Collectors.toList());
    }

    public static List<Transaction> sortByAmount(String userId) {
        return getAll(userId).stream()
                .sorted(Comparator.comparingDouble(Transaction::getAmount))
                .collect(Collectors.toList());
    }

    public static List<Transaction> sortByDate(String userId) {
        return getAll(userId).stream()
                .sorted(Comparator.comparing(Transaction::getDate))
                .collect(Collectors.toList());
    }
}
