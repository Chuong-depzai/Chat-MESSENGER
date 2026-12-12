package org.example.ungdungchat.client.ui.widgets;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;

import java.io.File;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Component hiển thị Avatar hình tròn hiện đại theo phong cách Messenger/Telegram.
 *
 * <p>Hỗ trợ hiển thị ảnh đại diện thực tế (nếu có file ảnh hoặc URL),
 * tự động bo tròn theo bán kính, có cơ chế fallback sang ký tự viết tắt (initials)
 * và màu nền được tính toán theo bảng màu bảng băm (hash).</p>
 *
 * @author Senior JavaFX Developer
 */
public class Avatar extends StackPane {

    private static final String[] PALETTE = {
            "#FF5C5C", "#FFA726", "#26A69A", "#42A5F5", "#AB47BC",
            "#EC407A", "#7E57C2", "#29B6F6", "#26C6DA", "#66BB6A"
    };

    private static final Map<String, Image> IMAGE_CACHE = new ConcurrentHashMap<>();

    private final Label lblInitial;
    private final ImageView imageView;
    private final Region dotOnline;
    private final double radius;
    private String currentName;
    private String currentAvatarUrl;

    /**
     * Khởi tạo Avatar chỉ với tên hiển thị.
     */
    public Avatar(String name, double radius, boolean isOnline) {
        this(name, null, radius, isOnline);
    }

    /**
     * Khởi tạo Avatar với tên hiển thị và đường dẫn ảnh đại diện.
     */
    public Avatar(String name, String avatarUrl, double radius, boolean isOnline) {
        this.radius = radius;
        this.currentName = name;
        this.currentAvatarUrl = avatarUrl;
        double diameter = radius * 2;

        setMinSize(diameter, diameter);
        setPrefSize(diameter, diameter);
        setMaxSize(diameter, diameter);

        String initial = getInitials(name);
        String bgColor = getColorForName(name);

        lblInitial = new Label(initial);
        lblInitial.setAlignment(Pos.CENTER);
        lblInitial.setMinSize(diameter, diameter);
        lblInitial.setPrefSize(diameter, diameter);
        lblInitial.setMaxSize(diameter, diameter);
        lblInitial.setStyle("-fx-background-color: " + bgColor + ";"
                + "-fx-background-radius: " + radius + ";"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-font-size: " + Math.max(10, (int)(radius * 0.82)) + "px;");

        imageView = new ImageView();
        imageView.setFitWidth(diameter);
        imageView.setFitHeight(diameter);
        imageView.setPreserveRatio(false);

        Circle clip = new Circle(radius);
        clip.setCenterX(radius);
        clip.setCenterY(radius);
        imageView.setClip(clip);
        imageView.setVisible(false);

        getChildren().addAll(lblInitial, imageView);

        dotOnline = new Region();
        double dotSize = Math.max(9, radius * 0.52);
        dotOnline.setMinSize(dotSize, dotSize);
        dotOnline.setPrefSize(dotSize, dotSize);
        dotOnline.setMaxSize(dotSize, dotSize);
        dotOnline.getStyleClass().add("avatar-online-dot");
        dotOnline.setVisible(isOnline);

        StackPane.setAlignment(dotOnline, Pos.BOTTOM_RIGHT);
        getChildren().add(dotOnline);

        updateAvatarImage(avatarUrl);
    }

    /**
     * Cập nhật ảnh đại diện từ file hoặc URL.
     */
    public void updateAvatarImage(String avatarUrl) {
        this.currentAvatarUrl = avatarUrl;
        Image img = loadAvatarImage(avatarUrl);
        if (img != null) {
            imageView.setImage(img);
            imageView.setVisible(true);
            lblInitial.setVisible(false);
        } else {
            imageView.setImage(null);
            imageView.setVisible(false);
            lblInitial.setVisible(true);
        }
    }

    /**
     * Đặt ảnh đại diện và tên mới.
     */
    public void setAvatar(String name, String avatarUrl) {
        setName(name);
        updateAvatarImage(avatarUrl);
    }

    /**
     * Cập nhật trạng thái trực tuyến của avatar.
     */
    public void setOnline(boolean online) {
        dotOnline.setVisible(online);
    }

    /**
     * Cập nhật tên và ký tự viết tắt của avatar.
     */
    public void setName(String name) {
        this.currentName = name;
        lblInitial.setText(getInitials(name));
        String bgColor = getColorForName(name);
        lblInitial.setStyle("-fx-background-color: " + bgColor + ";"
                + "-fx-background-radius: " + radius + ";"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-font-size: " + Math.max(10, (int)(radius * 0.82)) + "px;");
    }

    public String getCurrentAvatarUrl() {
        return currentAvatarUrl;
    }

    /**
     * Nạp Image an toàn với cơ chế cache và hỗ trợ cả file cục bộ lẫn classpath resource.
     */
    public static Image loadAvatarImage(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        if (IMAGE_CACHE.containsKey(url)) {
            return IMAGE_CACHE.get(url);
        }

        try {
            if (url.startsWith("file:") || url.startsWith("http:") || url.startsWith("https:")) {
                Image img = new Image(url, false);
                if (!img.isError()) {
                    IMAGE_CACHE.put(url, img);
                    return img;
                }
            }
            File f = new File(url);
            if (f.exists()) {
                Image img = new Image(f.toURI().toString(), false);
                if (!img.isError()) {
                    IMAGE_CACHE.put(url, img);
                    return img;
                }
            }
        } catch (Exception ignored) {}

        try {
            String path = url;
            if (!path.startsWith("/")) {
                path = "/org/example/ungdungchat/ui/images/" + path;
            }
            InputStream is = Avatar.class.getResourceAsStream(path);
            if (is != null) {
                Image img = new Image(is);
                IMAGE_CACHE.put(url, img);
                return img;
            }
        } catch (Exception ignored) {}

        return null;
    }

    private static String getInitials(String name) {
        if (name == null || name.isBlank()) return "?";
        String trimmed = name.trim();
        String[] parts = trimmed.split("\\s+");
        if (parts.length >= 2) {
            return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
        }
        return trimmed.substring(0, Math.min(2, trimmed.length())).toUpperCase();
    }

    private static String getColorForName(String name) {
        if (name == null || name.isEmpty()) return PALETTE[0];
        int hash = Math.abs(name.hashCode());
        return PALETTE[hash % PALETTE.length];
    }
}
