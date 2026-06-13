package logic;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;
import javax.persistence.NoResultException;
import model.User;
import service.JPAUtil;

public class AuthService {

    public static String loggedInUserId   = null;
    public static String loggedInUserName = null;

    public static boolean emailExists(String email) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.createQuery("SELECT u FROM User u WHERE u.email = :email", User.class)
              .setParameter("email", email.trim())
              .getSingleResult();
            return true;
        } catch (NoResultException e) {
            return false;
        } catch (Exception e) {
            System.err.println("Error checking email existence: " + e.getMessage());
            return false;
        } finally {
            em.close();
        }
    }

    public static void register(User user) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(user);
            tx.commit();
        } catch (Exception e) {
            if (tx != null && tx.isActive()) tx.rollback();
            System.err.println("Error registering user: " + e.getMessage());
            e.printStackTrace();
        } finally {
            em.close();
        }
    }

    public static boolean login(String email, String password) {
        String hash = HashUtil.md5(password);
        EntityManager em = JPAUtil.getEntityManager();
        try {
            User user = em.createQuery(
                "SELECT u FROM User u WHERE u.email = :email AND u.passwordHash = :hash",
                User.class)
                .setParameter("email", email.trim())
                .setParameter("hash", hash)
                .getSingleResult();
            setLoggedInUser(user.getId(), user.getFullName());
            return true;
        } catch (NoResultException e) {
            return false;
        } catch (Exception e) {
            System.err.println("Login error: " + e.getMessage());
            return false;
        } finally {
            em.close();
        }
    }

    public static void setLoggedInUser(String id, String name) {
        loggedInUserId   = id;
        loggedInUserName = name;
    }

    public static void logout() {
        loggedInUserId   = null;
        loggedInUserName = null;
    }
}
