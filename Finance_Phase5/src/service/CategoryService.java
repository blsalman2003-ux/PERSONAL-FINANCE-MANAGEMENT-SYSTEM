package service;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;
import java.util.*;
import java.util.stream.Collectors;
import model.Category;

public class CategoryService {

    public static List<Category> getAll() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT c FROM Category c", Category.class).getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching categories: " + e.getMessage());
            return new ArrayList<>();
        } finally {
            em.close();
        }
    }

    public static List<Category> searchByName(String keyword) {
        return getAll().stream()
                .filter(c -> c.getName().toLowerCase().contains(keyword.toLowerCase()))
                .collect(Collectors.toList());
    }

    public static List<Category> sortByName() {
        return getAll().stream()
                .sorted(Comparator.comparing(c -> c.getName().toLowerCase()))
                .collect(Collectors.toList());
    }

    public static void addCategory(Category category) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(category);
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            System.err.println("Error adding category: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    public static void updateCategory(String id, String newName) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Category c = em.find(Category.class, Integer.parseInt(id));
            if (c != null) { c.setName(newName); em.merge(c); tx.commit(); }
            else tx.rollback();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            System.err.println("Error updating category: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    public static void deleteCategory(String id) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Category c = em.find(Category.class, Integer.parseInt(id));
            if (c != null) { em.remove(c); tx.commit(); }
            else tx.rollback();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            System.err.println("Error deleting category: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    public static boolean isDuplicate(String name) {
        return getAll().stream().anyMatch(c -> c.getName().equalsIgnoreCase(name));
    }
}
