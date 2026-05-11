package com.example.game;

import javafx.animation.AnimationTimer;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.media.AudioClip;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.*;

public class ColorShiftGame extends Application {

    private Pane root;

    private final int WIDTH = 600;
    private final int HEIGHT = 800;

    private Player player;

    private boolean moveLeft;
    private boolean moveRight;

    private final List<GameObject> objects = new ArrayList<>();
    private final Random random = new Random();

    private Label scoreLabel;
    private Label timeLabel;
    private Label bestLabel;

    private int score = 0;
    private int bestScore = 0;

    private boolean gameOver = false;
    private boolean gameStarted = false;

    private long startTime;
    private long lastSpeedIncrease = 0;

    private double gameSpeed = 2.0;

    private AudioClip bonusSound;
    private AudioClip hitSound;

    @Override
    public void start(Stage stage) {

        root = new Pane();
        root.setStyle("-fx-background-color: linear-gradient(to bottom, #0b1320, #1c2541);");

        Scene scene = new Scene(root, WIDTH, HEIGHT);

        bonusSound = new AudioClip(getClass().getResource("/sounds/bonus.wav").toExternalForm());
        hitSound = new AudioClip(getClass().getResource("/sounds/hit.wav").toExternalForm());

        showStartScreen();

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.LEFT) moveLeft = true;
            if (e.getCode() == KeyCode.RIGHT) moveRight = true;
        });

        scene.setOnKeyReleased(e -> {
            if (e.getCode() == KeyCode.LEFT) moveLeft = false;
            if (e.getCode() == KeyCode.RIGHT) moveRight = false;
        });

        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!gameStarted || gameOver) return;

                updateDifficulty();
                updateTimer();
                updatePlayer();
                updateObjects();
                checkCollisions();
            }
        };

        timer.start();

        stage.setTitle("Color Shift");
        stage.setScene(scene);
        stage.show();
    }

    private void showStartScreen() {

        VBox menu = new VBox(18);
        menu.setAlignment(Pos.CENTER);
        menu.setPrefSize(WIDTH, HEIGHT);
        menu.setStyle("-fx-background-color: linear-gradient(to bottom, #0b1320, #1c2541);");

        Label title = new Label("COLOR SHIFT");
        title.setStyle("-fx-text-fill: #4cc9f0; -fx-font-size: 44; -fx-font-weight: bold;");

        Label rules = new Label(
                "ПРАВИЛА:\n\n" +
                        "• Собирай бонусы и меняй цвет\n" +
                        "• Проходи только через свой цвет\n" +
                        "• Скорость растёт со временем"
        );

        rules.setStyle("-fx-text-fill: white; -fx-font-size: 16;");

        Label best = new Label("РЕКОРД: " + bestScore);
        best.setStyle("-fx-text-fill: gold; -fx-font-size: 18;");

        Button start = new Button("СТАРТ");
        start.setStyle("-fx-background-color: #4cc9f0; -fx-font-size: 18;");

        start.setOnAction(e -> {

            root.getChildren().clear();

            gameStarted = true;
            gameOver = false;

            score = 0;
            gameSpeed = 2.0;

            createPlayer();
            createUI();
            createObjects();

            startTime = System.currentTimeMillis();
        });

        menu.getChildren().addAll(title, rules, best, start);
        root.getChildren().add(menu);
    }

    private void createUI() {

        scoreLabel = new Label("Счёт: 0");
        scoreLabel.setStyle("-fx-text-fill: white; -fx-font-size: 20;");
        scoreLabel.setLayoutX(20);
        scoreLabel.setLayoutY(20);

        timeLabel = new Label("Время: 0с");
        timeLabel.setStyle("-fx-text-fill: white; -fx-font-size: 20;");
        timeLabel.setLayoutX(20);
        timeLabel.setLayoutY(50);

        bestLabel = new Label("Рекорд: " + bestScore);
        bestLabel.setStyle("-fx-text-fill: gold; -fx-font-size: 20;");
        bestLabel.setLayoutX(20);
        bestLabel.setLayoutY(80);

        root.getChildren().addAll(scoreLabel, timeLabel, bestLabel);
    }

    private void createPlayer() {
        player = new Player(WIDTH / 2.0 - 20, HEIGHT - 120);
        root.getChildren().add(player.view);
    }

    private void createObjects() {
        for (int i = 0; i < 8; i++) spawnObject();
    }

    private void spawnObject() {

        double x = random.nextInt(WIDTH - 80);
        double y = -random.nextInt(800);

        if (random.nextBoolean()) {
            Obstacle o = new Obstacle(x, y, randomColor());
            objects.add(o);
            root.getChildren().add(o.view);
        } else {
            Bonus b = new Bonus(x, y, randomColor());
            objects.add(b);
            root.getChildren().add(b.view);
        }
    }

    private void updatePlayer() {

        if (moveLeft) player.x -= 5;
        if (moveRight) player.x += 5;

        player.x = Math.max(0, Math.min(WIDTH - 40, player.x));
        player.update();
    }

    private void updateObjects() {

        for (GameObject obj : objects) {
            obj.y += gameSpeed;
            obj.update();
        }

        List<GameObject> remove = new ArrayList<>();

        for (GameObject obj : objects) {
            if (obj.y > HEIGHT + 100) {
                root.getChildren().remove(obj.view);
                remove.add(obj);
            }
        }

        objects.removeAll(remove);
        while (objects.size() < 8) spawnObject();
    }

    private void updateTimer() {
        long sec = (System.currentTimeMillis() - startTime) / 1000;
        timeLabel.setText("Время: " + sec + "с");
    }

    private void updateDifficulty() {
        if (System.currentTimeMillis() - lastSpeedIncrease > 5000) {
            gameSpeed += 0.3;
            lastSpeedIncrease = System.currentTimeMillis();
        }
    }

    private void checkCollisions() {

        for (GameObject obj : new ArrayList<>(objects)) {

            if (player.view.getBoundsInParent().intersects(obj.view.getBoundsInParent())) {

                CollisionContext c = new CollisionContext(player, obj);

                CollisionHandler chain = new ColorCheckHandler();
                CollisionHandler bonus = new BonusHandler();
                CollisionHandler damage = new DamageHandler();

                chain.setNext(bonus);
                bonus.setNext(damage);

                chain.handle(c);

                if (c.removeObject) {
                    root.getChildren().remove(obj.view);
                    objects.remove(obj);
                }

                if (gameOver) return;
            }
        }
    }

    private void shake() {

        TranslateTransition tt = new TranslateTransition(Duration.millis(50), root);
        tt.setFromX(0);
        tt.setByX(10);
        tt.setCycleCount(6);
        tt.setAutoReverse(true);
        tt.play();
    }

    private void endGame() {

        gameOver = true;

        bestScore = Math.max(bestScore, score);

        hitSound.play();
        shake();

        VBox box = new VBox(15);
        box.setAlignment(Pos.CENTER);
        box.setPrefSize(WIDTH, HEIGHT);
        box.setStyle("-fx-background-color: rgba(0,0,0,0.85);");

        Label over = new Label("ИГРА ОКОНЧЕНА");
        over.setStyle("-fx-text-fill: red; -fx-font-size: 40;");

        Label sc = new Label("Счёт: " + score);
        sc.setStyle("-fx-text-fill: white; -fx-font-size: 22;");

        Label best = new Label("Рекорд: " + bestScore);
        best.setStyle("-fx-text-fill: gold; -fx-font-size: 22;");

        Button restart = new Button("ЗАНОВО");

        restart.setOnAction(e -> {
            root.getChildren().clear();
            objects.clear();
            showStartScreen();
        });

        box.getChildren().addAll(over, sc, best, restart);
        root.getChildren().add(box);
    }

    private Color randomColor() {
        return switch (random.nextInt(3)) {
            case 0 -> Color.RED;
            case 1 -> Color.BLUE;
            default -> Color.LIMEGREEN;
        };
    }

    abstract class GameObject {
        double x, y;
        Rectangle view;
        Color color;

        GameObject(double x, double y, Color c) {
            this.x = x;
            this.y = y;
            this.color = c;
        }

        void update() {
            view.setX(x);
            view.setY(y);
        }
    }

    class Obstacle extends GameObject {
        Obstacle(double x, double y, Color c) {
            super(x, y, c);
            view = new Rectangle(80, 30);
            view.setFill(c);
            update();
        }
    }

    class Bonus extends GameObject {
        Bonus(double x, double y, Color c) {
            super(x, y, c);
            view = new Rectangle(40, 40);
            view.setArcWidth(40);
            view.setArcHeight(40);
            view.setFill(c);
            update();
        }
    }

    class Player {

        double x, y;
        Circle view;
        Color color = Color.RED;

        Player(double x, double y) {
            this.x = x;
            this.y = y;
            view = new Circle(20);
            view.setFill(color);
            update();
        }

        void setColor(Color c) {

            color = c;
            view.setFill(c);

            ScaleTransition st = new ScaleTransition(Duration.millis(150), view);
            st.setFromX(1);
            st.setFromY(1);
            st.setToX(1.3);
            st.setToY(1.3);
            st.setAutoReverse(true);
            st.setCycleCount(2);
            st.play();
        }

        void update() {
            view.setCenterX(x + 20);
            view.setCenterY(y + 20);
        }
    }

    class CollisionContext {

        Player player;
        GameObject object;

        boolean validColor;
        boolean removeObject;

        public CollisionContext(Player player, GameObject object) {
            this.player = player;
            this.object = object;
        }
    }

    abstract class CollisionHandler {

        CollisionHandler next;

        void setNext(CollisionHandler n) {
            next = n;
        }

        void handle(CollisionContext c) {
            process(c);
            if (next != null) next.handle(c);
        }

        abstract void process(CollisionContext c);
    }

    class ColorCheckHandler extends CollisionHandler {
        public void process(CollisionContext c) {
            c.validColor = c.player.color.equals(c.object.color);
        }
    }

    class BonusHandler extends CollisionHandler {
        public void process(CollisionContext c) {

            if (c.object instanceof Bonus) {

                c.player.setColor(c.object.color);
                bonusSound.play();

                score++;
                scoreLabel.setText("Счёт: " + score);

                c.removeObject = true;
            }
        }
    }

    class DamageHandler extends CollisionHandler {
        public void process(CollisionContext c) {

            if (c.object instanceof Obstacle && !c.validColor) {
                endGame();
            }
        }
    }

    public static void main(String[] args) {
        launch();
    }
}