package ipod.db;

import ipod.exceptions.StorageException;
import ipod.model.Track;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class MusicRepository implements AutoCloseable {

    private static final String SELECT = """
            SELECT t.id, a.name AS artist, t.album, t.title, t.release_year, t.file
            FROM track t JOIN artist a ON a.id = t.artist_id
            """;

    private final Connection connection;

    public MusicRepository(String url) {
        try {
            connection = DriverManager.getConnection(url, "sa", "");
            createTables();
        } catch (SQLException e) {
            throw new StorageException("Не удалось открыть базу: " + url, e);
        }
    }

    private void createTables() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS artist (
                        id   INT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(255) NOT NULL UNIQUE
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS track (
                        id           INT AUTO_INCREMENT PRIMARY KEY,
                        title        VARCHAR(255) NOT NULL,
                        album        VARCHAR(255),
                        release_year INT,
                        file         VARCHAR(255) NOT NULL,
                        artist_id    INT NOT NULL REFERENCES artist(id),
                        UNIQUE (artist_id, title)
                    )""");
        }
    }

    /** Добавляет треки; уже существующие не дублируются (MERGE). */
    public void importTracks(List<Track> tracks) {
        String mergeArtist = "MERGE INTO artist (name) KEY (name) VALUES (?)";
        String findArtist = "SELECT id FROM artist WHERE name = ?";
        String mergeTrack = """
                MERGE INTO track (title, album, release_year, file, artist_id)
                KEY (title, artist_id) VALUES (?, ?, ?, ?, ?)""";

        try (PreparedStatement ma = connection.prepareStatement(mergeArtist);
             PreparedStatement fa = connection.prepareStatement(findArtist);
             PreparedStatement mt = connection.prepareStatement(mergeTrack)) {

            for (Track t : tracks) {
                ma.setString(1, t.getArtist());
                ma.executeUpdate();

                int artistId;
                fa.setString(1, t.getArtist());
                try (ResultSet rs = fa.executeQuery()) {
                    rs.next();
                    artistId = rs.getInt(1);
                }

                mt.setString(1, t.getTitle());
                mt.setString(2, t.getAlbum());
                mt.setInt(3, t.getYear());
                mt.setString(4, t.getFile());
                mt.setInt(5, artistId);
                mt.executeUpdate();
            }
        } catch (SQLException e) {
            throw new StorageException("Ошибка импорта треков", e);
        }
    }

    public List<String> findArtists() {
        List<String> result = new ArrayList<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT name FROM artist ORDER BY name")) {
            while (rs.next()) {
                result.add(rs.getString(1));
            }
            return result;
        } catch (SQLException e) {
            throw new StorageException("Ошибка чтения артистов", e);
        }
    }

    public List<Track> findAllTracks() {
        return query(SELECT + " ORDER BY a.name, t.title");
    }

    public List<Track> findTracksByArtist(String artist) {
        return query(SELECT + " WHERE a.name = ? ORDER BY t.title", artist);
    }

    private List<Track> query(String sql, String... params) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Track> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new Track(
                            rs.getInt("id"),
                            rs.getString("artist"),
                            rs.getString("album"),
                            rs.getString("title"),
                            rs.getInt("release_year"),
                            rs.getString("file")));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new StorageException("Ошибка запроса к базе", e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new StorageException("Не удалось закрыть базу", e);
        }
    }
}