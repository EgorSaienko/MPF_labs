package org.example.web;

import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.example.db.CommentDao;

import java.io.IOException;
import java.sql.SQLException;

@MultipartConfig
public class CommentsServlet extends HttpServlet {
    private static final Logger log = LoggerFactory.getLogger(CommentsServlet.class);
    // Припустимо, що dao має метод add(String author, String text), який повертає long (ID)
    private final CommentDao dao = new CommentDao();
    private final ObjectMapper om = new ObjectMapper();

    // --- GET /comments (Отримати список коментарів) ---
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        try {
            var comments = dao.list();
            om.writeValue(resp.getWriter(), comments);

        } catch (SQLException e) {
            log.error("DB error during GET /comments", e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR); // 500
            resp.getWriter().write("DB error");
        }
    }

    // --- POST /comments (Додати коментар) ---
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        req.setCharacterEncoding("UTF-8");

        String author = req.getParameter("author");
        String text = req.getParameter("text");

        // *** ДОДАТОК 1: Логування вхідних параметрів (це залишаємо для DEBUG) ***
        log.debug("Received POST /comments request. Author: '{}', Text length: {}", author, text != null ? text.length() : 0);

        // Валідація
        String error = validateInput(author, text);
        if (error != null) {
            // *** ДОПОВНЕННЯ 2: Логування помилки валідації (400) ***
            // Використовуємо WARN, оскільки це помилка клієнта.
            log.warn("Validation failed for POST /comments: {}. Author: '{}'", error, author);

            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); // 400
            resp.getWriter().write(error);
            return;
        }

        // Очищення даних від пробілів
        String cleanAuthor = author.trim();
        String cleanText = text.trim();

        try {
            // *** ЗМІНА: Очікуємо ID з методу dao.add() ***
            // Вам потрібно переконатися, що метод add() в CommentDao повертає ID
            long newId = dao.add(cleanAuthor, cleanText);

            // *** ДОПОВНЕННЯ 3: Логування успіху з ID (вимога завдання) ***
            // Успішне додавання — один INFO-лог про новий коментар (мінімум автор і довжина; краще ще й id)
            log.info("New comment successfully created. ID: {}, Author: '{}', Text length: {}",
                    newId, cleanAuthor, cleanText.length());

            resp.setStatus(HttpServletResponse.SC_NO_CONTENT); // 204

        } catch (SQLException e) {
            // *** ДОПОВНЕННЯ 4: Логування помилки БД (500) ***
            // Використовуємо ERROR, оскільки це збій сервера/БД.
            log.error("DB failure (500) during POST /comments for author: {}", cleanAuthor, e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR); // 500
            resp.getWriter().write("DB error");
        }
    }

    // Допоміжний метод для валідації вхідних даних
    private String validateInput(String author, String text) {
        if (author == null || author.trim().isEmpty() || author.trim().length() > 64) {
            return "Author is required and must be max 64 characters.";
        }
        if (text == null || text.trim().isEmpty() || text.trim().length() > 1000) {
            return "Text is required and must be max 1000 characters.";
        }
        return null; // Валідація пройдена успішно
    }
}