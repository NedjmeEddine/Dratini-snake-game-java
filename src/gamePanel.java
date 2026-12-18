import java.awt.*;
import java.awt.event.*;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import javax.swing.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class gamePanel extends JPanel implements ActionListener{

    static final int SCREEN_WIDTH = 800;
    static final int SCREEN_HEIGHT = 600;
    static final int UNIT_SIZE = 50;
    static final int HEAD_SIZE = 52;
    static final int HEAD_OFFSET = (HEAD_SIZE - UNIT_SIZE) / 2;
    static final int GAME_UNITS = (SCREEN_WIDTH*SCREEN_HEIGHT)/(UNIT_SIZE*UNIT_SIZE);
    static final int DELAY = 120;
    static final int EVOLVE_AT = 10;
    static final int WIN_AT = 25;
    final int x[] = new int[GAME_UNITS];
    final int y[] = new int[GAME_UNITS];
    int bodyParts = 6;
    int applesEaten;
    int bestScore;
    int appleX;
    int appleY;
    char direction = 'R';
    boolean running = false;
    boolean won = false;
    int mouthOpenTicks = 0;
    Timer timer;
    Random random;
    Map<String, Image> dratiniSprites;
    Map<String, Image> dragonairSprites;
    Image berry;
    Image dragonite;
    JButton replayButton;

    gamePanel(){
        random = new Random();
        dratiniSprites = loadSprites("dratini");
        dragonairSprites = loadSprites("dragonair");
        berry = loadImage("berry.png");
        dragonite = loadImage("dragonite.png");
        this.setPreferredSize(new Dimension(SCREEN_WIDTH,SCREEN_HEIGHT));
        this.setBackground(Color.black);
        this.setFocusable(true);
        this.addKeyListener(new MyKeyAdapter());
        this.setLayout(null);
        replayButton = new JButton("Replay");
        replayButton.setBounds(SCREEN_WIDTH / 2 - 75, SCREEN_HEIGHT / 2 + 45, 150, 45);
        replayButton.setFocusable(false);
        replayButton.setVisible(false);
        replayButton.addActionListener(e -> {
            startGame();
            this.requestFocusInWindow();
        });
        this.add(replayButton);
        loadBestScore();
        startGame();
    }
    Map<String, Image> loadSprites(String stage) {
        String names[] = {
            "head_up_closed", "head_up_open", "head_down_closed", "head_down_open",
            "head_left_closed", "head_left_open", "head_right_closed", "head_right_open",
            "body_horizontal", "body_vertical",
            "corner_LT", "corner_TR", "corner_RB", "corner_BL",
            "tail_up", "tail_down", "tail_left", "tail_right"
        };
        Map<String, Image> sprites = new HashMap<>();
        for (String name : names) {
            sprites.put(name, loadImage(stage + "/" + name + ".png"));
        }
        return sprites;
    }
    void loadBestScore() {
        try {
            Path bestFile = Path.of("best-score.txt");
            if (Files.exists(bestFile)) {
                bestScore = Integer.parseInt(Files.readString(bestFile).trim());
            }
        } catch (Exception ignored) {
        }
    }
    void saveBestScore() {
        try {
            Files.writeString(Path.of("best-score.txt"), Integer.toString(bestScore));
        } catch (IOException ignored) {
        }
    }
    Image loadImage(String path) {
        try {
            return ImageIO.read(new File("src/assets/" + path));
        } catch (IOException e) {
            throw new RuntimeException("Missing asset: src/assets/" + path, e);
        }
    }
    void playBeep(int freq, int millis) {
        // generated sine beep on a background thread; silently ignored if no audio device
        new Thread(() -> {
            try {
                int sampleRate = 22050;
                AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
                int samples = sampleRate * millis / 1000;
                byte[] data = new byte[samples * 2];
                for (int i = 0; i < samples; i++) {
                    double fade = 1.0 - (double) i / samples * 0.7;
                    short s = (short) (Math.sin(2 * Math.PI * freq * i / sampleRate) * 12000 * fade);
                    data[2 * i] = (byte) s;
                    data[2 * i + 1] = (byte) (s >> 8);
                }
                SourceDataLine line = AudioSystem.getSourceDataLine(format);
                line.open();
                line.start();
                line.write(data, 0, data.length);
                line.drain();
                line.close();
            } catch (Exception ignored) {
            }
        }).start();
    }
    public void startGame() {
        if (timer != null) {
            timer.stop();
        }
        if (replayButton != null) {
            replayButton.setVisible(false);
        }
        applesEaten = 0;
        bodyParts = 6;
        direction = 'R';
        won = false;
        mouthOpenTicks = 0;
        for (int i = 0; i < bodyParts; i++) {
            x[i] = (10 - i) * UNIT_SIZE;
            y[i] = 5 * UNIT_SIZE;
        }
        newApple();
        running = true;
        timer = new Timer(DELAY,this);
        timer.start();
    }
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        draw(g);
    }
    public void drawGround(Graphics g) {
        Color light = new Color(106, 190, 100);
        Color dark = new Color(94, 178, 92);
        for (int r = 0; r < SCREEN_HEIGHT / UNIT_SIZE; r++) {
            for (int c = 0; c < SCREEN_WIDTH / UNIT_SIZE; c++) {
                g.setColor((r + c) % 2 == 0 ? light : dark);
                g.fillRect(c * UNIT_SIZE, r * UNIT_SIZE, UNIT_SIZE, UNIT_SIZE);
            }
        }
    }
    public void draw(Graphics g) {
        drawGround(g);
        if(running) {
            g.drawImage(berry, appleX, appleY, UNIT_SIZE, UNIT_SIZE, null);

            Map<String, Image> sprites = evolved() ? dragonairSprites : dratiniSprites;
            for(int i = bodyParts - 1; i >= 0; i--) {
                Image img;
                if (i == 0) {
                    img = sprites.get(headSpriteName());
                    g.drawImage(img, x[i] - HEAD_OFFSET, y[i] - HEAD_OFFSET, HEAD_SIZE, HEAD_SIZE, null);
                }
                else if (i == bodyParts - 1) {
                    img = sprites.get(tailSpriteName());
                    g.drawImage(img, x[i], y[i], UNIT_SIZE, UNIT_SIZE, null);
                }
                else {
                    img = sprites.get(bodySpriteName(i));
                    g.drawImage(img, x[i], y[i], UNIT_SIZE, UNIT_SIZE, null);
                }
            }
            drawText(g, "Score: "+applesEaten, 40, 50, true);
            drawText(g, "Best: "+bestScore, 28, 45, false);
        }
        else {
            gameOver(g);
        }
    }
    boolean evolved() {
        return applesEaten >= EVOLVE_AT;
    }
    public void drawText(Graphics g, String text, int fontSize, int y, boolean centreX) {
        g.setFont(new Font("Ink Free", Font.BOLD, fontSize));
        FontMetrics metrics = getFontMetrics(g.getFont());
        int tx = centreX ? (SCREEN_WIDTH - metrics.stringWidth(text)) / 2 : 10;
        g.setColor(new Color(20, 40, 60));
        g.drawString(text, tx + 2, y + 2);
        g.setColor(Color.white);
        g.drawString(text, tx, y);
    }
    String dirName(char d) {
        switch(d) {
            case 'U': return "up";
            case 'D': return "down";
            case 'L': return "left";
            default: return "right";
        }
    }
    String headSpriteName() {
        return "head_" + dirName(direction) + (mouthOpenTicks > 0 ? "_open" : "_closed");
    }
    String sideTo(int i, int j) {
        int dx = x[j] - x[i];
        int dy = y[j] - y[i];
        if (dx > 0) return "R";
        if (dx < 0) return "L";
        if (dy > 0) return "B";
        return "T";
    }
    boolean isPair(String a, String b, String p, String q) {
        return (a.equals(p) && b.equals(q)) || (a.equals(q) && b.equals(p));
    }
    String bodySpriteName(int i) {
        String a = sideTo(i, i - 1);
        String b = sideTo(i, i + 1);
        if (isPair(a, b, "L", "R")) return "body_horizontal";
        if (isPair(a, b, "T", "B")) return "body_vertical";
        if (isPair(a, b, "L", "T")) return "corner_LT";
        if (isPair(a, b, "T", "R")) return "corner_TR";
        if (isPair(a, b, "R", "B")) return "corner_RB";
        if (isPair(a, b, "B", "L")) return "corner_BL";
        return "body_horizontal";
    }
    String tailSpriteName() {
        switch(sideTo(bodyParts - 1, bodyParts - 2)) {
            case "R": return "tail_left";
            case "L": return "tail_right";
            case "T": return "tail_down";
            default: return "tail_up";
        }
    }
    public void newApple(){
        do {
            appleX = random.nextInt((int)(SCREEN_WIDTH/UNIT_SIZE))*UNIT_SIZE;
            appleY = random.nextInt((int)(SCREEN_HEIGHT/UNIT_SIZE))*UNIT_SIZE;
        } while (onSnake(appleX, appleY));
    }
    boolean onSnake(int px, int py) {
        for (int i = 0; i < bodyParts; i++) {
            if (x[i] == px && y[i] == py) return true;
        }
        return false;
    }
    public void move(){
        for(int i = bodyParts;i>0;i--) {
            x[i] = x[i-1];
            y[i] = y[i-1];
        }

        switch(direction) {
            case 'U':
                y[0] = y[0] - UNIT_SIZE;
                break;
            case 'D':
                y[0] = y[0] + UNIT_SIZE;
                break;
            case 'L':
                x[0] = x[0] - UNIT_SIZE;
                break;
            case 'R':
                x[0] = x[0] + UNIT_SIZE;
                break;
        }

    }
    public void checkApple() {
        if((x[0] == appleX) && (y[0] == appleY)) {
            bodyParts++;
            applesEaten++;
            if (applesEaten > bestScore) {
                bestScore = applesEaten;
                saveBestScore();
            }
            mouthOpenTicks = 3;
            playBeep(880, 90);
            newApple();
        }
    }
    public void checkCollisions() {
        //checks if head collides with body
        for(int i = bodyParts - 1;i>0;i--) {
            if((x[0] == x[i])&& (y[0] == y[i])) {
                running = false;
            }
        }
        //check if head touches border
        if(x[0] < 0 || x[0] >= SCREEN_WIDTH || y[0] < 0 || y[0] >= SCREEN_HEIGHT) {
            running = false;
        }
        //evolving into Dragonite wins the game
        if(applesEaten >= WIN_AT) {
            won = true;
            running = false;
        }

        if(!running) {
            playBeep(won ? 1046 : 196, won ? 300 : 250);
            timer.stop();
            if (replayButton != null) {
                replayButton.setVisible(true);
            }
        }
    }
    public void gameOver(Graphics g) {
        //Score
        drawText(g, "Score: "+applesEaten, 40, 50, true);
        drawText(g, "Best: "+bestScore, 28, 45, false);
        if (won) {
            g.drawImage(dragonite, (SCREEN_WIDTH - 220) / 2, 60, 220, 220, null);
            drawText(g, "You became Dragonite!", 60, SCREEN_HEIGHT/2 + 10, true);
        }
        else {
            drawText(g, "Game Over", 75, SCREEN_HEIGHT/2, true);
        }
    }
    @Override
    public void actionPerformed(ActionEvent e) {

        if(running) {
            move();
            checkApple();
            checkCollisions();
            if (mouthOpenTicks > 0) {
                mouthOpenTicks--;
            }
        }
        repaint();
    }

    public class MyKeyAdapter extends KeyAdapter{
        @Override
        public void keyPressed(KeyEvent e) {
            switch(e.getKeyCode()) {
                case KeyEvent.VK_LEFT:
                    if(direction != 'R') {
                        direction = 'L';
                    }
                    break;
                case KeyEvent.VK_RIGHT:
                    if(direction != 'L') {
                        direction = 'R';
                    }
                    break;
                case KeyEvent.VK_UP:
                    if(direction != 'D') {
                        direction = 'U';
                    }
                    break;
                case KeyEvent.VK_DOWN:
                    if(direction != 'U') {
                        direction = 'D';
                    }
                    break;
            }
        }
    }
}
