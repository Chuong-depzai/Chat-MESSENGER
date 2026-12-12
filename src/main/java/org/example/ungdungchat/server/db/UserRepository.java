package org.example.ungdungchat.server.db;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import org.example.ungdungchat.shared.model.User;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Repository quản lý dữ liệu tài khoản người dùng trong MongoDB và In-Memory.
 *
 * @author Senior JavaFX Developer
 */
public class UserRepository {
    private static final java.util.logging.Logger LOGGER = java.util.logging.Logger.getLogger(UserRepository.class.getName());
    private final MongoCollection<Document> collection;
    private final Map<String, User> memoryStore = new ConcurrentHashMap<>();

    public UserRepository() {
        this.collection = MongoDBManager.getInstance().getCollection("users");
        loadAllFromMongo();
    }

    private void loadAllFromMongo() {
        if (collection != null) {
            try {
                for (Document doc : collection.find()) {
                    User u = docToUser(doc);
                    if (u != null && u.getId() != null) {
                        memoryStore.put(u.getId(), u);
                    }
                }
                LOGGER.info("Đã nạp thành công " + memoryStore.size() + " tài khoản người dùng từ MongoDB.");
            } catch (Exception e) {
                LOGGER.warning("Lỗi nạp người dùng từ MongoDB: " + e.getMessage());
            }
        }
    }

    private User docToUser(Document doc) {
        if (doc == null) return null;
        User u = new User();
        u.setId(doc.getString("_id"));
        u.setUsername(doc.getString("username"));
        u.setEmail(doc.getString("email"));
        u.setPasswordHash(doc.getString("password_hash"));
        u.setDisplayName(doc.getString("display_name"));
        u.setAvatarUrl(doc.getString("avatar_url"));
        u.setCoverUrl(doc.getString("cover_url"));
        u.setBio(doc.getString("bio"));
        if (doc.containsKey("gender")) u.setGender(doc.getString("gender"));
        if (doc.containsKey("date_of_birth")) u.setDateOfBirth(doc.getString("date_of_birth"));
        if (doc.containsKey("phone_number")) u.setPhoneNumber(doc.getString("phone_number"));
        u.setStatus(doc.getString("status"));
        Date ls = doc.getDate("last_seen");
        if (ls != null) u.setLastSeen(ls.toInstant());
        Boolean b = doc.getBoolean("is_banned");
        u.setBanned(b != null && b);
        Date ca = doc.getDate("created_at");
        if (ca != null) u.setCreatedAt(ca.toInstant());
        return u;
    }

    private Document userToDoc(User u) {
        Document doc = new Document("_id", u.getId())
                .append("username", u.getUsername())
                .append("password_hash", u.getPasswordHash())
                .append("display_name", u.getDisplayName())
                .append("avatar_url", u.getAvatarUrl())
                .append("cover_url", u.getCoverUrl())
                .append("bio", u.getBio())
                .append("gender", u.getGender())
                .append("date_of_birth", u.getDateOfBirth())
                .append("phone_number", u.getPhoneNumber())
                .append("status", u.getStatus())
                .append("last_seen", u.getLastSeen() != null ? Date.from(u.getLastSeen()) : new Date())
                .append("is_banned", u.isBanned())
                .append("created_at", u.getCreatedAt() != null ? Date.from(u.getCreatedAt()) : new Date());
        if (u.getEmail() != null && !u.getEmail().isBlank()) {
            doc.append("email", u.getEmail().trim());
        }
        return doc;
    }

    public synchronized boolean save(User user) {
        if (user.getId() == null) {
            user.setId(UUID.randomUUID().toString());
        }
        memoryStore.put(user.getId(), user);

        if (collection != null) {
            try {
                Document doc = userToDoc(user);
                collection.replaceOne(Filters.eq("_id", user.getId()), doc, new com.mongodb.client.model.ReplaceOptions().upsert(true));
                return true;
            } catch (Exception e) {
                LOGGER.warning("Lỗi lưu người dùng vào MongoDB (" + user.getUsername() + "): " + e.getMessage());
                return false;
            }
        }
        return true;
    }

    public User findById(String id) {
        if (id == null) return null;
        if (collection != null) {
            try {
                Document doc = collection.find(Filters.eq("_id", id)).first();
                if (doc != null) {
                    User u = docToUser(doc);
                    if (u != null) {
                        memoryStore.put(u.getId(), u);
                        return u;
                    }
                }
            } catch (Exception ignored) {}
        }
        return memoryStore.get(id);
    }

    public User findByUsername(String username) {
        if (username == null || username.isBlank()) return null;
        String trimmed = username.trim();
        if (collection != null) {
            try {
                Document doc = collection.find(Filters.regex("username", "^" + java.util.regex.Pattern.quote(trimmed) + "$", "i")).first();
                if (doc != null) {
                    User u = docToUser(doc);
                    if (u != null) {
                        memoryStore.put(u.getId(), u);
                        return u;
                    }
                }
            } catch (Exception ignored) {}
        }
        for (User u : memoryStore.values()) {
            if (u.getUsername() != null && u.getUsername().equalsIgnoreCase(trimmed)) return u;
        }
        return null;
    }

    public boolean existsByUsername(String username) {
        return findByUsername(username) != null;
    }

    public User findByEmail(String email) {
        if (email == null || email.isBlank()) return null;
        String trimmed = email.trim();
        if (collection != null) {
            try {
                Document doc = collection.find(Filters.regex("email", "^" + java.util.regex.Pattern.quote(trimmed) + "$", "i")).first();
                if (doc != null) {
                    User u = docToUser(doc);
                    if (u != null) {
                        memoryStore.put(u.getId(), u);
                        return u;
                    }
                }
            } catch (Exception ignored) {}
        }
        for (User u : memoryStore.values()) {
            if (u.getEmail() != null && u.getEmail().equalsIgnoreCase(trimmed)) return u;
        }
        return null;
    }

    public User findByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) return null;
        String trimmed = identifier.trim();
        User u = findByUsername(trimmed);
        if (u == null) {
            u = findByEmail(trimmed);
        }
        if (u == null) {
            u = findById(trimmed);
        }
        return u;
    }

    public List<User> searchUsers(String query) {
        return searchUsers(query, null);
    }

    public List<User> searchUsers(String query, String excludeUserId) {
        List<User> list = new ArrayList<>();
        String q = query != null ? query.trim().toLowerCase() : "";
        for (User u : getAllUsers()) {
            if (excludeUserId != null && excludeUserId.equals(u.getId())) continue;
            if (q.isEmpty() || u.getUsername().toLowerCase().contains(q) || u.getDisplayName().toLowerCase().contains(q)) {
                list.add(u);
            }
        }
        return list;
    }

    public List<User> findByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) return Collections.emptyList();
        List<User> result = new ArrayList<>();
        for (String id : ids) {
            User u = findById(id);
            if (u != null) result.add(u);
        }
        return result;
    }

    public void updateStatus(String userId, String status) {
        User u = findById(userId);
        if (u != null) {
            u.setStatus(status);
            u.setLastSeen(Instant.now());
            memoryStore.put(userId, u);
            if (collection != null) {
                try {
                    collection.updateOne(Filters.eq("_id", userId),
                            Updates.combine(Updates.set("status", status), Updates.set("last_seen", new Date())));
                } catch (Exception ignored) {}
            }
        }
    }

    public void updateProfile(String userId, String displayName, String bio, String avatarUrl) {
        User u = findById(userId);
        if (u != null) {
            if (displayName != null) u.setDisplayName(displayName);
            if (bio != null) u.setBio(bio);
            if (avatarUrl != null) u.setAvatarUrl(avatarUrl);
            memoryStore.put(userId, u);
            if (collection != null) {
                try {
                    collection.updateOne(Filters.eq("_id", userId),
                            Updates.combine(
                                    Updates.set("display_name", u.getDisplayName()),
                                    Updates.set("bio", u.getBio()),
                                    Updates.set("avatar_url", u.getAvatarUrl())));
                } catch (Exception ignored) {}
            }
        }
    }

    public void setBanned(String userId, boolean banned) {
        User u = findById(userId);
        if (u != null) {
            u.setBanned(banned);
            memoryStore.put(userId, u);
            if (collection != null) {
                try {
                    collection.updateOne(Filters.eq("_id", userId), Updates.set("is_banned", banned));
                } catch (Exception ignored) {}
            }
        }
    }

    public synchronized boolean updatePassword(String userIdOrUsername, String newPasswordHash) {
        User u = findById(userIdOrUsername);
        if (u == null) {
            u = findByUsername(userIdOrUsername);
        }
        if (u == null) return false;

        if (collection != null) {
            try {
                collection.updateOne(Filters.eq("_id", u.getId()), Updates.set("password_hash", newPasswordHash));
            } catch (Exception e) {
                LOGGER.warning("Lỗi cập nhật mật khẩu MongoDB (" + u.getUsername() + "): " + e.getMessage());
                return false;
            }
        }
        u.setPasswordHash(newPasswordHash);
        memoryStore.put(u.getId(), u);
        return true;
    }

    public List<User> getAllUsers() {
        if (collection != null) {
            try {
                List<User> list = new ArrayList<>();
                for (Document doc : collection.find()) {
                    User u = docToUser(doc);
                    if (u != null) {
                        list.add(u);
                        memoryStore.put(u.getId(), u);
                    }
                }
                if (!list.isEmpty()) return list;
            } catch (Exception ignored) {}
        }
        return new ArrayList<>(memoryStore.values());
    }

    public long count() {
        if (collection != null) {
            try {
                return collection.countDocuments();
            } catch (Exception ignored) {}
        }
        return memoryStore.size();
    }
}
