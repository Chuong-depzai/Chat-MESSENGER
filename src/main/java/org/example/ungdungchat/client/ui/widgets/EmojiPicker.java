package org.example.ungdungchat.client.ui.widgets;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Popup chọn biểu tượng cảm xúc (EmojiPicker) hiện đại với lưới tab theo chủ đề:
 * Mặt cười, Cử chỉ & Tình cảm, Động vật & Tự nhiên, Đồ ăn, Biểu tượng & Vật dụng.
 *
 * @author Senior JavaFX Developer
 */
public class EmojiPicker {

    private static final Map<String, String[]> EMOJI_CATEGORIES = new LinkedHashMap<>();

    static {
        EMOJI_CATEGORIES.put("Mặt cười", new String[]{
                "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "😊", "😇",
                "🙂", "🙃", "😉", "😌", "😍", "🥰", "😘", "😗", "😋", "😛",
                "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🤩", "🥳", "😏", "😒",
                "😞", "😔", "😟", "🥺", "😢", "😭", "😤", "😠", "😡", "🤯",
                "😳", "🥵", "🥶", "😱", "😨", "😰", "🤔", "🤗", "🤫", "😴"
        });

        EMOJI_CATEGORIES.put("Cử chỉ & Tim", new String[]{
                "👍", "👎", "👌", "🤌", "✌️", "🤞", "🫰", "🤟", "🤘", "🤙",
                "👋", "🤚", "🖐️", "✋", "👏", "🙌", "👐", "🤲", "🤝", "🙏",
                "💪", "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎",
                "💔", "❤️‍🔥", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "✨"
        });

        EMOJI_CATEGORIES.put("Động vật", new String[]{
                "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯",
                "🦁", "🐮", "🐷", "🐸", "🐵", "🐔", "🐧", "🐦", "🐤", "🦆",
                "🦅", "🦉", "🦇", "🐺", "🐴", "🦄", "🐝", "🐛", "🦋", "🐌",
                "🐞", "🐢", "🐍", "🐙", "🐬", "🐳", "🦈", "🌸", "🌹", "🌻"
        });

        EMOJI_CATEGORIES.put("Đồ ăn", new String[]{
                "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🍒",
                "🍑", "🍍", "🥑", "🥕", "🌽", "🥐", "🍞", "🧀", "🍳", "🥞",
                "🍔", "🍟", "🍕", "🥪", "🌮", "🍜", "🍝", "🍣", "🍦", "🎂",
                "🍰", "🍫", "🍬", "🍭", "☕", "🍵", "🧋", "🍺", "🍻", "🍷"
        });

        EMOJI_CATEGORIES.put("Vật dụng", new String[]{
                "⚽", "🏀", "🏈", "🎾", "🎯", "🎮", "🕹️", "🎲", "🚗", "✈️",
                "🚀", "🛸", "🚲", "📱", "💻", "⌨️", "📷", "📸", "💡", "💰",
                "💎", "🔑", "🔒", "🎁", "🎈", "🎉", "🎊", "🏆", "🔥", "⚡",
                "🌈", "☀️", "🌙", "☁️", "❄️", "🔔", "🎵", "🎶", "💯", "✅"
        });
    }

    private EmojiPicker() {}

    /**
     * Mở popup emoji neo tại Node giao diện chỉ định.
     *
     * @param anchor Node neo (nút emoji cạnh composer)
     * @param onEmojiSelected Callback khi người dùng chọn 1 emoji
     */
    public static void show(Node anchor, Consumer<String> onEmojiSelected) {
        ContextMenu popup = new ContextMenu();
        popup.setAutoHide(true);

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setPrefWidth(320);
        tabPane.setPrefHeight(230);
        tabPane.getStyleClass().add("emoji-tab-pane");

        for (Map.Entry<String, String[]> entry : EMOJI_CATEGORIES.entrySet()) {
            Tab tab = new Tab(entry.getKey());

            FlowPane flow = new FlowPane(4, 4);
            flow.setAlignment(Pos.CENTER);
            flow.setPrefWrapLength(300);
            flow.setPadding(new Insets(8));

            for (String emoji : entry.getValue()) {
                String clean = EmojiText.cleanEmoji(emoji);
                Button btn = new Button(clean);
                btn.getStyleClass().add("btn-emoji-item");
                btn.setStyle("-fx-font-size: 18px; -fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 3 5; -fx-text-fill: -color-text;");
                btn.setOnAction(e -> {
                    popup.hide();
                    if (onEmojiSelected != null) {
                        onEmojiSelected.accept(clean);
                    }
                });
                flow.getChildren().add(btn);
            }

            ScrollPane scroll = new ScrollPane(flow);
            scroll.setFitToWidth(true);
            scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

            tab.setContent(scroll);
            tabPane.getTabs().add(tab);
        }

        VBox container = new VBox(tabPane);
        container.getStyleClass().add("emoji-picker-container");
        container.setStyle("-fx-background-color: -color-surface; -fx-background-radius: 12px; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.15), 10, 0, 0, 4);");

        CustomMenuItem item = new CustomMenuItem(container, false);
        popup.getItems().add(item);
        popup.show(anchor, javafx.geometry.Side.TOP, 0, -10);
    }
}
