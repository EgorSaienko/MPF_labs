package org.example.db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CommentDao {

    // Метод init() залишається без змін
    public void init() throws SQLException {
        try (var c = Db.get(); var st = c.createStatement()) {
            st.execute("""
        create table if not exists comments(
          id identity primary key,
          author varchar(64) not null,
          text   varchar(1000) not null,
          created_at timestamp not null default current_timestamp
        )""");
        }
    }

    /**
     * Додає новий коментар до бази даних і повертає згенерований ID.
     * * @param author Автор коментаря.
     * @param text Текст коментаря.
     * @return Згенерований ID нового запису.
     * @throws SQLException Якщо виникла помилка БД.
     */
    // ЗМІНА: Змінено тип повернення з 'void' на 'long'
    public long add(String author, String text) throws SQLException {
        // Додаємо другий аргумент PreparedStatement.RETURN_GENERATED_KEYS,
        // щоб повідомити H2 про необхідність повернути ID.
        String sql = "insert into comments(author,text) values(?,?)";

        try (var c = Db.get();
             var ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, author);
            ps.setString(2, text);

            int affectedRows = ps.executeUpdate();

            if (affectedRows == 0) {
                // Якщо жоден рядок не було вставлено, це помилка
                throw new SQLException("Creating comment failed, no rows affected.");
            }

            // Отримання згенерованого ключа (ID)
            try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getLong(1);
                } else {
                    // Якщо вставлено рядок, але ID не отримано, це також помилка
                    throw new SQLException("Creating comment failed, no generated ID obtained.");
                }
            }
        }
    }

    // Метод list() залишається без змін
    public List<Map<String,Object>> list() throws SQLException {
        try (var c = Db.get();
             var ps = c.prepareStatement("select id,author,text,created_at from comments order by id desc");
             var rs = ps.executeQuery()) {
            var out = new ArrayList<Map<String,Object>>();
            while (rs.next()) {
                out.add(Map.of(
                        "id", rs.getLong("id"),
                        "author", rs.getString("author"),
                        "text", rs.getString("text"),
                        "createdAt", rs.getTimestamp("created_at").toInstant().toString()
                ));
            }
            return out;
        }
    }
}